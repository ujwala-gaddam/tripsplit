package com.tripsplit.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Interface-based DTO projection for active groups.
 * Spring Data JPA will derive the query from the getter method names.
 */
public interface ActiveGroupProjection {

    Long getGroupId();

    String getGroupName();

    int getMemberCount();

    BigDecimal getTotalExpenses();

    LocalDateTime getLatestActivity();
}
