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
@Schema(description = "Balance overview for a group")
public class BalanceResponse {

    @Schema(description = "Group ID", example = "1")
    private Long groupId;

    @Schema(description = "Group name", example = "Paris Trip 2026")
    private String groupName;

    @Schema(description = "Per-member balance details")
    private List<MemberBalance> memberBalances;

    @Schema(description = "Total expenses in the group", example = "1250.00")
    private BigDecimal totalExpenses;

    @Schema(description = "Number of members in the group", example = "4")
    private int memberCount;
}
