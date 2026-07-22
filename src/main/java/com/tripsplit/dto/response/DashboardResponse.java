package com.tripsplit.dto.response;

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
public class DashboardResponse {

    private long totalGroups;
    private long totalExpenses;
    private BigDecimal totalAmountPaid;
    private BigDecimal totalAmountOwed;
    private BigDecimal totalAmountReceivable;
    private long pendingSettlements;
    private List<RecentExpenseProjection> recentExpenses;
    private List<ActiveGroupProjection> activeGroups;
}
