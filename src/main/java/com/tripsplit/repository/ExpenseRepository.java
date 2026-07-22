package com.tripsplit.repository;

import com.tripsplit.entity.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    List<Expense> findByGroupId(Long groupId);

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM Expense e WHERE e.group.id = :groupId")
    BigDecimal getTotalExpensesByGroupId(@Param("groupId") Long groupId);

    @Query("SELECT e.paidBy.id AS userId, COALESCE(SUM(e.amount), 0) AS totalPaid " +
           "FROM Expense e WHERE e.group.id = :groupId GROUP BY e.paidBy.id")
    List<Object[]> getTotalPaidByMembers(@Param("groupId") Long groupId);

    @Query("SELECT es.user.id AS userId, COALESCE(SUM(es.amount), 0) AS totalOwed " +
           "FROM ExpenseShare es WHERE es.expense.group.id = :groupId GROUP BY es.user.id")
    List<Object[]> getTotalOwedByMembers(@Param("groupId") Long groupId);
}
