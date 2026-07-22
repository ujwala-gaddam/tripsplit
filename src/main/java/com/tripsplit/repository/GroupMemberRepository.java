package com.tripsplit.repository;

import com.tripsplit.dto.response.ActiveGroupProjection;
import com.tripsplit.entity.GroupMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GroupMemberRepository extends JpaRepository<GroupMember, Long> {

    List<GroupMember> findByGroupId(Long groupId);

    boolean existsByGroupIdAndUserId(Long groupId, Long userId);

    @Query("""
            SELECT g.id AS groupId,
                   g.name AS groupName,
                   (SELECT COUNT(gm2.id) FROM GroupMember gm2 WHERE gm2.group.id = g.id) AS memberCount,
                   (SELECT COALESCE(SUM(e.amount), 0) FROM Expense e WHERE e.group.id = g.id) AS totalExpenses,
                   (SELECT MAX(e2.createdAt) FROM Expense e2 WHERE e2.group.id = g.id) AS latestActivity
            FROM GroupMember gm
            JOIN gm.group g
            WHERE gm.user.id = :userId
            ORDER BY latestActivity DESC
            """)
    List<ActiveGroupProjection> findActiveGroupsByUserId(@Param("userId") Long userId);
}
