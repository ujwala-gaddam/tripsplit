package com.tripsplit.service;

import com.tripsplit.dto.response.ActivityResponse;
import com.tripsplit.entity.Activity;
import com.tripsplit.entity.Group;
import com.tripsplit.entity.User;
import com.tripsplit.exception.ResourceNotFoundException;
import com.tripsplit.exception.UnauthorizedException;
import com.tripsplit.repository.ActivityRepository;
import com.tripsplit.repository.GroupMemberRepository;
import com.tripsplit.repository.GroupRepository;
import com.tripsplit.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ActivityService {

    private final ActivityRepository activityRepository;
    private final GroupRepository groupRepository;
    private final UserRepository userRepository;
    private final GroupMemberRepository groupMemberRepository;

    /**
     * Logs an activity entry for a given group and user.
     *
     * @param groupId     the ID of the group where the action occurred
     * @param userId      the ID of the user who performed the action
     * @param action      the type of action performed
     * @param description a human-readable description of the action
     */
    @Transactional
    public void logActivity(Long groupId, Long userId, Activity.ActivityAction action, String description) {
        log.debug("Logging activity: groupId={}, userId={}, action={}, description={}",
                groupId, userId, action, description);

        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group", "id", groupId));

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        Activity activity = Activity.builder()
                .group(group)
                .user(user)
                .action(action)
                .description(description)
                .build();

        activityRepository.save(activity);
    }

    /**
     * Retrieves all activities for a given group, sorted newest first.
     *
     * @param groupId        the ID of the group
     * @param currentUserId  the ID of the requesting user (for membership validation)
     * @return list of ActivityResponse DTOs
     */
    @Transactional(readOnly = true)
    public List<ActivityResponse> getGroupActivities(Long groupId, Long currentUserId) {
        // Verify the requesting user is a member of this group
        if (!groupMemberRepository.existsByGroupIdAndUserId(groupId, currentUserId)) {
            throw new UnauthorizedException("You are not a member of this group");
        }

        // Verify the group exists
        if (!groupRepository.existsById(groupId)) {
            throw new ResourceNotFoundException("Group", "id", groupId);
        }

        List<Activity> activities = activityRepository.findByGroupIdOrderByCreatedAtDesc(groupId);

        return activities.stream()
                .map(this::toActivityResponse)
                .collect(Collectors.toList());
    }

    /**
     * Converts an Activity entity to an ActivityResponse DTO.
     */
    private ActivityResponse toActivityResponse(Activity activity) {
        return ActivityResponse.builder()
                .id(activity.getId())
                .groupId(activity.getGroup().getId())
                .groupName(activity.getGroup().getName())
                .userId(activity.getUser().getId())
                .username(activity.getUser().getUsername())
                .displayName(activity.getUser().getDisplayName())
                .action(activity.getAction().name())
                .description(activity.getDescription())
                .createdAt(activity.getCreatedAt())
                .build();
    }
}
