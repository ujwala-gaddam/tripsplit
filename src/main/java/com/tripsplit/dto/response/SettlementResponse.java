package com.tripsplit.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SettlementResponse {

    private Long id;
    private Long groupId;
    private String groupName;
    private Long createdByUserId;
    private String createdByUserName;
    private BigDecimal totalAmount;
    private String status;
    private int transactionCount;
    private LocalDateTime createdAt;
    private List<SettlementTransactionResponse> transactions;
}
