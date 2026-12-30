package com.descope.sdk.mgmt.impl;

import static com.descope.literals.Routes.ManagementEndPoints.GROUP_ADD_MEMBERS_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.GROUP_ADD_ROLES_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.GROUP_CREATE_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.GROUP_DELETE_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.GROUP_IMPORT_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.GROUP_LOAD_ALL_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.GROUP_REMOVE_MEMBERS_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.GROUP_REMOVE_ROLES_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.GROUP_UPDATE_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.LOAD_ALL_FOR_GROUP_MEMBERS_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.LOAD_ALL_GROUP_MEMBERS_LINK;
import static com.descope.utils.CollectionUtils.addIfNotNull;
import static com.descope.utils.CollectionUtils.mapOf;

import com.descope.exception.DescopeException;
import com.descope.exception.ServerCommonException;
import com.descope.model.client.Client;
import com.descope.model.group.Group;
import com.descope.model.group.GroupImportRequest;
import com.descope.model.group.GroupImportResponse;
import com.descope.model.group.GroupImportResult;
import com.descope.model.group.GroupRequest;
import com.descope.model.group.GroupResponse;
import com.descope.proxy.ApiProxy;
import com.descope.sdk.mgmt.GroupService;
import com.fasterxml.jackson.core.type.TypeReference;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

class GroupServiceImpl extends ManagementsBase implements GroupService {
  GroupServiceImpl(Client client) {
    super(client);
  }

  @Override
  public List<Group> loadAllGroups(String tenantID) throws DescopeException {
    return loadAllGroups(tenantID, null);
  }

  @Override
  public List<Group> loadAllGroups(String tenantID, String ssoId) throws DescopeException {
    if (StringUtils.isBlank(tenantID)) {
      throw ServerCommonException.invalidArgument("TenantId");
    }
    Map<String, String> request = mapOf("tenantId", tenantID);
    if (StringUtils.isNotBlank(ssoId)) {
      request.put("ssoId", ssoId);
    }
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.postAndGetArray(
        getUri(GROUP_LOAD_ALL_LINK), request, new TypeReference<List<Group>>() {});
  }

  @Override
  public List<Group> loadAllGroupsForMembers(
      String tenantID, List<String> userIDs, List<String> loginIDs) throws DescopeException {
    return loadAllGroupsForMembers(tenantID, userIDs, loginIDs, null);
  }

  @Override
  public List<Group> loadAllGroupsForMembers(
      String tenantID, List<String> userIDs, List<String> loginIDs, String ssoId) throws DescopeException {
    if (StringUtils.isBlank(tenantID)) {
      throw ServerCommonException.invalidArgument("TenantId");
    }
    if (userIDs.isEmpty() && loginIDs.isEmpty()) {
      throw ServerCommonException.invalidArgument("userIDs and loginIDs");
    }
    Map<String, Object> request =
        mapOf("tenantId", tenantID, "loginIds", loginIDs, "userIds", userIDs);
    if (StringUtils.isNotBlank(ssoId)) {
      request.put("ssoId", ssoId);
    }
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.postAndGetArray(
        getUri(LOAD_ALL_FOR_GROUP_MEMBERS_LINK), request, new TypeReference<List<Group>>() {});
  }

  @Override
  public List<Group> loadAllGroupMembers(String tenantID, String groupID) throws DescopeException {
    return loadAllGroupMembers(tenantID, groupID, null);
  }

  @Override
  public List<Group> loadAllGroupMembers(String tenantID, String groupID, String ssoId)
      throws DescopeException {
    if (StringUtils.isBlank(tenantID)) {
      throw ServerCommonException.invalidArgument("TenantId");
    }
    if (StringUtils.isBlank(groupID)) {
      throw ServerCommonException.invalidArgument("GroupID");
    }
    Map<String, String> request = mapOf("tenantId", tenantID, "groupId", groupID);
    if (StringUtils.isNotBlank(ssoId)) {
      request.put("ssoId", ssoId);
    }
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.postAndGetArray(
        getUri(LOAD_ALL_GROUP_MEMBERS_LINK), request, new TypeReference<List<Group>>() {});
  }

  @Override
  public Group create(String tenantID, GroupRequest request) throws DescopeException {
    if (StringUtils.isBlank(tenantID)) {
      throw ServerCommonException.invalidArgument("TenantId");
    }
    Map<String, Object> body = groupSettings(tenantID, request);
    addIfNotNull(body, "userIds", request.getUserIds());
    addIfNotNull(body, "loginIds", request.getLoginIds());
    return postForGroup(GROUP_CREATE_LINK, body);
  }

