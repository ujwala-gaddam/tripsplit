package com.tripsplit.repository;

import com.tripsplit.entity.Receipt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ReceiptRepository extends JpaRepository<Receipt, Long> {

    Optional<Receipt> findByExpenseId(Long expenseId);

    boolean existsByExpenseId(Long expenseId);

    void deleteByExpenseId(Long expenseId);
}
