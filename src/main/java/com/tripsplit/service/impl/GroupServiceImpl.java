package com.tripsplit.service.impl;

import com.tripsplit.dto.request.AddMemberRequest;
import com.tripsplit.dto.request.CreateGroupRequest;
import com.tripsplit.dto.request.UpdateGroupRequest;
import com.tripsplit.dto.response.GroupResponse;
import com.tripsplit.dto.response.MemberResponse;
import com.tripsplit.entity.Group;
import com.tripsplit.entity.GroupMember;
import com.tripsplit.entity.User;
import com.tripsplit.exception.DuplicateResourceException;
import com.tripsplit.exception.ResourceNotFoundException;
import com.tripsplit.exception.UnauthorizedException;
import com.tripsplit.repository.GroupMemberRepository;
import com.tripsplit.repository.GroupRepository;
import com.tripsplit.service.GroupService;
import com.tripsplit.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class GroupServiceImpl implements GroupService {

    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final UserService userService;

    @Override
    @Transactional
    public GroupResponse createGroup(CreateGroupRequest request, Long userId) {
        User creator = userService.findById(userId);

        Group group = Group.builder()
                .name(request.getName().trim())
                .description(request.getDescription() != null ? request.getDescription().trim() : null)
                .createdBy(creator)
                .build();

        Group savedGroup = groupRepository.save(group);

        // Auto-add the creator as a member
        GroupMember creatorMember = GroupMember.builder()
                .group(savedGroup)
                .user(creator)
                .build();
        groupMemberRepository.save(creatorMember);

        log.info("Group created: '{}' (id={}) by user {}", savedGroup.getName(), savedGroup.getId(), creator.getEmail());
        return mapToGroupResponse(savedGroup, 1);
    }

    @Override
    @Transactional(readOnly = true)
    public List<GroupResponse> getUserGroups(Long userId) {
        // Groups where user is the creator
        List<Group> createdGroups = groupRepository.findByCreatedById(userId);

        // Groups where user is a member (but not the creator)
        List<GroupMember> memberships = groupMemberRepository.findByUserId(userId);
        List<Group> memberGroups = memberships.stream()
                .map(GroupMember::getGroup)
                .filter(group -> !group.getCreatedBy().getId().equals(userId)) // exclude groups already in createdGroups
                .toList();

        // Combine both lists
        List<Group> allGroups = Stream.concat(createdGroups.stream(), memberGroups.stream())
                .distinct()
                .collect(Collectors.toList());

        return allGroups.stream()
                .map(group -> {
                    long memberCount = groupMemberRepository.countByGroupId(group.getId());
                    return mapToGroupResponse(group, memberCount);
                })
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public GroupResponse getGroup(Long groupId, Long userId) {
        Group group = findGroupById(groupId);
        validateGroupAccess(group, userId);

        long memberCount = groupMemberRepository.countByGroupId(groupId);
        return mapToGroupResponse(group, memberCount);
    }

    @Override
    @Transactional
    public GroupResponse updateGroup(Long groupId, UpdateGroupRequest request, Long userId) {
        Group group = findGroupById(groupId);
        validateGroupCreator(group, userId);

        group.setName(request.getName().trim());
        group.setDescription(request.getDescription() != null ? request.getDescription().trim() : null);

        Group savedGroup = groupRepository.save(group);
        log.info("Group updated: '{}' (id={}) by user {}", savedGroup.getName(), savedGroup.getId(), userId);

        long memberCount = groupMemberRepository.countByGroupId(groupId);
        return mapToGroupResponse(savedGroup, memberCount);
    }

    @Override
    @Transactional
    public void deleteGroup(Long groupId, Long userId) {
        Group group = findGroupById(groupId);
        validateGroupCreator(group, userId);

        groupRepository.delete(group);
        log.info("Group deleted: '{}' (id={}) by user {}", group.getName(), group.getId(), userId);
    }

    @Override
    @Transactional
    public MemberResponse addMember(Long groupId, AddMemberRequest request, Long userId) {
        Group group = findGroupById(groupId);
        validateGroupCreator(group, userId);

        User userToAdd = userService.findByEmail(request.getEmail())
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", request.getEmail()));

        if (groupMemberRepository.existsByGroupIdAndUserId(groupId, userToAdd.getId())) {
            log.warn("User {} is already a member of group {}", userToAdd.getEmail(), groupId);
            throw new DuplicateResourceException("User is already a member of this group");
        }

        GroupMember member = GroupMember.builder()
                .group(group)
                .user(userToAdd)
                .build();

        GroupMember savedMember = groupMemberRepository.save(member);
        log.info("User {} added to group {} by {}", userToAdd.getEmail(), groupId, userId);

        return mapToMemberResponse(savedMember);
    }

    @Override
    @Transactional(readOnly = true)
    public List<MemberResponse> getGroupMembers(Long groupId, Long userId) {
        Group group = findGroupById(groupId);
        validateGroupAccess(group, userId);

        List<GroupMember> members = groupMemberRepository.findByGroupId(groupId);

        return members.stream()
                .map(this::mapToMemberResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void removeMember(Long groupId, Long memberId, Long userId) {
        Group group = findGroupById(groupId);
        validateGroupCreator(group, userId);

        GroupMember member = groupMemberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("GroupMember", "id", memberId));

        if (!member.getGroup().getId().equals(groupId)) {
            throw new ResourceNotFoundException("GroupMember", "id", memberId);
        }

        // Prevent removing the group creator
        if (member.getUser().getId().equals(group.getCreatedBy().getId())) {
            throw new UnauthorizedException("Cannot remove the group creator from the group");
        }

        groupMemberRepository.delete(member);
        log.info("Member {} removed from group {} by user {}", member.getUser().getEmail(), groupId, userId);
    }

    private Group findGroupById(Long groupId) {
        return groupRepository.findById(groupId)
                .orElseThrow(() -> new ResourceNotFoundException("Group", "id", groupId));
    }

    private void validateGroupCreator(Group group, Long userId) {
        if (!group.getCreatedBy().getId().equals(userId)) {
            log.warn("User {} attempted to modify group {} but is not the creator", userId, group.getId());
            throw new UnauthorizedException("Only the group creator can perform this action");
        }
    }

    private void validateGroupAccess(Group group, Long userId) {
        boolean isCreator = group.getCreatedBy().getId().equals(userId);
        boolean isMember = groupMemberRepository.existsByGroupIdAndUserId(group.getId(), userId);

        if (!isCreator && !isMember) {
            log.warn("User {} attempted to access group {} but is not a member", userId, group.getId());
            throw new UnauthorizedException("You do not have access to this group");
        }
    }

    private GroupResponse mapToGroupResponse(Group group, long memberCount) {
        return GroupResponse.builder()
                .id(group.getId())
                .name(group.getName())
                .description(group.getDescription())
                .createdBy(MemberResponse.UserInfo.builder()
                        .id(group.getCreatedBy().getId())
                        .fullName(group.getCreatedBy().getFullName())
                        .email(group.getCreatedBy().getEmail())
                        .build())
                .memberCount(memberCount)
                .createdAt(group.getCreatedAt())
                .updatedAt(group.getUpdatedAt())
                .build();
    }

    private MemberResponse mapToMemberResponse(GroupMember member) {
        return MemberResponse.builder()
                .id(member.getId())
                .user(MemberResponse.UserInfo.builder()
                        .id(member.getUser().getId())
                        .fullName(member.getUser().getFullName())
                        .email(member.getUser().getEmail())
                        .build())
                .joinedAt(member.getJoinedAt())
                .build();
    }
}
