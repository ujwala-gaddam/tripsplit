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
@Schema(description = "Activity history entry for a group")
public class ActivityResponse {

    @Schema(description = "Activity ID", example = "1")
    private Long id;

    @Schema(description = "Group ID this activity belongs to", example = "1")
    private Long groupId;

    @Schema(description = "Group name", example = "Paris Trip 2026")
    private String groupName;

    @Schema(description = "User ID who performed the action", example = "1")
    private Long userId;

    @Schema(description = "Username of the actor", example = "johndoe")
    private String username;

    @Schema(description = "Display name of the actor", example = "John Doe")
    private String displayName;

    @Schema(description = "Action type performed", example = "EXPENSE_ADDED")
    private String action;

    @Schema(description = "Human-readable description of the activity", example = "John added expense 'Dinner' of $120.00")
    private String description;

    @Schema(description = "Timestamp when the activity occurred", example = "2026-07-22T14:30:00")
    private LocalDateTime createdAt;
}
