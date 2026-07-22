package com.tripsplit.repository;

import com.tripsplit.entity.Activity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ActivityRepository extends JpaRepository<Activity, Long> {

    List<Activity> findByGroupIdOrderByCreatedAtDesc(Long groupId);
}
