package com.descope.sdk.mgmt.impl;

import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_SCIM_KEY_ACTIVATE_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_SCIM_KEY_CREATE_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_SCIM_KEY_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_SCIM_KEY_REVOKE_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_SCIM_KEY_ROTATE_LINK;

import com.descope.enums.ScimKeyRevokeMode;
import com.descope.exception.DescopeException;
import com.descope.exception.ServerCommonException;
import com.descope.model.client.Client;
import com.descope.model.scim.SCIMAccessKey;
import com.descope.model.scim.SCIMAccessKeyCreateRequest;
import com.descope.model.scim.SCIMAccessKeyResponse;
import com.descope.model.scim.SCIMAccessKeyRotateRequest;
import com.descope.model.scim.SCIMAccessKeysResponse;
import com.descope.model.scim.SCIMActivateAccessKeysResponse;
import com.descope.model.scim.SCIMRevokeAccessKeysResponse;
import com.descope.proxy.ApiProxy;
import com.descope.sdk.mgmt.ScimService;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;

public class ScimServiceImpl extends ManagementsBase implements ScimService {

  ScimServiceImpl(Client client) {
    super(client);
  }

  @Override
  public SCIMAccessKeyResponse createKey(SCIMAccessKeyCreateRequest request) throws DescopeException {
    if (request == null || StringUtils.isBlank(request.getTenantId())) {
      throw ServerCommonException.invalidArgument("tenantId");
    }
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(MANAGEMENT_SCIM_KEY_CREATE_LINK), request, SCIMAccessKeyResponse.class);
  }

  @Override
  public SCIMAccessKeyResponse rotateKey(SCIMAccessKeyRotateRequest request) throws DescopeException {
    if (request == null || StringUtils.isBlank(request.getTenantId())) {
      throw ServerCommonException.invalidArgument("tenantId");
    }
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(MANAGEMENT_SCIM_KEY_ROTATE_LINK), request, SCIMAccessKeyResponse.class);
  }

  @Override
  public List<SCIMAccessKey> loadKeys(String tenantId, String ssoId) throws DescopeException {
    if (StringUtils.isBlank(tenantId)) {
      throw ServerCommonException.invalidArgument("tenantId");
    }
    Map<String, String> params = new LinkedHashMap<>();
    params.put("tenantId", tenantId);
    if (StringUtils.isNotBlank(ssoId)) {
      params.put("ssoId", ssoId);
    }
    ApiProxy apiProxy = getApiProxy();
    SCIMAccessKeysResponse res =
        apiProxy.get(getQueryParamUri(MANAGEMENT_SCIM_KEY_LINK, params), SCIMAccessKeysResponse.class);
    return res == null ? null : res.getKeys();
  }

  @Override
  public List<String> revokeKeys(String tenantId, String ssoId, ScimKeyRevokeMode revokeMode)
      throws DescopeException {
    if (StringUtils.isBlank(tenantId)) {
      throw ServerCommonException.invalidArgument("tenantId");
    }
    Map<String, Object> request = keysRequest(tenantId, ssoId);
    if (revokeMode != null) {
      request.put("revokeMode", revokeMode);
    }
    ApiProxy apiProxy = getApiProxy();
    SCIMRevokeAccessKeysResponse res =
        apiProxy.post(getUri(MANAGEMENT_SCIM_KEY_REVOKE_LINK), request, SCIMRevokeAccessKeysResponse.class);
    return res == null ? null : res.getRevokedKeyIds();
  }

  @Override
  public List<String> activateKeys(String tenantId, String ssoId, List<String> keyIds) throws DescopeException {
    if (StringUtils.isBlank(tenantId)) {
      throw ServerCommonException.invalidArgument("tenantId");
    }
    if (keyIds == null || keyIds.isEmpty()) {
      throw ServerCommonException.invalidArgument("keyIds");
    }
    for (String keyId : keyIds) {
      if (StringUtils.isBlank(keyId)) {
        throw ServerCommonException.invalidArgument("keyIds");
      }
    }
    Map<String, Object> request = keysRequest(tenantId, ssoId);
    request.put("keyIds", keyIds);
    ApiProxy apiProxy = getApiProxy();
    SCIMActivateAccessKeysResponse res =
        apiProxy.post(getUri(MANAGEMENT_SCIM_KEY_ACTIVATE_LINK), request, SCIMActivateAccessKeysResponse.class);
    return res == null ? null : res.getActivatedKeyIds();
  }

  private static Map<String, Object> keysRequest(String tenantId, String ssoId) {
    Map<String, Object> request = new HashMap<>();
    request.put("tenantId", tenantId);
    if (StringUtils.isNotBlank(ssoId)) {
      request.put("ssoId", ssoId);
    }
    return request;
  }
}
