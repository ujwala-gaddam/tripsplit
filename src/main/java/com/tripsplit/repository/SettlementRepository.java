package com.tripsplit.repository;

import com.tripsplit.entity.Settlement;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SettlementRepository extends JpaRepository<Settlement, Long> {

    @EntityGraph(attributePaths = {"group", "createdBy", "transactions", "transactions.fromUser", "transactions.toUser"})
    List<Settlement> findByGroupIdOrderByCreatedAtDesc(Long groupId);

    @Query("SELECT COUNT(s) FROM Settlement s JOIN s.group g JOIN g.members m " +
           "WHERE m.user.id = :userId AND s.status = :status")
    long countPendingSettlementsByUserId(@Param("userId") Long userId,
                                         @Param("status") Settlement.SettlementStatus status);
}
