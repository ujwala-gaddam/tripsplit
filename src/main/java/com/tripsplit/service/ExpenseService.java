package com.tripsplit.service;

import com.tripsplit.dto.response.ExpenseResponse;
import com.tripsplit.entity.Expense;
import com.tripsplit.entity.SplitType;
import com.tripsplit.exception.BadRequestException;
import com.tripsplit.repository.ExpenseRepository;
import com.tripsplit.repository.ExpenseSpecification;
import com.tripsplit.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Service for searching, filtering, and retrieving expenses.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final SecurityUtil securityUtil;

    /**
     * Searches expenses with dynamic filters and pagination.
     * <p>
     * Only returns expenses that belong to groups the current user is a member of,
     * ensuring data isolation.
     *
     * @param groupId    optional group ID filter
     * @param paidByUserId optional user ID of the payer
     * @param dateFrom    optional start date (inclusive)
     * @param dateTo      optional end date (inclusive)
     * @param amountMin   optional minimum amount (inclusive)
     * @param amountMax   optional maximum amount (inclusive)
     * @param splitType   optional split type filter
     * @param keyword     optional search keyword for description (case-insensitive)
     * @param pageable    pagination and sorting information
     * @return a page of {@link ExpenseResponse}
     */
    @Transactional(readOnly = true)
    public Page<ExpenseResponse> searchExpenses(
            Long groupId,
            Long paidByUserId,
            LocalDateTime dateFrom,
            LocalDateTime dateTo,
            BigDecimal amountMin,
            BigDecimal amountMax,
            SplitType splitType,
            String keyword,
            Pageable pageable) {

        Long currentUserId = securityUtil.getCurrentUserId();
        log.debug("Searching expenses for userId={} with filters: groupId={}, paidBy={}, " +
                        "dateFrom={}, dateTo={}, amountMin={}, amountMax={}, splitType={}, keyword={}",
                currentUserId, groupId, paidByUserId, dateFrom, dateTo,
                amountMin, amountMax, splitType, keyword);

        // Validate range parameters
        if (dateFrom != null && dateTo != null && dateFrom.isAfter(dateTo)) {
            throw new BadRequestException("dateFrom must be before or equal to dateTo");
        }
        if (amountMin != null && amountMax != null && amountMin.compareTo(amountMax) > 0) {
            throw new BadRequestException("amountMin must be less than or equal to amountMax");
        }

        // Build dynamic specification from all filter criteria
        Specification<Expense> spec = ExpenseSpecification.buildSpecification(
                groupId, paidByUserId, dateFrom, dateTo,
                amountMin, amountMax, splitType, keyword);

        // Eagerly fetch associations to avoid N+1 queries
        spec = spec.and(ExpenseSpecification.fetchAssociations());

        // Restrict to groups the current user belongs to for data isolation
        Specification<Expense> userGroupSpec = (root, query, cb) -> {
            // Ensure distinct results because of the join on members
            query.distinct(true);
            var groupMemberJoin = root.join("group").join("members");
            return cb.equal(groupMemberJoin.get("user").get("id"), currentUserId);
        };
        spec = spec.and(userGroupSpec);

        Page<Expense> expensePage = expenseRepository.findAll(spec, pageable);

        return expensePage.map(this::toExpenseResponse);
    }

    /**
     * Maps an {@link Expense} entity to an {@link ExpenseResponse} DTO.
     */
    private ExpenseResponse toExpenseResponse(Expense expense) {
        return ExpenseResponse.builder()
                .id(expense.getId())
                .description(expense.getDescription())
                .amount(expense.getAmount())
                .currency(expense.getCurrency())
                .splitType(expense.getSplitType())
                .createdAt(expense.getCreatedAt())
                .paidById(expense.getPaidBy().getId())
                .paidByUsername(expense.getPaidBy().getUsername())
                .paidByDisplayName(expense.getPaidBy().getDisplayName())
                .groupId(expense.getGroup().getId())
                .groupName(expense.getGroup().getName())
                .build();
    }
}
