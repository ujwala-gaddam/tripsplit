package com.tripsplit.controller;

import com.tripsplit.dto.response.ApiResponse;
import com.tripsplit.dto.response.BalanceResponse;
import com.tripsplit.dto.response.SettlementResponse;
import com.tripsplit.service.SettlementService;
import com.tripsplit.util.SecurityUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/groups/{groupId}")
@RequiredArgsConstructor
@Tag(name = "Settlements", description = "Settlement management APIs for groups")
@SecurityRequirement(name = "Bearer Authentication")
@PreAuthorize("hasRole('USER')")
public class SettlementController {

    private final SettlementService settlementService;
    private final SecurityUtil securityUtil;

    @GetMapping("/balances")
    @Operation(
            summary = "Get group balances",
            description = "Calculate and return the net balance for each member in the group"
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Balances retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Group not found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<ApiResponse<BalanceResponse>> getBalances(
            @Parameter(description = "Group ID") @PathVariable Long groupId) {

        log.debug("GET /groups/{}/balances requested", groupId);

        Long currentUserId = securityUtil.getCurrentUserId();
        BalanceResponse balances = settlementService.getBalances(groupId, currentUserId);
        return ResponseEntity.ok(ApiResponse.success(balances, "Balances retrieved successfully"));
    }

    @GetMapping("/settlements")
    @Operation(
            summary = "Get group settlements",
            description = "Retrieve all settlement records for the group"
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Settlements retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Group not found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    public ResponseEntity<ApiResponse<List<SettlementResponse>>> getSettlements(
            @Parameter(description = "Group ID") @PathVariable Long groupId) {

        log.debug("GET /groups/{}/settlements requested", groupId);

        Long currentUserId = securityUtil.getCurrentUserId();
        List<SettlementResponse> settlements = settlementService.getSettlements(groupId, currentUserId);
        return ResponseEntity.ok(ApiResponse.success(settlements, "Settlements retrieved successfully"));
    }

    @PostMapping("/settle")
    @Operation(
            summary = "Settle group balances",
            description = "Calculate and execute a settlement for the group using a greedy algorithm to minimize transactions"
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Settlement executed successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "All balances already settled"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Not a group member"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Group not found")
    })
    public ResponseEntity<ApiResponse<SettlementResponse>> settleGroup(
            @Parameter(description = "Group ID") @PathVariable Long groupId) {

        log.debug("POST /groups/{}/settle requested", groupId);

        Long currentUserId = securityUtil.getCurrentUserId();
        SettlementResponse settlement = settlementService.settleGroup(groupId, currentUserId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(settlement, "Settlement executed successfully"));
    }
}
