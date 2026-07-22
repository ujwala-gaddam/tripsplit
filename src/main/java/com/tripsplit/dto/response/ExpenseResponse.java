package com.tripsplit.dto.response;

import com.tripsplit.entity.SplitType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Expense details")
public class ExpenseResponse {

    @Schema(description = "Expense ID", example = "1")
    private Long id;

    @Schema(description = "Expense description", example = "Dinner at Le Petit Bistro")
    private String description;

    @Schema(description = "Expense amount", example = "120.00")
    private BigDecimal amount;

    @Schema(description = "Currency code", example = "USD")
    private String currency;

    @Schema(description = "How the expense is split among members", example = "EQUAL")
    private SplitType splitType;

    @Schema(description = "When the expense was created", example = "2026-07-22T14:30:00")
    private LocalDateTime createdAt;

    @Schema(description = "User ID of the person who paid", example = "1")
    private Long paidById;

    @Schema(description = "Username of the payer", example = "johndoe")
    private String paidByUsername;

    @Schema(description = "Display name of the payer", example = "John Doe")
    private String paidByDisplayName;

    @Schema(description = "Group ID this expense belongs to", example = "1")
    private Long groupId;

    @Schema(description = "Group name", example = "Paris Trip 2026")
    private String groupName;
}
