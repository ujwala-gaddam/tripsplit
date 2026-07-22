package com.tripsplit.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "Settlement details for a group")
public class SettlementResponse {

    @Schema(description = "Settlement ID", example = "1")
    private Long id;

    @Schema(description = "Group ID this settlement belongs to", example = "1")
    private Long groupId;

    @Schema(description = "Group name", example = "Paris Trip 2026")
    private String groupName;

    @Schema(description = "User ID who initiated the settlement", example = "1")
    private Long createdByUserId;

    @Schema(description = "Username of the initiator", example = "johndoe")
    private String createdByUserName;

    @Schema(description = "Total amount being settled", example = "450.00")
    private BigDecimal totalAmount;

    @Schema(description = "Settlement status", example = "COMPLETED", allowableValues = {"PENDING", "COMPLETED", "CANCELLED"})
    private String status;

    @Schema(description = "Number of transactions in this settlement", example = "3")
    private int transactionCount;

    @Schema(description = "When the settlement was created", example = "2026-07-22T15:00:00")
    private LocalDateTime createdAt;

    @Schema(description = "List of individual transactions within this settlement")
    private List<SettlementTransactionResponse> transactions;
}
