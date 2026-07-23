package com.tripsplit.controller;

import com.tripsplit.dto.response.ApiResponse;
import com.tripsplit.dto.response.ReceiptResponse;
import com.tripsplit.service.ReceiptService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.MalformedURLException;
import java.nio.file.Path;

@Slf4j
@RestController
@RequestMapping("/expenses/{expenseId}/receipt")
@RequiredArgsConstructor
@Tag(name = "Expenses", description = "Receipt upload and retrieval APIs for expenses")
@SecurityRequirement(name = "Bearer Authentication")
@PreAuthorize("hasRole('USER')")
public class ReceiptController {

    private final ReceiptService receiptService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(
            summary = "Upload a receipt for an expense",
            description = "Upload a receipt image or PDF file for the specified expense. " +
                          "Only one receipt per expense is allowed. " +
                          "Supported formats: JPEG, PNG, GIF, BMP, WEBP, PDF."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Receipt uploaded successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid file or receipt already exists"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Expense not found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Not a group member")
    })
    public ResponseEntity<ApiResponse<ReceiptResponse>> uploadReceipt(
            @Parameter(description = "Expense ID") @PathVariable Long expenseId,
            @Parameter(description = "Receipt file (JPEG, PNG, GIF, BMP, WEBP, PDF)")
            @RequestParam("file") MultipartFile file) {

        log.debug("POST /expenses/{}/receipt requested - file: {}", expenseId,
                file.getOriginalFilename());

        ReceiptResponse receipt = receiptService.uploadReceipt(expenseId, file);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(receipt, "Receipt uploaded successfully"));
    }

    @GetMapping
    @Operation(
            summary = "Get receipt metadata for an expense",
            description = "Retrieve the receipt metadata (id, file name, upload time) for the specified expense"
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Receipt metadata retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Receipt or expense not found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Not a group member")
    })
    public ResponseEntity<ApiResponse<ReceiptResponse>> getReceipt(
            @Parameter(description = "Expense ID") @PathVariable Long expenseId) {

        log.debug("GET /expenses/{}/receipt requested", expenseId);

        ReceiptResponse receipt = receiptService.getReceipt(expenseId);
        return ResponseEntity.ok(ApiResponse.success(receipt, "Receipt retrieved successfully"));
    }

    @GetMapping("/download")
    @Operation(
            summary = "Download a receipt file",
            description = "Download the actual receipt file for the specified expense"
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Receipt file downloaded successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Receipt or expense not found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Not a group member")
    })
    public ResponseEntity<Resource> downloadReceipt(
            @Parameter(description = "Expense ID") @PathVariable Long expenseId) {

        log.debug("GET /expenses/{}/receipt/download requested", expenseId);

        Path filePath = receiptService.getReceiptFilePath(expenseId);

        try {
            Resource resource = new UrlResource(filePath.toUri());

            if (!resource.exists() || !resource.isReadable()) {
                log.warn("Receipt file not found or unreadable: {}", filePath);
                return ResponseEntity.notFound().build();
            }

            String contentType = determineContentType(filePath);

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "inline; filename=\"" + filePath.getFileName().toString() + "\"")
                    .body(resource);
        } catch (MalformedURLException e) {
            log.error("Malformed URL for receipt file: {}", filePath, e);
            return ResponseEntity.badRequest().build();
        }
    }

    @DeleteMapping
    @Operation(
            summary = "Delete a receipt for an expense",
            description = "Delete the receipt file and metadata for the specified expense"
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Receipt deleted successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Receipt or expense not found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Not a group member")
    })
    public ResponseEntity<ApiResponse<Void>> deleteReceipt(
            @Parameter(description = "Expense ID") @PathVariable Long expenseId) {

        log.debug("DELETE /expenses/{}/receipt requested", expenseId);

        receiptService.deleteReceipt(expenseId);
        return ResponseEntity.ok(ApiResponse.success("Receipt deleted successfully"));
    }

    /**
     * Determines the content type based on file extension.
     */
    private String determineContentType(Path filePath) {
        String fileName = filePath.getFileName().toString().toLowerCase();
        if (fileName.endsWith(".pdf")) {
            return "application/pdf";
        } else if (fileName.endsWith(".png")) {
            return "image/png";
        } else if (fileName.endsWith(".gif")) {
            return "image/gif";
        } else if (fileName.endsWith(".bmp")) {
            return "image/bmp";
        } else if (fileName.endsWith(".webp")) {
            return "image/webp";
        } else {
            return "image/jpeg";
        }
    }
}
