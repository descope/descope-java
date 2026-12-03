package com.descope.sdk.mgmt.impl;

import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_INBOUND_ADD_SECRET;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_INBOUND_CREATE_APP;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_INBOUND_CREATE_CONSENT;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_INBOUND_DELETE_APP;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_INBOUND_DELETE_APPS;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_INBOUND_DELETE_CONSENT;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_INBOUND_DELETE_TENANT_CONSENT;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_INBOUND_GET_SECRET;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_INBOUND_LOAD_APP;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_INBOUND_LOAD_APPS;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_INBOUND_PATCH_APP;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_INBOUND_REVOKE_SECRET;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_INBOUND_ROTATE_SECRET;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_INBOUND_SEARCH_CONSENT;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_INBOUND_UPDATE_APP;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_INBOUND_V2_CREATE_APP;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_INBOUND_V2_LOAD_APP;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_INBOUND_V2_LOAD_APPS;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_INBOUND_V2_PATCH_APP;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_INBOUND_V2_UPDATE_APP;
import static com.descope.utils.CollectionUtils.mapOf;

import com.descope.exception.DescopeException;
import com.descope.exception.ServerCommonException;
import com.descope.model.client.Client;
import com.descope.model.inbound.InboundApp;
import com.descope.model.inbound.InboundAppConsent;
import com.descope.model.inbound.InboundAppConsentCreateRequest;
import com.descope.model.inbound.InboundAppConsentCreateResponse;
import com.descope.model.inbound.InboundAppConsentDeleteOptions;
import com.descope.model.inbound.InboundAppConsentSearchOptions;
import com.descope.model.inbound.InboundAppConsentSearchResponse;
import com.descope.model.inbound.InboundAppCreateResponse;
import com.descope.model.inbound.InboundAppLoadAllOptions;
import com.descope.model.inbound.InboundAppRequest;
import com.descope.model.inbound.InboundAppSecret;
import com.descope.model.inbound.InboundAppSecretAddResponse;
import com.descope.model.inbound.InboundAppSecretMeta;
import com.descope.model.inbound.InboundAppSecretRevokeResponse;
import com.descope.model.inbound.InboundAppTenantConsentDeleteOptions;
import com.descope.model.inbound.InboundAppV2;
import com.descope.model.inbound.InboundAppV2CreateRequest;
import com.descope.model.inbound.InboundAppV2CreateResponse;
import com.descope.model.inbound.InboundAppV2LoadAllOptions;
import com.descope.model.inbound.InboundAppV2PatchRequest;
import com.descope.model.inbound.InboundAppV2UpdateRequest;
import com.descope.model.inbound.LoadAllApplicationsResponse;
import com.descope.model.inbound.LoadAllApplicationsV2Response;
import com.descope.proxy.ApiProxy;
import com.descope.sdk.mgmt.InboundAppsService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;

public class InboundAppsServiceImpl extends ManagementsBase implements InboundAppsService {

  InboundAppsServiceImpl(Client client) {
    super(client);
  }

