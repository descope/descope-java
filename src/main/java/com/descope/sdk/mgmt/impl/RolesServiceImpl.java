package com.descope.sdk.mgmt.impl;

import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_ROLES_CREATE_BATCH_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_ROLES_CREATE_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_ROLES_DELETE_BATCH_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_ROLES_DELETE_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_ROLES_LOAD_ALL_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_ROLES_SEARCH_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_ROLES_UPDATE_BATCH_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_ROLES_UPDATE_LINK;
import static com.descope.utils.CollectionUtils.mapOf;

import com.descope.exception.DescopeException;
import com.descope.exception.ServerCommonException;
import com.descope.model.client.Client;
import com.descope.model.roles.Role;
import com.descope.model.roles.RoleResponse;
import com.descope.model.roles.RoleSearchOptions;
import com.descope.model.roles.RoleUpdateRequest;
import com.descope.proxy.ApiProxy;
import com.descope.sdk.mgmt.RolesService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

class RolesServiceImpl extends ManagementsBase implements RolesService {

  RolesServiceImpl(Client client) {
    super(client);
  }

  @Override
  public void create(String name, String description, List<String> permissionNames) throws DescopeException {
    this.create(name, "", description, permissionNames);
  }

  @Override
  public void create(String name, String tenantId, String description, List<String> permissionNames)
      throws DescopeException {
    if (StringUtils.isBlank(name)) {
      throw ServerCommonException.invalidArgument("Name");
    }
    Map<String, Object> request = mapOf("name", name, "description", description, "tenantId", tenantId);
    if (permissionNames != null) {
      request.put("permissionNames", permissionNames);
    }
    ApiProxy apiProxy = getApiProxy();
    apiProxy.post(getUri(MANAGEMENT_ROLES_CREATE_LINK), request, Void.class);
  }

  @Override
  public RoleResponse createBatch(List<Role> roles) throws DescopeException {
    if (CollectionUtils.isEmpty(roles)) {
      throw ServerCommonException.invalidArgument("roles");
    }
    // createdTime is not a create field
    List<Role> toCreate = new ArrayList<>(roles.size());
    for (Role r : roles) {
      toCreate.add(new Role(r.getName(), r.getTenantId(), r.getDescription(), r.getPermissionNames(), null));
    }
    Map<String, Object> request = mapOf("roles", toCreate);
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(MANAGEMENT_ROLES_CREATE_BATCH_LINK), request, RoleResponse.class);
  }

  @Override
  public void update(String name, String newName, String description, List<String> permissionNames)
      throws DescopeException {
    this.update(name, "", newName, description, permissionNames);
  }

  @Override
  public void update(String name, String tenantId, String newName, String description, List<String> permissionNames)
      throws DescopeException {
    if (StringUtils.isBlank(name)) {
      throw ServerCommonException.invalidArgument("Name");
    }
    if (StringUtils.isBlank(newName)) {
      throw ServerCommonException.invalidArgument("NewName");
    }
    Map<String, Object> request = mapOf("name", name, "newName", newName, "description", description, "permissionNames",
        permissionNames, "tenantId", tenantId);
    ApiProxy apiProxy = getApiProxy();
    apiProxy.post(getUri(MANAGEMENT_ROLES_UPDATE_LINK), request, Void.class);
  }

  @Override
  public RoleResponse updateBatch(List<RoleUpdateRequest> roles) throws DescopeException {
    if (CollectionUtils.isEmpty(roles)) {
      throw ServerCommonException.invalidArgument("roles");
    }
    Map<String, Object> request = mapOf("roles", roles);
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(MANAGEMENT_ROLES_UPDATE_BATCH_LINK), request, RoleResponse.class);
  }

  @Override
  public void delete(String name) throws DescopeException {
    this.delete(name, "");
  }

  @Override
  public void delete(String name, String tenantId) throws DescopeException {
    if (StringUtils.isBlank(name)) {
      throw ServerCommonException.invalidArgument("Name");
    }
    Map<String, String> request = mapOf("name", name, "tenantId", tenantId);
    ApiProxy apiProxy = getApiProxy();
    apiProxy.post(getUri(MANAGEMENT_ROLES_DELETE_LINK), request, Void.class);
  }

  @Override
  public void deleteWithId(String id, String tenantId) throws DescopeException {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }
    Map<String, String> request = mapOf("id", id, "tenantId", tenantId);
    ApiProxy apiProxy = getApiProxy();
    apiProxy.post(getUri(MANAGEMENT_ROLES_DELETE_LINK), request, Void.class);
  }

  @Override
  public void deleteBatch(List<String> roleNames, String tenantId, List<String> roleIds) throws DescopeException {
    if (CollectionUtils.isEmpty(roleNames) && CollectionUtils.isEmpty(roleIds)) {
      throw ServerCommonException.invalidArgument("roleNames");
    }
    Map<String, Object> request = mapOf("roleNames", roleNames, "tenantId", tenantId, "roleIds", roleIds);
    ApiProxy apiProxy = getApiProxy();
    apiProxy.post(getUri(MANAGEMENT_ROLES_DELETE_BATCH_LINK), request, Void.class);
  }

  @Override
  public RoleResponse loadAll() throws DescopeException {
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.get(getUri(MANAGEMENT_ROLES_LOAD_ALL_LINK), RoleResponse.class);
  }

  @Override
  public RoleResponse search(RoleSearchOptions roleSearchOptions) throws DescopeException {
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(MANAGEMENT_ROLES_SEARCH_LINK), roleSearchOptions, RoleResponse.class);
  }
}
