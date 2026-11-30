package com.descope.sdk.mgmt.impl;

import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_MANAGEMENT_KEY_DELETE_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_MANAGEMENT_KEY_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_MANAGEMENT_KEY_SEARCH_LINK;
import static com.descope.utils.CollectionUtils.addIfNotNull;
import static com.descope.utils.CollectionUtils.mapOf;

import com.descope.enums.ManagementKeyStatus;
import com.descope.exception.DescopeException;
import com.descope.exception.ServerCommonException;
import com.descope.model.client.Client;
import com.descope.model.managementkey.ManagementKey;
import com.descope.model.managementkey.ManagementKeyCreateOptions;
import com.descope.model.managementkey.ManagementKeyCreateResponse;
import com.descope.model.managementkey.ManagementKeyReBac;
import com.descope.model.managementkey.ManagementKeyResponse;
import com.descope.model.managementkey.ManagementKeyUpdateOptions;
import com.descope.model.managementkey.ManagementKeysDeleteResponse;
import com.descope.model.managementkey.ManagementKeysResponse;
import com.descope.proxy.ApiProxy;
import com.descope.sdk.mgmt.ManagementKeyService;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;

public class ManagementKeyServiceImpl extends ManagementsBase implements ManagementKeyService {

  ManagementKeyServiceImpl(Client client) {
    super(client);
  }

  @Override
  public ManagementKeyCreateResponse createManagementKey(String name, ManagementKeyReBac reBac,
      ManagementKeyCreateOptions options) throws DescopeException {
    if (StringUtils.isBlank(name)) {
      throw ServerCommonException.invalidArgument("name");
    }
    if (reBac == null) {
      throw ServerCommonException.invalidArgument("reBac");
    }
    Map<String, Object> request = new HashMap<>();
    request.put("name", name);
    request.put("reBac", reBac);
    if (options != null) {
      addIfNotNull(request, "description", options.getDescription());
      // 64-bit integers travel as strings
      if (options.getExpiresIn() != null) {
        request.put("expiresIn", String.valueOf(options.getExpiresIn()));
      }
      if (options.getExpireTime() != null) {
        request.put("expireTime", String.valueOf(options.getExpireTime()));
      }
      addIfNotNull(request, "permittedIps", options.getPermittedIps());
      addIfNotNull(request, "trustedIssuer", options.getTrustedIssuer());
    }
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.put(getUri(MANAGEMENT_MANAGEMENT_KEY_LINK), request, ManagementKeyCreateResponse.class);
  }

  @Override
  public ManagementKey loadManagementKey(String id) throws DescopeException {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }
    ApiProxy apiProxy = getApiProxy();
    ManagementKeyResponse res =
        apiProxy.get(getQueryParamUri(MANAGEMENT_MANAGEMENT_KEY_LINK, mapOf("id", id)), ManagementKeyResponse.class);
    return res == null ? null : res.getKey();
  }

  @Override
  public ManagementKey updateManagementKey(String id, String name, String description, ManagementKeyStatus status,
      ManagementKeyUpdateOptions options) throws DescopeException {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }
    if (StringUtils.isBlank(name)) {
      throw ServerCommonException.invalidArgument("name");
    }
    if (StringUtils.isBlank(description)) {
      throw ServerCommonException.invalidArgument("description");
    }
    if (status == null) {
      throw ServerCommonException.invalidArgument("status");
    }
    Map<String, Object> request = new HashMap<>();
    request.put("id", id);
    request.put("name", name);
    request.put("description", description);
    request.put("status", status);
    if (options != null) {
      addIfNotNull(request, "permittedIps", options.getPermittedIps());
      addIfNotNull(request, "reBac", options.getReBac());
      addIfNotNull(request, "trustedIssuer", options.getTrustedIssuer());
    }
    ApiProxy apiProxy = getApiProxy();
    ManagementKeyResponse res =
        apiProxy.patch(getUri(MANAGEMENT_MANAGEMENT_KEY_LINK), request, ManagementKeyResponse.class);
    return res == null ? null : res.getKey();
  }

  @Override
  public int deleteManagementKeys(List<String> ids) throws DescopeException {
    if (ids == null || ids.isEmpty()) {
      throw ServerCommonException.invalidArgument("ids");
    }
    for (String id : ids) {
      if (StringUtils.isBlank(id)) {
        throw ServerCommonException.invalidArgument("ids");
      }
    }
    ApiProxy apiProxy = getApiProxy();
    ManagementKeysDeleteResponse res = apiProxy.post(getUri(MANAGEMENT_MANAGEMENT_KEY_DELETE_LINK),
        mapOf("ids", ids), ManagementKeysDeleteResponse.class);
    return res == null || res.getTotal() == null ? 0 : res.getTotal();
  }

  @Override
  public List<ManagementKey> searchManagementKeys() throws DescopeException {
    ApiProxy apiProxy = getApiProxy();
    ManagementKeysResponse res =
        apiProxy.get(getUri(MANAGEMENT_MANAGEMENT_KEY_SEARCH_LINK), ManagementKeysResponse.class);
    return res == null ? null : res.getKeys();
  }
}
