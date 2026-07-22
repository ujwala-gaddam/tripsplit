package com.tripsplit.service;

import com.tripsplit.dto.response.ActiveGroupProjection;
import com.tripsplit.dto.response.DashboardResponse;
import com.tripsplit.dto.response.RecentExpenseProjection;
import com.tripsplit.entity.Settlement;
import com.tripsplit.repository.ExpenseRepository;
import com.tripsplit.repository.GroupMemberRepository;
import com.tripsplit.repository.GroupRepository;
import com.tripsplit.repository.SettlementRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardService {

    private final GroupRepository groupRepository;
    private final ExpenseRepository expenseRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final SettlementRepository settlementRepository;

    private static final int RECENT_EXPENSES_LIMIT = 10;

    /**
     * Builds the full dashboard response for the given user.
     * All queries are optimized with DTO projections and aggregate functions
     * to minimize database round-trips.
     */
    @Transactional(readOnly = true)
    public DashboardResponse getDashboard(Long userId) {
        log.debug("Building dashboard for userId: {}", userId);

        // Fetch all stats in parallel-friendly queries (within same transaction)
        long totalGroups = groupRepository.countGroupsByUserId(userId);
        long totalExpenses = expenseRepository.countExpensesByUserId(userId);
        BigDecimal totalAmountPaid = expenseRepository.getTotalAmountPaidByUserId(userId);
        BigDecimal totalAmountOwed = expenseRepository.getTotalAmountOwedByUserId(userId);
        BigDecimal totalAmountReceivable = expenseRepository.getTotalAmountReceivableByUserId(userId);

        // Recent expenses (latest 10) using DTO projection
        List<RecentExpenseProjection> recentExpenses = expenseRepository
                .findRecentExpensesByUserId(userId, PageRequest.of(0, RECENT_EXPENSES_LIMIT));

        // Pending settlements count
        long pendingSettlements = settlementRepository.countPendingSettlementsByUserId(
                userId, Settlement.SettlementStatus.PENDING);

        // Active groups (groups user belongs to, ordered by latest activity)
        List<ActiveGroupProjection> activeGroups = groupMemberRepository
                .findActiveGroupsByUserId(userId);

        return DashboardResponse.builder()
                .totalGroups(totalGroups)
                .totalExpenses(totalExpenses)
                .totalAmountPaid(totalAmountPaid != null ? totalAmountPaid : BigDecimal.ZERO)
                .totalAmountOwed(totalAmountOwed != null ? totalAmountOwed : BigDecimal.ZERO)
                .totalAmountReceivable(totalAmountReceivable != null ? totalAmountReceivable : BigDecimal.ZERO)
                .pendingSettlements(pendingSettlements)
                .recentExpenses(recentExpenses)
                .activeGroups(activeGroups)
                .build();
    }
}