  @Override
  public InboundAppCreateResponse createApplication(InboundAppRequest request) throws DescopeException {
    if (request == null) {
      throw ServerCommonException.invalidArgument("request");
    }
    if (StringUtils.isBlank(request.getName())) {
      throw ServerCommonException.invalidArgument("request.name");
    }

    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(MANAGEMENT_INBOUND_CREATE_APP), request, InboundAppCreateResponse.class);
  }

  @Override
  public void updateApplication(InboundAppRequest request) throws DescopeException {
    if (request == null) {
      throw ServerCommonException.invalidArgument("request");
    }

    if (StringUtils.isBlank(request.getId())) {
      throw ServerCommonException.invalidArgument("request.id");
    }

    if (StringUtils.isBlank(request.getName())) {
      throw ServerCommonException.invalidArgument("request.name");
    }

    ApiProxy apiProxy = getApiProxy();
    apiProxy.post(getUri(MANAGEMENT_INBOUND_UPDATE_APP), request, Void.class);
  }

  @Override
  public void patchApplication(InboundAppRequest request) throws DescopeException {
    if (request == null) {
      throw ServerCommonException.invalidArgument("request");
    }

    if (StringUtils.isBlank(request.getId())) {
      throw ServerCommonException.invalidArgument("request.id");
    }

    ApiProxy apiProxy = getApiProxy();
    apiProxy.post(getUri(MANAGEMENT_INBOUND_PATCH_APP), request, Void.class);
  }

  @Override
  public void deleteApplication(String id) throws DescopeException {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }
    ApiProxy apiProxy = getApiProxy();
    apiProxy.post(getUri(MANAGEMENT_INBOUND_DELETE_APP), mapOf("id", id), Void.class);
  }

  @Override
  public InboundApp loadApplication(String id) throws DescopeException {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }

    ApiProxy apiProxy = getApiProxy();
    return apiProxy.get(getQueryParamUri(MANAGEMENT_INBOUND_LOAD_APP, mapOf("id", id)), InboundApp.class);
  }

  @Override
  public InboundApp loadApplicationByClientId(String id) throws DescopeException {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }

    ApiProxy apiProxy = getApiProxy();
    return apiProxy.get(getQueryParamUri(MANAGEMENT_INBOUND_LOAD_APP, mapOf("clientId", id)), InboundApp.class);
  }

  @Override
  public String getApplicationSecret(String id) throws DescopeException {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }
    ApiProxy apiProxy = getApiProxy();
    InboundAppSecret clearText = apiProxy.get(getQueryParamUri(MANAGEMENT_INBOUND_GET_SECRET, mapOf("id", id)),
        InboundAppSecret.class);
    return clearText.getSecret();
  }

  @Override
  public String getApplicationSecret(String id, String secretName) throws DescopeException {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }
    Map<String, String> params = new HashMap<>();
    params.put("id", id);
    if (StringUtils.isNotBlank(secretName)) {
      params.put("secretName", secretName);
    }
    ApiProxy apiProxy = getApiProxy();
    InboundAppSecret clearText = apiProxy.get(getQueryParamUri(MANAGEMENT_INBOUND_GET_SECRET, params),
        InboundAppSecret.class);
    return clearText.getSecret();
  }

  @Override
  public String rotateApplicationSecret(String id) throws DescopeException {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }
    ApiProxy apiProxy = getApiProxy();
    InboundAppSecret clearText = apiProxy.post(getUri(MANAGEMENT_INBOUND_ROTATE_SECRET), mapOf("id", id),
        InboundAppSecret.class);
    return clearText.getSecret();
  }

  @Override
  public InboundApp[] loadAllApplications() throws DescopeException {
    ApiProxy apiProxy = getApiProxy();
    LoadAllApplicationsResponse res = apiProxy.get(getUri(MANAGEMENT_INBOUND_LOAD_APPS),
        LoadAllApplicationsResponse.class);
    return res.getApps();
  }

  @Override
  public LoadAllApplicationsResponse loadAllApplications(InboundAppLoadAllOptions options)
      throws DescopeException {
    Map<String, String> params = new HashMap<>();
    if (options != null) {
      if (options.getPage() != null) {
        params.put("page", options.getPage().toString());
      }
      if (options.getLimit() != null) {
        params.put("limit", options.getLimit().toString());
      }
      if (StringUtils.isNotBlank(options.getCreatedBy())) {
        params.put("createdBy", options.getCreatedBy());
      }
      if (options.getAgentic() != null) {
        params.put("agentic", options.getAgentic().toString());
      }
    }
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.get(getQueryParamUri(MANAGEMENT_INBOUND_LOAD_APPS, params), LoadAllApplicationsResponse.class);
  }

  @Override
  public void deleteConsents(InboundAppConsentDeleteOptions options) throws DescopeException {
    if (options == null) {
      throw ServerCommonException.invalidArgument("options");
    }

    ApiProxy apiProxy = getApiProxy();
    apiProxy.post(getUri(MANAGEMENT_INBOUND_DELETE_CONSENT), options, Void.class);
  }

  @Override
  public void deleteTenantConsents(InboundAppTenantConsentDeleteOptions options) throws DescopeException {
    if (options == null) {
      throw ServerCommonException.invalidArgument("options");
    }

    ApiProxy apiProxy = getApiProxy();
    apiProxy.post(getUri(MANAGEMENT_INBOUND_DELETE_TENANT_CONSENT), options, Void.class);
  }

  @Override
  public InboundAppConsentSearchResponse searchConsents(InboundAppConsentSearchOptions options)
      throws DescopeException {
    if (options == null) {
      throw ServerCommonException.invalidArgument("options");
    }

    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(MANAGEMENT_INBOUND_SEARCH_CONSENT), options, InboundAppConsentSearchResponse.class);
  }

  @Override
  public void deleteApplications(List<String> ids) throws DescopeException {
    if (ids == null || ids.isEmpty()) {
      throw ServerCommonException.invalidArgument("ids");
    }
    ApiProxy apiProxy = getApiProxy();
    apiProxy.post(getUri(MANAGEMENT_INBOUND_DELETE_APPS), mapOf("ids", ids), Void.class);
  }

  @Override
  public InboundAppSecretAddResponse addApplicationSecret(String id, String name, Long expireTime)
      throws DescopeException {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }
    if (StringUtils.isBlank(name)) {
      throw ServerCommonException.invalidArgument("name");
    }
    Map<String, Object> body = new HashMap<>();
    body.put("id", id);
    body.put("name", name);
    if (expireTime != null) {
      body.put("expireTime", expireTime);
    }
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(MANAGEMENT_INBOUND_ADD_SECRET), body, InboundAppSecretAddResponse.class);
  }

  @Override
  public List<InboundAppSecretMeta> revokeApplicationSecret(String id, String name) throws DescopeException {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }
    if (StringUtils.isBlank(name)) {
      throw ServerCommonException.invalidArgument("name");
    }
    ApiProxy apiProxy = getApiProxy();
    InboundAppSecretRevokeResponse res = apiProxy.post(getUri(MANAGEMENT_INBOUND_REVOKE_SECRET),
        mapOf("id", id, "name", name), InboundAppSecretRevokeResponse.class);
    return res != null && res.getSecrets() != null ? res.getSecrets() : new ArrayList<>();
  }

  @Override
  public InboundAppConsent createConsent(InboundAppConsentCreateRequest request) throws DescopeException {
    if (request == null) {
      throw ServerCommonException.invalidArgument("request");
    }
    if (StringUtils.isBlank(request.getAppId())) {
      throw ServerCommonException.invalidArgument("request.appId");
    }
    if (StringUtils.isBlank(request.getUserId())) {
      throw ServerCommonException.invalidArgument("request.userId");
    }
    ApiProxy apiProxy = getApiProxy();
    InboundAppConsentCreateResponse res = apiProxy.post(getUri(MANAGEMENT_INBOUND_CREATE_CONSENT), request,
        InboundAppConsentCreateResponse.class);
    return res != null ? res.getConsent() : null;
  }

  @Override
  public InboundAppV2CreateResponse createApplicationV2(InboundAppV2CreateRequest request) throws DescopeException {
    if (request == null) {
      throw ServerCommonException.invalidArgument("request");
    }
    if (StringUtils.isBlank(request.getName())) {
      throw ServerCommonException.invalidArgument("request.name");
    }

    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(MANAGEMENT_INBOUND_V2_CREATE_APP), request, InboundAppV2CreateResponse.class);
  }

  @Override
  public void updateApplicationV2(InboundAppV2UpdateRequest request) throws DescopeException {
    if (request == null) {
      throw ServerCommonException.invalidArgument("request");
    }
    if (StringUtils.isBlank(request.getId())) {
      throw ServerCommonException.invalidArgument("request.id");
    }
    if (StringUtils.isBlank(request.getName())) {
      throw ServerCommonException.invalidArgument("request.name");
    }
    if (StringUtils.isBlank(request.getLoginPageUrl())) {
      throw ServerCommonException.invalidArgument("request.loginPageUrl");
    }

    ApiProxy apiProxy = getApiProxy();
    apiProxy.post(getUri(MANAGEMENT_INBOUND_V2_UPDATE_APP), request, Void.class);
  }

  @Override
  public void patchApplicationV2(InboundAppV2PatchRequest request) throws DescopeException {
    if (request == null) {
      throw ServerCommonException.invalidArgument("request");
    }
    if (StringUtils.isBlank(request.getId())) {
      throw ServerCommonException.invalidArgument("request.id");
    }

    ApiProxy apiProxy = getApiProxy();
    apiProxy.post(getUri(MANAGEMENT_INBOUND_V2_PATCH_APP), request, Void.class);
  }

  @Override
  public InboundAppV2 loadApplicationV2(String id) throws DescopeException {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }

    ApiProxy apiProxy = getApiProxy();
    return apiProxy.get(getQueryParamUri(MANAGEMENT_INBOUND_V2_LOAD_APP, mapOf("id", id)), InboundAppV2.class);
  }

  @Override
  public InboundAppV2 loadApplicationByClientIdV2(String clientId) throws DescopeException {
    if (StringUtils.isBlank(clientId)) {
      throw ServerCommonException.invalidArgument("clientId");
    }

    ApiProxy apiProxy = getApiProxy();
    return apiProxy.get(getQueryParamUri(MANAGEMENT_INBOUND_V2_LOAD_APP, mapOf("clientId", clientId)),
        InboundAppV2.class);
  }

  @Override
  public LoadAllApplicationsV2Response loadAllApplicationsV2(InboundAppV2LoadAllOptions options)
      throws DescopeException {
    if (options == null) {
      options = InboundAppV2LoadAllOptions.builder().build();
    }

    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(MANAGEMENT_INBOUND_V2_LOAD_APPS), options, LoadAllApplicationsV2Response.class);
  }
}