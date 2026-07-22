package com.tripsplit.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Interface-based DTO projection for recent expenses.
 * Spring Data JPA will derive the query from the getter method names.
 */
public interface RecentExpenseProjection {

    Long getId();

    String getDescription();

    BigDecimal getAmount();

    String getCurrency();

    Long getGroupId();

    String getGroupName();

    LocalDateTime getCreatedAt();
}
