package com.tripsplit.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemberBalance {

    private Long userId;
    private String username;
    private String displayName;
    private BigDecimal totalPaid;
    private BigDecimal totalOwed;
    private BigDecimal netBalance;

    /**
     * Returns true if this member should receive money (positive net balance).
     */
    public boolean isCreditor() {
        return netBalance != null && netBalance.compareTo(BigDecimal.ZERO) > 0;
    }

    /**
     * Returns true if this member should pay money (negative net balance).
     */
    public boolean isDebtor() {
        return netBalance != null && netBalance.compareTo(BigDecimal.ZERO) < 0;
    }
}
