package com.tripsplit.controller;

import com.tripsplit.dto.response.ApiResponse;
import com.tripsplit.dto.response.ExpenseResponse;
import com.tripsplit.entity.SplitType;
import com.tripsplit.service.ExpenseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Slf4j
@RestController
@RequestMapping("/expenses")
@RequiredArgsConstructor
@Tag(name = "Expenses", description = "Expense search and filter APIs")
@SecurityRequirement(name = "Bearer Authentication")
@PreAuthorize("hasRole('USER')")
public class ExpenseController {

    private final ExpenseService expenseService;

    @GetMapping("/search")
    @Operation(
            summary = "Search and filter expenses",
            description = """
                    Search expenses with optional filters and pagination.
                    Returns only expenses from groups the authenticated user belongs to.
                    Supports sorting by any Expense field (e.g., createdAt, amount, description).
                    """
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
                    description = "Expenses retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
                    description = "Invalid filter parameters"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
                    description = "Unauthorized")
    })
    public ResponseEntity<ApiResponse<Page<ExpenseResponse>>> searchExpenses(
            @Parameter(description = "Filter by group ID")
            @RequestParam(required = false) Long groupId,

            @Parameter(description = "Filter by payer user ID")
            @RequestParam(name = "paidBy", required = false) Long paidByUserId,

            @Parameter(description = "Start date (inclusive). Format: yyyy-MM-dd'T'HH:mm:ss")
            @RequestParam(name = "dateFrom", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateFrom,

            @Parameter(description = "End date (inclusive). Format: yyyy-MM-dd'T'HH:mm:ss")
            @RequestParam(name = "dateTo", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateTo,

            @Parameter(description = "Minimum amount (inclusive)")
            @RequestParam(name = "amountMin", required = false)
            @PositiveOrZero BigDecimal amountMin,

            @Parameter(description = "Maximum amount (inclusive)")
            @RequestParam(name = "amountMax", required = false)
            @PositiveOrZero BigDecimal amountMax,

            @Parameter(description = "Filter by split type: EQUAL, EXACT, PERCENTAGE, SHARES")
            @RequestParam(name = "splitType", required = false) SplitType splitType,

            @Parameter(description = "Search keyword in expense description (case-insensitive)")
            @RequestParam(required = false) String keyword,

            @Parameter(description = "Page number (zero-based)")
            @RequestParam(defaultValue = "0") @PositiveOrZero int page,

            @Parameter(description = "Page size")
            @RequestParam(defaultValue = "20") @Positive int size,

            @Parameter(description = "Sort field and direction, e.g., 'createdAt,desc' or 'amount,asc'. Prefix with '-' for descending.")
            @RequestParam(defaultValue = "createdAt,desc") String sort) {

        log.debug("GET /expenses/search requested - groupId={}, paidBy={}, dateFrom={}, dateTo={}, " +
                        "amountMin={}, amountMax={}, splitType={}, keyword={}, page={}, size={}, sort={}",
                groupId, paidByUserId, dateFrom, dateTo, amountMin, amountMax,
                splitType, keyword, page, size, sort);

        // Parse sort parameter
        Pageable pageable = buildPageable(page, size, sort);

        Page<ExpenseResponse> expenses = expenseService.searchExpenses(
                groupId, paidByUserId, dateFrom, dateTo,
                amountMin, amountMax, splitType, keyword, pageable);

        return ResponseEntity.ok(ApiResponse.success(expenses, "Expenses retrieved successfully"));
    }

    /**
     * Parses a sort string like "createdAt,desc" or "amount,asc" into a {@link Pageable}.
     * Supports multiple sort fields separated by commas, e.g., "amount,asc,createdAt,desc".
     */
    private Pageable buildPageable(int page, int size, String sort) {
        String[] sortParams = sort.split(",");
        Sort sortBy = Sort.unsorted();

        for (int i = 0; i < sortParams.length; i += 2) {
            String field = sortParams[i].trim();
            String direction = (i + 1 < sortParams.length) ? sortParams[i + 1].trim() : "desc";

            Sort.Direction dir = direction.equalsIgnoreCase("asc")
                    ? Sort.Direction.ASC
                    : Sort.Direction.DESC;

            sortBy = sortBy.and(Sort.by(dir, field));
        }

        return PageRequest.of(page, size, sortBy);
    }
}
