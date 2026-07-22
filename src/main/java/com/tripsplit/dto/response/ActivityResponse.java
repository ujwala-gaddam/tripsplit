package com.tripsplit.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActivityResponse {

    private Long id;
    private Long groupId;
    private String groupName;
    private Long userId;
    private String username;
    private String displayName;
    private String action;
    private String description;
    private LocalDateTime createdAt;
}
