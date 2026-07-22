package com.tripsplit.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Receipt metadata for an expense")
public class ReceiptResponse {

    @Schema(description = "Receipt ID", example = "1")
    private Long id;

    @Schema(description = "Expense ID this receipt belongs to", example = "1")
    private Long expenseId;

    @Schema(description = "Original file name of the uploaded receipt", example = "dinner-receipt.jpg")
    private String fileName;

    @Schema(description = "When the receipt was uploaded", example = "2026-07-22T14:35:00")
    private LocalDateTime uploadedAt;
}
