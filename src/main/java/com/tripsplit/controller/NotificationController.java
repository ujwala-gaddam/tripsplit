package com.tripsplit.controller;

import com.tripsplit.dto.response.ApiResponse;
import com.tripsplit.dto.response.NotificationResponse;
import com.tripsplit.service.NotificationService;
import com.tripsplit.util.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "Notification management APIs")
@SecurityRequirement(name = "Bearer Authentication")
@PreAuthorize("hasRole('USER')")
public class NotificationController {

    private final NotificationService notificationService;
    private final SecurityUtil securityUtil;

    @GetMapping
    @Operation(
            summary = "Get user notifications",
            description = "Retrieve all notifications for the authenticated user, ordered by most recent first"
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Notifications retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> getNotifications() {
        log.debug("GET /notifications requested");

        Long currentUserId = securityUtil.getCurrentUserId();
        List<NotificationResponse> notifications = notificationService.getNotifications(currentUserId);

        return ResponseEntity.ok(ApiResponse.success(notifications, "Notifications retrieved successfully"));
    }

    @PatchMapping("/{id}/read")
    @Operation(
            summary = "Mark notification as read",
            description = "Mark a specific notification as read for the authenticated user"
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Notification marked as read"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - not your notification"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Notification not found")
    })
    public ResponseEntity<ApiResponse<NotificationResponse>> markAsRead(
            @Parameter(description = "Notification ID") @PathVariable Long id) {

        log.debug("PATCH /notifications/{}/read requested", id);

        Long currentUserId = securityUtil.getCurrentUserId();
        NotificationResponse notification = notificationService.markAsRead(id, currentUserId);

        return ResponseEntity.ok(ApiResponse.success(notification, "Notification marked as read"));
    }

    @DeleteMapping("/{id}")
    @Operation(
            summary = "Delete notification",
            description = "Delete a specific notification for the authenticated user"
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Notification deleted successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Forbidden - not your notification"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Notification not found")
    })
    public ResponseEntity<ApiResponse<Void>> deleteNotification(
            @Parameter(description = "Notification ID") @PathVariable Long id) {

        log.debug("DELETE /notifications/{} requested", id);

        Long currentUserId = securityUtil.getCurrentUserId();
        notificationService.deleteNotification(id, currentUserId);

        return ResponseEntity.ok(ApiResponse.success("Notification deleted successfully"));
    }
}
