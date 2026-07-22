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
@Schema(description = "Balance details for a single group member")
public class MemberBalance {

    @Schema(description = "User ID", example = "1")
    private Long userId;

    @Schema(description = "Username", example = "johndoe")
    private String username;

    @Schema(description = "Display name", example = "John Doe")
    private String displayName;

    @Schema(description = "Total amount paid by this member", example = "500.00")
    private BigDecimal totalPaid;

    @Schema(description = "Total amount this member owes", example = "300.00")
    private BigDecimal totalOwed;

    @Schema(description = "Net balance (positive = should receive, negative = should pay)", example = "200.00")
    private BigDecimal netBalance;

    /**
     * Returns true if this member should receive money (positive net balance).
     */
    @Schema(hidden = true)
    public boolean isCreditor() {
        return netBalance != null && netBalance.compareTo(BigDecimal.ZERO) > 0;
    }

    /**
     * Returns true if this member should pay money (negative net balance).
     */
    @Schema(hidden = true)
    public boolean isDebtor() {
        return netBalance != null && netBalance.compareTo(BigDecimal.ZERO) < 0;
    }
}
