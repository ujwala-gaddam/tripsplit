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
public class BalanceResponse {

    private Long groupId;
    private String groupName;
    private List<MemberBalance> memberBalances;
    private BigDecimal totalExpenses;
    private int memberCount;
}
