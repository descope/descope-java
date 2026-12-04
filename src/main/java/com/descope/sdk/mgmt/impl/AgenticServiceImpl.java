package com.descope.sdk.mgmt.impl;

import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_AGENTIC_GOVERNANCE_REQUEST_CREATE;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_AGENTIC_GOVERNANCE_REQUEST_GET;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_AGENTIC_GOVERNANCE_REQUEST_RESOLVE;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_AGENTIC_GOVERNANCE_REQUEST_SEARCH;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_AGENTIC_GOVERNANCE_SETTINGS;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_AGENTIC_IDENTITIES_REVOKE;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_AGENTIC_IDENTITIES_SEARCH;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_AGENTIC_IDENTITIES_XAA_BLOCK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_AGENTIC_IDENTITIES_XAA_UNBLOCK;
import static com.descope.utils.CollectionUtils.mapOf;

import com.descope.exception.DescopeException;
import com.descope.exception.ServerCommonException;
import com.descope.model.agentic.AgenticGovernanceSettings;
import com.descope.model.agentic.CreateGovernanceAccessRequestRequest;
import com.descope.model.agentic.GovernanceAccessRequest;
import com.descope.model.agentic.RevokeAgenticIdentitiesRequest;
import com.descope.model.agentic.RevokeAgenticIdentitiesResponse;
import com.descope.model.agentic.SearchAgenticIdentitiesRequest;
import com.descope.model.agentic.SearchAgenticIdentitiesResponse;
import com.descope.model.agentic.SearchGovernanceAccessRequestsRequest;
import com.descope.model.agentic.SearchGovernanceAccessRequestsResponse;
import com.descope.model.agentic.XaaAgenticIdentitiesResponse;
import com.descope.model.client.Client;
import com.descope.proxy.ApiProxy;
import com.descope.sdk.mgmt.AgenticService;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;

public class AgenticServiceImpl extends ManagementsBase implements AgenticService {

  AgenticServiceImpl(Client client) {
    super(client);
  }

  @Override
  public GovernanceAccessRequest createGovernanceAccessRequest(CreateGovernanceAccessRequestRequest request)
      throws DescopeException {
    if (request == null) {
      throw ServerCommonException.invalidArgument("request");
    }
    if (StringUtils.isBlank(request.getRequestorUserId())) {
      throw ServerCommonException.invalidArgument("requestorUserId");
    }
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(MANAGEMENT_AGENTIC_GOVERNANCE_REQUEST_CREATE), request,
        GovernanceAccessRequest.class);
  }

  @Override
  public GovernanceAccessRequest getGovernanceAccessRequest(String id) throws DescopeException {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(MANAGEMENT_AGENTIC_GOVERNANCE_REQUEST_GET), mapOf("id", id),
        GovernanceAccessRequest.class);
  }

  @Override
  public GovernanceAccessRequest resolveGovernanceAccessRequest(String id, String action, String resolutionNote)
      throws DescopeException {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }
    if (StringUtils.isBlank(action)) {
      throw ServerCommonException.invalidArgument("action");
    }
    Map<String, Object> request = new HashMap<>();
    request.put("id", id);
    request.put("action", action);
    if (resolutionNote != null) {
      request.put("resolutionNote", resolutionNote);
    }
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(MANAGEMENT_AGENTIC_GOVERNANCE_REQUEST_RESOLVE), request,
        GovernanceAccessRequest.class);
  }

  @Override
  public SearchGovernanceAccessRequestsResponse searchGovernanceAccessRequests(
      SearchGovernanceAccessRequestsRequest request) throws DescopeException {
    if (request == null) {
      request = SearchGovernanceAccessRequestsRequest.builder().build();
    }
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(MANAGEMENT_AGENTIC_GOVERNANCE_REQUEST_SEARCH), request,
        SearchGovernanceAccessRequestsResponse.class);
  }

  @Override
  public AgenticGovernanceSettings loadGovernanceSettings() throws DescopeException {
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.get(getUri(MANAGEMENT_AGENTIC_GOVERNANCE_SETTINGS), AgenticGovernanceSettings.class);
  }

  @Override
  public AgenticGovernanceSettings updateGovernanceSettings(AgenticGovernanceSettings settings)
      throws DescopeException {
    if (settings == null) {
      throw ServerCommonException.invalidArgument("settings");
    }
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(MANAGEMENT_AGENTIC_GOVERNANCE_SETTINGS), settings, AgenticGovernanceSettings.class);
  }

  @Override
  public RevokeAgenticIdentitiesResponse revokeAgenticIdentities(RevokeAgenticIdentitiesRequest request)
      throws DescopeException {
    if (request == null
        || StringUtils.isAllBlank(request.getUserId(), request.getClientId(), request.getResourceId(),
            request.getConsentId())) {
      throw ServerCommonException.invalidArgument("request");
    }
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(MANAGEMENT_AGENTIC_IDENTITIES_REVOKE), request, RevokeAgenticIdentitiesResponse.class);
  }

  @Override
  public SearchAgenticIdentitiesResponse searchAgenticIdentities(SearchAgenticIdentitiesRequest request)
      throws DescopeException {
    if (request == null) {
      request = SearchAgenticIdentitiesRequest.builder().build();
    }
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(MANAGEMENT_AGENTIC_IDENTITIES_SEARCH), request, SearchAgenticIdentitiesResponse.class);
  }

  @Override
  public XaaAgenticIdentitiesResponse blockXaaAgenticIdentities(List<String> consentIds) throws DescopeException {
    validateConsentIds(consentIds);
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(MANAGEMENT_AGENTIC_IDENTITIES_XAA_BLOCK), mapOf("consentIds", consentIds),
        XaaAgenticIdentitiesResponse.class);
  }

  @Override
  public XaaAgenticIdentitiesResponse unblockXaaAgenticIdentities(List<String> consentIds) throws DescopeException {
    validateConsentIds(consentIds);
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(MANAGEMENT_AGENTIC_IDENTITIES_XAA_UNBLOCK), mapOf("consentIds", consentIds),
        XaaAgenticIdentitiesResponse.class);
  }

  private static void validateConsentIds(List<String> consentIds) {
    if (consentIds == null || consentIds.isEmpty()) {
      throw ServerCommonException.invalidArgument("consentIds");
    }
    for (String consentId : consentIds) {
      if (StringUtils.isBlank(consentId)) {
        throw ServerCommonException.invalidArgument("consentIds");
      }
    }
  }
}
