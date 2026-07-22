package com.tripsplit.controller;

import com.tripsplit.dto.request.AddMemberRequest;
import com.tripsplit.dto.request.CreateGroupRequest;
import com.tripsplit.dto.request.UpdateGroupRequest;
import com.tripsplit.dto.response.ApiResponse;
import com.tripsplit.dto.response.GroupResponse;
import com.tripsplit.dto.response.MemberResponse;
import com.tripsplit.service.GroupService;
import com.tripsplit.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/groups")
@RequiredArgsConstructor
@Tag(name = "Groups", description = "Group management endpoints")
public class GroupController {

    private final GroupService groupService;
    private final UserService userService;

    @Operation(summary = "Create a new group", description = "Creates a new group and adds the creator as the first member")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Group created successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "Validation failed")
    })
    @PostMapping
    public ResponseEntity<ApiResponse<GroupResponse>> createGroup(
            @Valid @RequestBody CreateGroupRequest request,
            Authentication authentication) {
        Long userId = getCurrentUserId(authentication);
        GroupResponse group = groupService.createGroup(request, userId);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(group, "Group created successfully"));
    }

    @Operation(summary = "Get all user's groups", description = "Returns all groups the authenticated user belongs to")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Groups retrieved successfully")
    })
    @GetMapping
    public ResponseEntity<ApiResponse<List<GroupResponse>>> getUserGroups(Authentication authentication) {
        Long userId = getCurrentUserId(authentication);
        List<GroupResponse> groups = groupService.getUserGroups(userId);
        return ResponseEntity.ok(ApiResponse.success(groups));
    }

    @Operation(summary = "Get group details", description = "Returns details of a specific group")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Group details retrieved"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Group not found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Access denied")
    })
    @GetMapping("/{groupId}")
    public ResponseEntity<ApiResponse<GroupResponse>> getGroup(
            @PathVariable Long groupId,
            Authentication authentication) {
        Long userId = getCurrentUserId(authentication);
        GroupResponse group = groupService.getGroup(groupId, userId);
        return ResponseEntity.ok(ApiResponse.success(group, "Group retrieved successfully"));
    }

    @Operation(summary = "Update group", description = "Updates a group's name and description. Only the group creator can perform this action.")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Group updated successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Group not found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - not the group creator"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "422", description = "Validation failed")
    })
    @PutMapping("/{groupId}")
    public ResponseEntity<ApiResponse<GroupResponse>> updateGroup(
            @PathVariable Long groupId,
            @Valid @RequestBody UpdateGroupRequest request,
            Authentication authentication) {
        Long userId = getCurrentUserId(authentication);
        GroupResponse group = groupService.updateGroup(groupId, request, userId);
        return ResponseEntity.ok(ApiResponse.success(group, "Group updated successfully"));
    }

    @Operation(summary = "Delete group", description = "Deletes a group. Only the group creator can perform this action.")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Group deleted successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Group not found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized - not the group creator")
    })
    @DeleteMapping("/{groupId}")
    public ResponseEntity<ApiResponse<Void>> deleteGroup(
            @PathVariable Long groupId,
            Authentication authentication) {
        Long userId = getCurrentUserId(authentication);
        groupService.deleteGroup(groupId, userId);
        return ResponseEntity.ok(ApiResponse.success("Group deleted successfully"));
    }

    @Operation(summary = "Add a member to group", description = "Adds a user to the group by email. Only the group creator can perform this action.")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Member added successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Group or user not found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "User is already a member"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    @PostMapping("/{groupId}/members")
    public ResponseEntity<ApiResponse<MemberResponse>> addMember(
            @PathVariable Long groupId,
            @Valid @RequestBody AddMemberRequest request,
            Authentication authentication) {
        Long userId = getCurrentUserId(authentication);
        MemberResponse member = groupService.addMember(groupId, request, userId);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(member, "Member added successfully"));
    }

    @Operation(summary = "List group members", description = "Returns all members of a group")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Members retrieved successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Group not found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Access denied")
    })
    @GetMapping("/{groupId}/members")
    public ResponseEntity<ApiResponse<List<MemberResponse>>> getGroupMembers(
            @PathVariable Long groupId,
            Authentication authentication) {
        Long userId = getCurrentUserId(authentication);
        List<MemberResponse> members = groupService.getGroupMembers(groupId, userId);
        return ResponseEntity.ok(ApiResponse.success(members, "Members retrieved successfully"));
    }

    @Operation(summary = "Remove a member from group", description = "Removes a member from the group. Only the group creator can perform this action.")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Member removed successfully"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Group or member not found"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    @DeleteMapping("/{groupId}/members/{memberId}")
    public ResponseEntity<ApiResponse<Void>> removeMember(
            @PathVariable Long groupId,
            @PathVariable Long memberId,
            Authentication authentication) {
        Long userId = getCurrentUserId(authentication);
        groupService.removeMember(groupId, memberId, userId);
        return ResponseEntity.ok(ApiResponse.success("Member removed successfully"));
    }

    /**
     * Extracts the current authenticated user's ID from the Authentication object.
     * The Authentication principal holds the email (from UserDetails), which is used
     * to look up the User entity and return its ID.
     */

    private Long getCurrentUserId(Authentication authentication) {
        // The authentication name is the email (from UserDetails)
        // We look up the user by email to get the ID
        String email = authentication.getName();
        return userService.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException("Authenticated user not found in database"))
                .getId();
    }
}
