package com.tripsplit.repository;

import com.tripsplit.dto.response.RecentExpenseProjection;
import com.tripsplit.entity.Expense;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface ExpenseRepository extends JpaRepository<Expense, Long>, JpaSpecificationExecutor<Expense> {

    List<Expense> findByGroupId(Long groupId);

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM Expense e WHERE e.group.id = :groupId")
    BigDecimal getTotalExpensesByGroupId(@Param("groupId") Long groupId);

    @Query("SELECT e.paidBy.id AS userId, COALESCE(SUM(e.amount), 0) AS totalPaid " +
           "FROM Expense e WHERE e.group.id = :groupId GROUP BY e.paidBy.id")
    List<Object[]> getTotalPaidByMembers(@Param("groupId") Long groupId);

    @Query("SELECT es.user.id AS userId, COALESCE(SUM(es.amount), 0) AS totalOwed " +
           "FROM ExpenseShare es WHERE es.expense.group.id = :groupId GROUP BY es.user.id")
    List<Object[]> getTotalOwedByMembers(@Param("groupId") Long groupId);

    // ---- Dashboard queries ----

    @Query("SELECT COUNT(e) FROM Expense e JOIN e.group g JOIN g.members m WHERE m.user.id = :userId")
    long countExpensesByUserId(@Param("userId") Long userId);

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM Expense e WHERE e.paidBy.id = :userId")
    BigDecimal getTotalAmountPaidByUserId(@Param("userId") Long userId);

    @Query("SELECT COALESCE(SUM(es.amount), 0) FROM ExpenseShare es WHERE es.user.id = :userId")
    BigDecimal getTotalAmountOwedByUserId(@Param("userId") Long userId);

    @Query("SELECT COALESCE(SUM(es.amount), 0) FROM ExpenseShare es " +
           "WHERE es.expense.paidBy.id = :userId AND es.user.id <> :userId")
    BigDecimal getTotalAmountReceivableByUserId(@Param("userId") Long userId);

    @Query("""
            SELECT e.id AS id,
                   e.description AS description,
                   e.amount AS amount,
                   e.currency AS currency,
                   e.group.id AS groupId,
                   e.group.name AS groupName,
                   e.createdAt AS createdAt
            FROM Expense e
            JOIN e.group g
            JOIN g.members m
            WHERE m.user.id = :userId
            ORDER BY e.createdAt DESC
            """)
    List<RecentExpenseProjection> findRecentExpensesByUserId(@Param("userId") Long userId,
                                                             Pageable pageable);
}
