package com.tripsplit.controller;

import com.tripsplit.dto.response.ActivityResponse;
import com.tripsplit.dto.response.ApiResponse;
import com.tripsplit.service.ActivityService;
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
@RequestMapping("/groups/{groupId}")
@RequiredArgsConstructor
@Tag(name = "Groups", description = "Group activity history APIs")
@SecurityRequirement(name = "Bearer Authentication")
@PreAuthorize("hasRole('USER')")
public class ActivityController {

    private final ActivityService activityService;
    private final SecurityUtil securityUtil;

    @GetMapping("/activities")
    @Operation(
            summary = "Get group activity history",
            description = "Retrieve all activity history entries for a given group, ordered by most recent first"
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Activities retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Not a group member"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Group not found")
    })
    public ResponseEntity<ApiResponse<List<ActivityResponse>>> getGroupActivities(
            @Parameter(description = "Group ID") @PathVariable Long groupId) {

        log.debug("GET /groups/{}/activities requested", groupId);

        Long currentUserId = securityUtil.getCurrentUserId();
        List<ActivityResponse> activities = activityService.getGroupActivities(groupId, currentUserId);

        return ResponseEntity.ok(ApiResponse.success(activities, "Activities retrieved successfully"));
    }
}
