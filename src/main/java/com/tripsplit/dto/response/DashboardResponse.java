package com.tripsplit.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Dashboard statistics for the authenticated user")
public class DashboardResponse {

    @Schema(description = "Total number of groups the user belongs to", example = "5")
    private long totalGroups;

    @Schema(description = "Total number of expenses across all groups", example = "42")
    private long totalExpenses;

    @Schema(description = "Total amount paid by the user across all groups", example = "1250.00")
    private BigDecimal totalAmountPaid;

    @Schema(description = "Total amount owed by the user across all groups", example = "850.00")
    private BigDecimal totalAmountOwed;

    @Schema(description = "Total amount receivable by the user across all groups", example = "400.00")
    private BigDecimal totalAmountReceivable;

    @Schema(description = "Number of pending settlements", example = "3")
    private long pendingSettlements;

    @Schema(description = "Most recent expenses across all groups")
    private List<RecentExpenseProjection> recentExpenses;

    @Schema(description = "Active groups with summary statistics")
    private List<ActiveGroupProjection> activeGroups;
}
