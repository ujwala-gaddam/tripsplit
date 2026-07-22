package com.tripsplit.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Individual payment transaction within a settlement")
public class SettlementTransactionResponse {

    @Schema(description = "Transaction ID", example = "1")
    private Long id;

    @Schema(description = "User ID of the payer", example = "2")
    private Long fromUserId;

    @Schema(description = "Username of the payer", example = "janedoe")
    private String fromUserName;

    @Schema(description = "User ID of the recipient", example = "1")
    private Long toUserId;

    @Schema(description = "Username of the recipient", example = "johndoe")
    private String toUserName;

    @Schema(description = "Amount to transfer", example = "150.00")
    private BigDecimal amount;
}
