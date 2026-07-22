package com.tripsplit.repository;

import com.tripsplit.entity.Expense;
import com.tripsplit.entity.SplitType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * JPA Specifications for building dynamic Expense queries.
 * <p>
 * Each static method returns a {@link Specification} that can be composed
 * using {@code Specification.where(...).and(...)} for complex filtering.
 */
public final class ExpenseSpecification {

    private ExpenseSpecification() {
    }

    /**
     * Filters expenses belonging to a specific group.
     */
    public static Specification<Expense> withGroupId(Long groupId) {
        return (root, query, cb) -> {
            if (groupId == null) {
                return cb.conjunction();
            }
            return cb.equal(root.get("group").get("id"), groupId);
        };
    }

    /**
     * Filters expenses paid by a specific user.
     */
    public static Specification<Expense> withPaidBy(Long paidByUserId) {
        return (root, query, cb) -> {
            if (paidByUserId == null) {
                return cb.conjunction();
            }
            return cb.equal(root.get("paidBy").get("id"), paidByUserId);
        };
    }

    /**
     * Filters expenses within a date range (inclusive).
     */
    public static Specification<Expense> withDateBetween(LocalDateTime dateFrom, LocalDateTime dateTo) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (dateFrom != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), dateFrom));
            }
            if (dateTo != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), dateTo));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    /**
     * Filters expenses within an amount range (inclusive).
     */
    public static Specification<Expense> withAmountBetween(BigDecimal amountMin, BigDecimal amountMax) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (amountMin != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("amount"), amountMin));
            }
            if (amountMax != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("amount"), amountMax));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    /**
     * Filters expenses by split type.
     */
    public static Specification<Expense> withSplitType(SplitType splitType) {
        return (root, query, cb) -> {
            if (splitType == null) {
                return cb.conjunction();
            }
            return cb.equal(root.get("splitType"), splitType);
        };
    }

    /**
     * Filters expenses whose description contains the given keyword (case-insensitive).
     */
    public static Specification<Expense> withKeyword(String keyword) {
        return (root, query, cb) -> {
            if (!StringUtils.hasText(keyword)) {
                return cb.conjunction();
            }
            return cb.like(cb.lower(root.get("description")),
                    "%" + keyword.toLowerCase() + "%");
        };
    }

    /**
     * Returns a specification that uses JOIN FETCH to eagerly load {@code paidBy}
     * and {@code group} associations, avoiding N+1 queries during pagination.
     */
    public static Specification<Expense> fetchAssociations() {
        return (root, query, cb) -> {
            // Only apply fetch joins for non-count queries to avoid Hibernate warnings
            if (query.getResultType() == Long.class) {
                return cb.conjunction();
            }
            root.fetch("paidBy");
            root.fetch("group");
            return cb.conjunction();
        };
    }

    /**
     * Combines all filter specifications into a single {@link Specification}.
     * Only non-null/non-empty filter values are applied.
     */
    public static Specification<Expense> buildSpecification(
            Long groupId,
            Long paidByUserId,
            LocalDateTime dateFrom,
            LocalDateTime dateTo,
            BigDecimal amountMin,
            BigDecimal amountMax,
            SplitType splitType,
            String keyword) {

        return Specification.where(withGroupId(groupId))
                .and(withPaidBy(paidByUserId))
                .and(withDateBetween(dateFrom, dateTo))
                .and(withAmountBetween(amountMin, amountMax))
                .and(withSplitType(splitType))
                .and(withKeyword(keyword));
    }
}
