package com.tripsplit.service;

import com.tripsplit.dto.request.AddMemberRequest;
import com.tripsplit.dto.request.CreateGroupRequest;
import com.tripsplit.dto.request.UpdateGroupRequest;
import com.tripsplit.dto.response.GroupResponse;
import com.tripsplit.dto.response.MemberResponse;

import java.util.List;

public interface GroupService {

    GroupResponse createGroup(CreateGroupRequest request, Long userId);

    List<GroupResponse> getUserGroups(Long userId);

    GroupResponse getGroup(Long groupId, Long userId);

    GroupResponse updateGroup(Long groupId, UpdateGroupRequest request, Long userId);

    void deleteGroup(Long groupId, Long userId);

    MemberResponse addMember(Long groupId, AddMemberRequest request, Long userId);

    List<MemberResponse> getGroupMembers(Long groupId, Long userId);

    void removeMember(Long groupId, Long memberId, Long userId);
}
