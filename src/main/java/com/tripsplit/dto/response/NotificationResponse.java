package com.tripsplit.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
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
@Schema(description = "User notification")
public class NotificationResponse {

    @Schema(description = "Notification ID", example = "1")
    private Long id;

    @Schema(description = "Notification title", example = "New Expense Added")
    private String title;

    @Schema(description = "Notification message body", example = "John added expense 'Dinner' of $120.00 in Paris Trip 2026")
    private String message;

    @Schema(description = "Notification type", example = "EXPENSE_ADDED")
    private String type;

    @JsonProperty("isRead")
    @Schema(description = "Whether the notification has been read", example = "false")
    private boolean isRead;

    @Schema(description = "When the notification was created", example = "2026-07-22T14:30:00")
    private LocalDateTime createdAt;
}
