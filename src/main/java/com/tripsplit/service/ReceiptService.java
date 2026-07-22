package com.tripsplit.service;

import com.tripsplit.dto.response.ReceiptResponse;
import com.tripsplit.entity.Expense;
import com.tripsplit.entity.Group;
import com.tripsplit.entity.Receipt;
import com.tripsplit.exception.BadRequestException;
import com.tripsplit.exception.ResourceNotFoundException;
import com.tripsplit.exception.UnauthorizedException;
import com.tripsplit.repository.ExpenseRepository;
import com.tripsplit.repository.GroupMemberRepository;
import com.tripsplit.repository.ReceiptRepository;
import com.tripsplit.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReceiptService {

    private final ReceiptRepository receiptRepository;
    private final ExpenseRepository expenseRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final SecurityUtil securityUtil;

    @Value("${app.receipt.upload-dir:uploads}")
    private String uploadDir;

    /**
     * Uploads a receipt for the given expense.
     *
     * @param expenseId the expense to attach the receipt to
     * @param file      the multipart file to upload
     * @return the created receipt response
     */
    @Transactional
    public ReceiptResponse uploadReceipt(Long expenseId, MultipartFile file) {
        Long currentUserId = securityUtil.getCurrentUserId();

        // Validate file
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Receipt file must not be empty");
        }

        // Validate file name
        String originalFileName = Objects.requireNonNullElse(file.getOriginalFilename(), "receipt");
        String sanitizedFileName = sanitizeFileName(originalFileName);

        // Validate content type (allow common image and PDF types)
        String contentType = file.getContentType();
        if (contentType != null && !isAllowedContentType(contentType)) {
            throw new BadRequestException("File type " + contentType + " is not allowed. " +
                    "Allowed types: JPEG, PNG, GIF, BMP, WEBP, PDF");
        }

        // Fetch the expense and validate access
        Expense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new ResourceNotFoundException("Expense", "id", expenseId));

        validateGroupMembership(expense.getGroup().getId(), currentUserId);

        // Check if a receipt already exists for this expense
        if (receiptRepository.existsByExpenseId(expenseId)) {
            throw new BadRequestException("A receipt already exists for this expense. " +
                    "Delete the existing receipt before uploading a new one.");
        }

        // Ensure the upload directory exists
        Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(uploadPath);
        } catch (IOException e) {
            log.error("Failed to create upload directory: {}", uploadPath, e);
            throw new BadRequestException("Failed to create upload directory", e);
        }

        // Generate a unique file name to avoid collisions
        String uniqueFileName = UUID.randomUUID() + "_" + sanitizedFileName;
        Path targetLocation = uploadPath.resolve(uniqueFileName);

        // Save the file to disk
        try {
            Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
            log.info("Receipt file saved to: {}", targetLocation);
        } catch (IOException e) {
            log.error("Failed to upload receipt file: {}", originalFileName, e);
            throw new BadRequestException("Failed to upload receipt file: " + e.getMessage(), e);
        }

        // Save receipt metadata to database
        Receipt receipt = Receipt.builder()
                .expense(expense)
                .fileName(originalFileName)
                .filePath(targetLocation.toString())
                .uploadedAt(LocalDateTime.now())
                .build();

        Receipt savedReceipt = receiptRepository.save(receipt);
        log.info("Receipt metadata saved for expense {}: id={}", expenseId, savedReceipt.getId());

        return toReceiptResponse(savedReceipt);
    }

    /**
     * Retrieves the receipt metadata for the given expense.
     *
     * @param expenseId the expense whose receipt to retrieve
     * @return the receipt response with metadata
     */
    @Transactional(readOnly = true)
    public ReceiptResponse getReceipt(Long expenseId) {
        Long currentUserId = securityUtil.getCurrentUserId();

        Expense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new ResourceNotFoundException("Expense", "id", expenseId));

        validateGroupMembership(expense.getGroup().getId(), currentUserId);

        Receipt receipt = receiptRepository.findByExpenseId(expenseId)
                .orElseThrow(() -> new ResourceNotFoundException("Receipt", "expenseId", expenseId));

        return toReceiptResponse(receipt);
    }

    /**
     * Deletes the receipt for the given expense.
     *
     * @param expenseId the expense whose receipt to delete
     */
    @Transactional
    public void deleteReceipt(Long expenseId) {
        Long currentUserId = securityUtil.getCurrentUserId();

        Expense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new ResourceNotFoundException("Expense", "id", expenseId));

        validateGroupMembership(expense.getGroup().getId(), currentUserId);

        Receipt receipt = receiptRepository.findByExpenseId(expenseId)
                .orElseThrow(() -> new ResourceNotFoundException("Receipt", "expenseId", expenseId));

        // Delete the physical file
        try {
            Path filePath = Paths.get(receipt.getFilePath());
            boolean deleted = Files.deleteIfExists(filePath);
            if (deleted) {
                log.info("Receipt file deleted: {}", filePath);
            } else {
                log.warn("Receipt file not found on disk: {}", filePath);
            }
        } catch (IOException e) {
            log.error("Failed to delete receipt file: {}", receipt.getFilePath(), e);
            throw new BadRequestException("Failed to delete receipt file: " + e.getMessage(), e);
        }

        // Delete the database record
        receiptRepository.delete(receipt);
        log.info("Receipt metadata deleted for expense {}: id={}", expenseId, receipt.getId());
    }

    /**
     * Returns the absolute file path for the receipt associated with the given expense.
     * Validates that the current user is a member of the expense's group.
     */
    @Transactional(readOnly = true)
    public Path getReceiptFilePath(Long expenseId) {
        Long currentUserId = securityUtil.getCurrentUserId();

        Expense expense = expenseRepository.findById(expenseId)
                .orElseThrow(() -> new ResourceNotFoundException("Expense", "id", expenseId));

        validateGroupMembership(expense.getGroup().getId(), currentUserId);

        Receipt receipt = receiptRepository.findByExpenseId(expenseId)
                .orElseThrow(() -> new ResourceNotFoundException("Receipt", "expenseId", expenseId));

        return Paths.get(receipt.getFilePath());
    }

    /**
     * Validates that the current user is a member of the given group.
     */
    private void validateGroupMembership(Long groupId, Long userId) {
        if (!groupMemberRepository.existsByGroupIdAndUserId(groupId, userId)) {
            throw new UnauthorizedException("You are not a member of this group");
        }
    }

    /**
     * Sanitizes a file name by removing potentially dangerous characters.
     */
    private String sanitizeFileName(String fileName) {
        return fileName
                .replaceAll("[^a-zA-Z0-9._-]", "_")
                .replaceAll("_{2,}", "_");
    }

    /**
     * Checks if the given content type is allowed for upload.
     */
    private boolean isAllowedContentType(String contentType) {
        return switch (contentType.toLowerCase()) {
            case "image/jpeg", "image/png", "image/gif", "image/bmp",
                 "image/webp", "application/pdf" -> true;
            default -> false;
        };
    }

    private ReceiptResponse toReceiptResponse(Receipt receipt) {
        return ReceiptResponse.builder()
                .id(receipt.getId())
                .expenseId(receipt.getExpense().getId())
                .fileName(receipt.getFileName())
                .uploadedAt(receipt.getUploadedAt())
                .build();
    }
}
