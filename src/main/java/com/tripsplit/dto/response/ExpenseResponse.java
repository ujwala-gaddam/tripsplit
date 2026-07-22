package com.tripsplit.dto.response;

import com.tripsplit.entity.SplitType;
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
public class ExpenseResponse {

    private Long id;
    private String description;
    private BigDecimal amount;
    private String currency;
    private SplitType splitType;
    private LocalDateTime createdAt;

    private Long paidById;
    private String paidByUsername;
    private String paidByDisplayName;

    private Long groupId;
    private String groupName;
}
