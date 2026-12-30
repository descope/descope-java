package com.descope.sdk.mgmt.impl;

import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_DESCOPER_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_DESCOPER_LIST_LINK;
import static com.descope.utils.CollectionUtils.mapOf;

import com.descope.exception.DescopeException;
import com.descope.exception.ServerCommonException;
import com.descope.model.client.Client;
import com.descope.model.descoper.Descoper;
import com.descope.model.descoper.DescoperAttributes;
import com.descope.model.descoper.DescoperCreate;
import com.descope.model.descoper.DescoperCustomProjectRole;
import com.descope.model.descoper.DescoperCustomRoles;
import com.descope.model.descoper.DescoperCustomTagRole;
import com.descope.model.descoper.DescoperProjectRole;
import com.descope.model.descoper.DescoperRBAC;
import com.descope.model.descoper.DescoperResponse;
import com.descope.model.descoper.DescoperTagRole;
import com.descope.model.descoper.DescopersResponse;
import com.descope.proxy.ApiProxy;
import com.descope.sdk.mgmt.DescoperService;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;

public class DescoperServiceImpl extends ManagementsBase implements DescoperService {

  DescoperServiceImpl(Client client) {
    super(client);
  }

  @Override
  public DescopersResponse createDescopers(List<DescoperCreate> descopers) throws DescopeException {
    if (descopers == null || descopers.isEmpty()) {
      throw ServerCommonException.invalidArgument("descopers");
    }
    for (DescoperCreate descoper : descopers) {
      if (descoper == null) {
        throw ServerCommonException.invalidArgument("descopers");
      }
      if (StringUtils.isBlank(descoper.getLoginId())) {
        throw ServerCommonException.invalidArgument("loginId");
      }
      if (descoper.getRbac() == null) {
        throw ServerCommonException.invalidArgument("rbac");
      }
      validateRbac(descoper.getRbac());
    }
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.put(getUri(MANAGEMENT_DESCOPER_LINK), mapOf("descopers", descopers), DescopersResponse.class);
  }

  @Override
  public Descoper loadDescoper(String id) throws DescopeException {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }
    ApiProxy apiProxy = getApiProxy();
    DescoperResponse res =
        apiProxy.get(getQueryParamUri(MANAGEMENT_DESCOPER_LINK, mapOf("id", id)), DescoperResponse.class);
    return res == null ? null : res.getDescoper();
  }

  @Override
  public Descoper updateDescoper(String id, DescoperAttributes attributes, DescoperRBAC rbac)
      throws DescopeException {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }
    if (rbac != null) {
      validateRbac(rbac);
    }
    Map<String, Object> request = new HashMap<>();
    request.put("id", id);
    if (attributes != null) {
      request.put("attributes", attributes);
    }
    if (rbac != null) {
      request.put("rbac", rbac);
    }
    ApiProxy apiProxy = getApiProxy();
    DescoperResponse res = apiProxy.patch(getUri(MANAGEMENT_DESCOPER_LINK), request, DescoperResponse.class);
    return res == null ? null : res.getDescoper();
  }

  @Override
  public void deleteDescoper(String id) throws DescopeException {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }
    ApiProxy apiProxy = getApiProxy();
    apiProxy.delete(getQueryParamUri(MANAGEMENT_DESCOPER_LINK, mapOf("id", id)), null, Void.class);
  }

  @Override
  public DescopersResponse listDescopers() throws DescopeException {
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(MANAGEMENT_DESCOPER_LIST_LINK), Collections.emptyMap(), DescopersResponse.class);
  }

  private static void validateRbac(DescoperRBAC rbac) {
    if (rbac.getTags() != null) {
      for (DescoperTagRole tagRole : rbac.getTags()) {
        if (tagRole == null || tagRole.getRole() == null) {
          throw ServerCommonException.invalidArgument("role");
        }
      }
    }
    if (rbac.getProjects() != null) {
      for (DescoperProjectRole projectRole : rbac.getProjects()) {
        if (projectRole == null || projectRole.getRole() == null) {
          throw ServerCommonException.invalidArgument("role");
        }
      }
    }
    if (rbac.getCustomRoles() != null) {
      validateCustomRoles(rbac.getCustomRoles());
    }
  }

  private static void validateCustomRoles(DescoperCustomRoles customRoles) {
    if (customRoles.getProjects() != null) {
      for (DescoperCustomProjectRole projectRole : customRoles.getProjects()) {
        if (projectRole == null || StringUtils.isBlank(projectRole.getRole())) {
          throw ServerCommonException.invalidArgument("role");
        }
        if (projectRole.getProjectIds() == null || projectRole.getProjectIds().isEmpty()) {
          throw ServerCommonException.invalidArgument("projectIds");
        }
      }
    }
    if (customRoles.getTags() != null) {
      for (DescoperCustomTagRole tagRole : customRoles.getTags()) {
        if (tagRole == null || StringUtils.isBlank(tagRole.getRole())) {
          throw ServerCommonException.invalidArgument("role");
        }
        if (tagRole.getTags() == null || tagRole.getTags().isEmpty()) {
          throw ServerCommonException.invalidArgument("tags");
        }
      }
    }
  }
}