  @Override
  public Group update(String tenantID, String groupID, GroupRequest request) throws DescopeException {
    validateGroup(tenantID, groupID);
    Map<String, Object> body = groupSettings(tenantID, request);
    // An update does not change the members, so fail instead of silently dropping them
    if (CollectionUtils.isNotEmpty(request.getUserIds()) || CollectionUtils.isNotEmpty(request.getLoginIds())) {
      throw ServerCommonException.invalidArgument("userIds and loginIds");
    }
    body.put("groupId", groupID);
    return postForGroup(GROUP_UPDATE_LINK, body);
  }

  @Override
  public void delete(String tenantID, String groupID) throws DescopeException {
    validateGroup(tenantID, groupID);
    Map<String, String> request = mapOf("tenantId", tenantID, "groupId", groupID);
    ApiProxy apiProxy = getApiProxy();
    apiProxy.post(getUri(GROUP_DELETE_LINK), request, Void.class);
  }

  @Override
  public Group addMembers(String tenantID, String groupID, List<String> userIDs, List<String> loginIDs)
      throws DescopeException {
    return updateMembers(GROUP_ADD_MEMBERS_LINK, tenantID, groupID, userIDs, loginIDs);
  }

  @Override
  public Group removeMembers(String tenantID, String groupID, List<String> userIDs, List<String> loginIDs)
      throws DescopeException {
    return updateMembers(GROUP_REMOVE_MEMBERS_LINK, tenantID, groupID, userIDs, loginIDs);
  }

  @Override
  public Group addRoles(String tenantID, String groupID, List<String> roleNames) throws DescopeException {
    return updateRoles(GROUP_ADD_ROLES_LINK, tenantID, groupID, roleNames);
  }

  @Override
  public Group removeRoles(String tenantID, String groupID, List<String> roleNames) throws DescopeException {
    return updateRoles(GROUP_REMOVE_ROLES_LINK, tenantID, groupID, roleNames);
  }

  @Override
  public List<GroupImportResult> importGroups(List<GroupImportRequest> groups) throws DescopeException {
    if (CollectionUtils.isEmpty(groups)) {
      throw ServerCommonException.invalidArgument("groups");
    }
    Map<String, Object> request = mapOf("groups", groups);
    ApiProxy apiProxy = getApiProxy();
    GroupImportResponse res = apiProxy.post(getUri(GROUP_IMPORT_LINK), request, GroupImportResponse.class);
    return res == null || res.getResults() == null ? Collections.emptyList() : res.getResults();
  }

  private static void validateGroup(String tenantID, String groupID) {
    if (StringUtils.isBlank(tenantID)) {
      throw ServerCommonException.invalidArgument("TenantId");
    }
    if (StringUtils.isBlank(groupID)) {
      throw ServerCommonException.invalidArgument("GroupID");
    }
  }

  // The settings create and update share; the name is required by both
  private static Map<String, Object> groupSettings(String tenantID, GroupRequest request) {
    if (request == null || StringUtils.isBlank(request.getName())) {
      throw ServerCommonException.invalidArgument("Name");
    }
    Map<String, Object> body = mapOf("tenantId", tenantID, "name", request.getName());
    addIfNotNull(body, "description", request.getDescription());
    addIfNotNull(body, "roleNames", request.getRoleNames());
    addIfNotNull(body, "fgaRelations", request.getFgaRelations());
    return body;
  }

  private Group updateMembers(String link, String tenantID, String groupID, List<String> userIDs,
      List<String> loginIDs) {
    validateGroup(tenantID, groupID);
    if (CollectionUtils.isEmpty(userIDs) && CollectionUtils.isEmpty(loginIDs)) {
      throw ServerCommonException.invalidArgument("userIDs and loginIDs");
    }
    Map<String, Object> request = mapOf("tenantId", tenantID, "groupId", groupID);
    addIfNotNull(request, "userIds", userIDs);
    addIfNotNull(request, "loginIds", loginIDs);
    return postForGroup(link, request);
  }

  private Group updateRoles(String link, String tenantID, String groupID, List<String> roleNames) {
    validateGroup(tenantID, groupID);
    if (CollectionUtils.isEmpty(roleNames)) {
      throw ServerCommonException.invalidArgument("roleNames");
    }
    Map<String, Object> request = mapOf("tenantId", tenantID, "groupId", groupID, "roleNames", roleNames);
    return postForGroup(link, request);
  }

  private Group postForGroup(String link, Map<String, Object> request) {
    ApiProxy apiProxy = getApiProxy();
    GroupResponse res = apiProxy.post(getUri(link), request, GroupResponse.class);
    return res == null ? null : res.getGroup();
  }
}
