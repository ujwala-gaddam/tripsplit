package com.tripsplit.service;

import com.tripsplit.dto.response.BalanceResponse;
import com.tripsplit.dto.response.MemberBalance;
import com.tripsplit.dto.response.SettlementResponse;
import com.tripsplit.dto.response.SettlementTransactionResponse;
import com.tripsplit.entity.*;
import com.tripsplit.exception.BadRequestException;
import com.tripsplit.exception.ResourceNotFoundException;
import com.tripsplit.exception.UnauthorizedException;
import com.tripsplit.entity.Activity;
import com.tripsplit.repository.ExpenseRepository;
import com.tripsplit.repository.GroupMemberRepository;
import com.tripsplit.repository.SettlementRepository;
import com.tripsplit.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SettlementService {

    private final SettlementRepository settlementRepository;
    private final ExpenseRepository expenseRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final UserRepository userRepository;
    private final ActivityService activityService;

    /**
     * Calculates the net balance for each member in a group.
     * Positive balance = should receive money.
     * Negative balance = should pay money.
     */
    @Transactional(readOnly = true)
    public BalanceResponse getBalances(Long groupId, Long currentUserId) {
        validateGroupMembership(groupId, currentUserId);

        List<GroupMember> members = groupMemberRepository.findByGroupId(groupId);
        if (members.isEmpty()) {
            throw new ResourceNotFoundException("Group", "id", groupId);
        }

        Group group = members.get(0).getGroup();

        Map<Long, BigDecimal> totalPaidMap = getTotalPaidMap(groupId);
        Map<Long, BigDecimal> totalOwedMap = getTotalOwedMap(groupId);

        // Ensure all members have entries
        for (GroupMember member : members) {
            Long userId = member.getUser().getId();
            totalPaidMap.putIfAbsent(userId, BigDecimal.ZERO);
            totalOwedMap.putIfAbsent(userId, BigDecimal.ZERO);
        }

        List<MemberBalance> memberBalances = members.stream()
                .map(gm -> {
                    User user = gm.getUser();
                    BigDecimal totalPaid = totalPaidMap.getOrDefault(user.getId(), BigDecimal.ZERO);
                    BigDecimal totalOwed = totalOwedMap.getOrDefault(user.getId(), BigDecimal.ZERO);
                    BigDecimal netBalance = totalPaid.subtract(totalOwed);

                    return MemberBalance.builder()
                            .userId(user.getId())
                            .username(user.getUsername())
                            .displayName(user.getDisplayName())
                            .totalPaid(totalPaid)
                            .totalOwed(totalOwed)
                            .netBalance(netBalance)
                            .build();
                })
                .collect(Collectors.toList());

        BigDecimal totalExpenses = expenseRepository.getTotalExpensesByGroupId(groupId);

        return BalanceResponse.builder()
                .groupId(groupId)
                .groupName(group.getName())
                .memberBalances(memberBalances)
                .totalExpenses(totalExpenses)
                .memberCount(members.size())
                .build();
    }

    /**
     * Retrieves all settlements for a given group.
     */
    @Transactional(readOnly = true)
    public List<SettlementResponse> getSettlements(Long groupId, Long currentUserId) {
        validateGroupMembership(groupId, currentUserId);

        List<GroupMember> members = groupMemberRepository.findByGroupId(groupId);
        if (members.isEmpty()) {
            throw new ResourceNotFoundException("Group", "id", groupId);
        }

        List<Settlement> settlements = settlementRepository.findByGroupIdOrderByCreatedAtDesc(groupId);

        return settlements.stream()
                .map(this::toSettlementResponse)
                .collect(Collectors.toList());
    }

    /**
     * Creates a settlement for the group using a greedy algorithm to minimize
     * the number of transactions.
     *
     * Algorithm:
     * 1. Calculate net balances for all members
     * 2. Separate into creditors (positive balance) and debtors (negative balance)
     * 3. Sort creditors descending, debtors ascending
     * 4. Match the largest debtor with the largest creditor
     * 5. Create a transaction for the minimum of the two absolute values
     * 6. Repeat until all balances are settled
     */
    @Transactional
    public SettlementResponse settleGroup(Long groupId, Long currentUserId) {
        // Verify group membership
        if (!groupMemberRepository.existsByGroupIdAndUserId(groupId, currentUserId)) {
            throw new UnauthorizedException("You are not a member of this group");
        }

        List<GroupMember> members = groupMemberRepository.findByGroupId(groupId);
        if (members.isEmpty()) {
            throw new ResourceNotFoundException("Group", "id", groupId);
        }

        Group group = members.get(0).getGroup();
        User currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", currentUserId));

        // Calculate net balances
        Map<Long, BigDecimal> netBalances = calculateNetBalances(groupId, members);

        // Separate into debtors (negative balance) and creditors (positive balance)
        List<BalanceEntry> debtors = new ArrayList<>();
        List<BalanceEntry> creditors = new ArrayList<>();

        for (Map.Entry<Long, BigDecimal> entry : netBalances.entrySet()) {
            BigDecimal balance = entry.getValue();
            if (balance.compareTo(BigDecimal.ZERO) < 0) {
                debtors.add(new BalanceEntry(entry.getKey(), balance.abs()));
            } else if (balance.compareTo(BigDecimal.ZERO) > 0) {
                creditors.add(new BalanceEntry(entry.getKey(), balance));
            }
        }

        if (debtors.isEmpty() && creditors.isEmpty()) {
            throw new BadRequestException("All balances are already settled for this group");
        }

        // Sort both lists descending (largest first)
        debtors.sort((a, b) -> b.amount.compareTo(a.amount));
        creditors.sort((a, b) -> b.amount.compareTo(a.amount));

        // Build a user lookup map
        Map<Long, User> userMap = members.stream()
                .collect(Collectors.toMap(gm -> gm.getUser().getId(), GroupMember::getUser));

        // Greedy matching
        List<SettlementTransaction> transactions = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        int debtorIdx = 0;
        int creditorIdx = 0;

        while (debtorIdx < debtors.size() && creditorIdx < creditors.size()) {
            BalanceEntry debtor = debtors.get(debtorIdx);
            BalanceEntry creditor = creditors.get(creditorIdx);

            BigDecimal txAmount = debtor.amount.min(creditor.amount);
            totalAmount = totalAmount.add(txAmount);

            SettlementTransaction tx = SettlementTransaction.builder()
                    .fromUser(userMap.get(debtor.userId))
                    .toUser(userMap.get(creditor.userId))
                    .amount(txAmount)
                    .build();

            transactions.add(tx);

            // Reduce remaining balances
            debtor.amount = debtor.amount.subtract(txAmount);
            creditor.amount = creditor.amount.subtract(txAmount);

            if (debtor.amount.compareTo(BigDecimal.ZERO) == 0) {
                debtorIdx++;
            }
            if (creditor.amount.compareTo(BigDecimal.ZERO) == 0) {
                creditorIdx++;
            }
        }

        // Build the settlement entity
        Settlement settlement = Settlement.builder()
                .group(group)
                .createdBy(currentUser)
                .totalAmount(totalAmount)
                .status(Settlement.SettlementStatus.COMPLETED)
                .completedAt(LocalDateTime.now())
                .transactions(transactions)
                .build();

        // Set the back-reference on each transaction before persisting
        for (SettlementTransaction tx : transactions) {
            tx.setSettlement(settlement);
        }

        // Persist (cascade will save transactions)
        Settlement savedSettlement = settlementRepository.save(settlement);

        // Log the settlement completion activity
        String description = String.format("%s settled all balances (total: $%.2f)",
                currentUser.getDisplayName() != null ? currentUser.getDisplayName() : currentUser.getUsername(),
                totalAmount);
        activityService.logActivity(groupId, currentUserId,
                Activity.ActivityAction.SETTLEMENT_COMPLETED, description);

        return toSettlementResponse(savedSettlement);
    }

    /**
     * Validates that the given user is a member of the specified group.
     */
    public void validateGroupMembership(Long groupId, Long userId) {
        if (!groupMemberRepository.existsByGroupIdAndUserId(groupId, userId)) {
            throw new UnauthorizedException("You are not a member of this group");
        }
    }

    private Map<Long, BigDecimal> calculateNetBalances(Long groupId, List<GroupMember> members) {
        Map<Long, BigDecimal> totalPaidMap = getTotalPaidMap(groupId);
        Map<Long, BigDecimal> totalOwedMap = getTotalOwedMap(groupId);

        Map<Long, BigDecimal> netBalances = new HashMap<>();
        for (GroupMember member : members) {
            Long userId = member.getUser().getId();
            BigDecimal totalPaid = totalPaidMap.getOrDefault(userId, BigDecimal.ZERO);
            BigDecimal totalOwed = totalOwedMap.getOrDefault(userId, BigDecimal.ZERO);
            netBalances.put(userId, totalPaid.subtract(totalOwed));
        }
        return netBalances;
    }

    private Map<Long, BigDecimal> getTotalPaidMap(Long groupId) {
        Map<Long, BigDecimal> map = new HashMap<>();
        for (Object[] row : expenseRepository.getTotalPaidByMembers(groupId)) {
            map.put((Long) row[0], (BigDecimal) row[1]);
        }
        return map;
    }

    private Map<Long, BigDecimal> getTotalOwedMap(Long groupId) {
        Map<Long, BigDecimal> map = new HashMap<>();
        for (Object[] row : expenseRepository.getTotalOwedByMembers(groupId)) {
            map.put((Long) row[0], (BigDecimal) row[1]);
        }
        return map;
    }

    private SettlementResponse toSettlementResponse(Settlement settlement) {
        List<SettlementTransactionResponse> txResponses = settlement.getTransactions().stream()
                .map(tx -> SettlementTransactionResponse.builder()
                        .id(tx.getId())
                        .fromUserId(tx.getFromUser().getId())
                        .fromUserName(tx.getFromUser().getUsername())
                        .toUserId(tx.getToUser().getId())
                        .toUserName(tx.getToUser().getUsername())
                        .amount(tx.getAmount())
                        .build())
                .collect(Collectors.toList());

        return SettlementResponse.builder()
                .id(settlement.getId())
                .groupId(settlement.getGroup().getId())
                .groupName(settlement.getGroup().getName())
                .createdByUserId(settlement.getCreatedBy().getId())
                .createdByUserName(settlement.getCreatedBy().getUsername())
                .totalAmount(settlement.getTotalAmount())
                .status(settlement.getStatus().name())
                .transactionCount(txResponses.size())
                .createdAt(settlement.getCreatedAt())
                .transactions(txResponses)
                .build();
    }

    /**
     * Internal class for the greedy algorithm.
     */
    private static class BalanceEntry {
        private final Long userId;
        private BigDecimal amount;

        BalanceEntry(Long userId, BigDecimal amount) {
            this.userId = userId;
            this.amount = amount;
        }
    }
}
