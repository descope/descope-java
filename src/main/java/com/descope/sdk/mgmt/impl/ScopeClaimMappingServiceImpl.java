package com.descope.sdk.mgmt.impl;

import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_SCOPE_CLAIM_MAPPING_DELETE_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_SCOPE_CLAIM_MAPPING_GET_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_SCOPE_CLAIM_MAPPING_SET_LINK;
import static com.descope.utils.CollectionUtils.mapOf;

import com.descope.exception.DescopeException;
import com.descope.model.client.Client;
import com.descope.model.scopeclaimmapping.ScopeClaimMappingEntry;
import com.descope.model.scopeclaimmapping.ScopeClaimMappingResponse;
import com.descope.proxy.ApiProxy;
import com.descope.sdk.mgmt.ScopeClaimMappingService;
import java.util.Collections;
import java.util.List;

public class ScopeClaimMappingServiceImpl extends ManagementsBase implements ScopeClaimMappingService {

  ScopeClaimMappingServiceImpl(Client client) {
    super(client);
  }

  @Override
  public List<ScopeClaimMappingEntry> getScopeClaimMapping() throws DescopeException {
    ApiProxy apiProxy = getApiProxy();
    ScopeClaimMappingResponse res = apiProxy.post(getUri(MANAGEMENT_SCOPE_CLAIM_MAPPING_GET_LINK),
        Collections.emptyMap(), ScopeClaimMappingResponse.class);
    return res == null || res.getMappings() == null ? Collections.emptyList() : res.getMappings();
  }

  @Override
  public void setScopeClaimMapping(List<ScopeClaimMappingEntry> mappings) throws DescopeException {
    ApiProxy apiProxy = getApiProxy();
    apiProxy.post(getUri(MANAGEMENT_SCOPE_CLAIM_MAPPING_SET_LINK),
        mapOf("mappings", mappings == null ? Collections.emptyList() : mappings), Void.class);
  }

  @Override
  public void deleteScopeClaimMapping() throws DescopeException {
    ApiProxy apiProxy = getApiProxy();
    apiProxy.post(getUri(MANAGEMENT_SCOPE_CLAIM_MAPPING_DELETE_LINK), Collections.emptyMap(), Void.class);
  }
}
