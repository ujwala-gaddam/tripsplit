package com.tripsplit.controller;

import com.tripsplit.dto.response.ApiResponse;
import com.tripsplit.dto.response.DashboardResponse;
import com.tripsplit.service.DashboardService;
import com.tripsplit.util.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboard", description = "Dashboard statistics APIs")
@SecurityRequirement(name = "Bearer Authentication")
@PreAuthorize("hasRole('USER')")
public class DashboardController {

    private final DashboardService dashboardService;
    private final SecurityUtil securityUtil;

    @GetMapping
    @Operation(
            summary = "Get dashboard statistics",
            description = "Returns aggregated dashboard statistics for the authenticated user including total groups, expenses, amounts paid/owed/receivable, pending settlements, recent expenses, and active groups"
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Dashboard data retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<ApiResponse<DashboardResponse>> getDashboard() {
        log.debug("GET /dashboard requested");

        Long currentUserId = securityUtil.getCurrentUserId();
        DashboardResponse dashboard = dashboardService.getDashboard(currentUserId);

        return ResponseEntity.ok(ApiResponse.success(dashboard, "Dashboard data retrieved successfully"));
    }
}
