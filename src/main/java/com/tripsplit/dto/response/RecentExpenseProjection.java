package com.tripsplit.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Interface-based DTO projection for recent expenses.
 * Spring Data JPA will derive the query from the getter method names.
 */
@Schema(description = "Recent expense summary projection")
public interface RecentExpenseProjection {

    @Schema(description = "Expense ID", example = "1")
    Long getId();

    @Schema(description = "Expense description", example = "Dinner at Le Petit Bistro")
    String getDescription();

    @Schema(description = "Expense amount", example = "120.00")
    BigDecimal getAmount();

    @Schema(description = "Currency code", example = "USD")
    String getCurrency();

    @Schema(description = "Group ID", example = "1")
    Long getGroupId();

    @Schema(description = "Group name", example = "Paris Trip 2026")
    String getGroupName();

    @Schema(description = "When the expense was created", example = "2026-07-22T14:30:00")
    LocalDateTime getCreatedAt();
}
