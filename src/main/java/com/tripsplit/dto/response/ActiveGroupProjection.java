package com.tripsplit.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Interface-based DTO projection for active groups.
 * Spring Data JPA will derive the query from the getter method names.
 */
@Schema(description = "Active group summary projection")
public interface ActiveGroupProjection {

    @Schema(description = "Group ID", example = "1")
    Long getGroupId();

    @Schema(description = "Group name", example = "Paris Trip 2026")
    String getGroupName();

    @Schema(description = "Number of members in the group", example = "4")
    int getMemberCount();

    @Schema(description = "Total expenses in the group", example = "1250.00")
    BigDecimal getTotalExpenses();

    @Schema(description = "Most recent activity timestamp", example = "2026-07-22T14:30:00")
    LocalDateTime getLatestActivity();
}
