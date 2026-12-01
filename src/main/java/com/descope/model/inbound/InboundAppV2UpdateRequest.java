package com.descope.model.inbound;

import com.descope.enums.InboundAppClientAuthMethod;
import com.descope.enums.InboundAppClientType;
import com.descope.enums.InboundAppDefaultAudience;
import com.descope.enums.InboundAppNoScopeBehavior;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InboundAppV2UpdateRequest {
  private String id;
  private String name;
  private String description;
  private String logo;
  private String loginPageUrl;
  private List<String> approvedCallbackUrls;
  private List<InboundAppV2Scope> permissionsScopes;
  private String logoUrl;
  private InboundAppJwtBearerSettings jwtBearerSettings;
  private InboundAppSessionSettings sessionSettings;
  private List<String> audienceWhitelist;
  private Boolean forceAddAllAuthorizationInfo;
  private List<InboundAppV2Scope> connectionsScopes;
  private InboundAppDefaultAudience defaultAudience;
  private Map<String, Object> customAttributes;
  private InboundAppCibaSettings cibaSettings;
  private InboundAppJarSettings jarSettings;
  private List<String> allowedTenants;
  private InboundAppClientType clientType;
  private Boolean clientCredentialsDisabled;
  private Boolean jwtBearerDisabled;
  private Boolean cibaEnabled;
  private Boolean forcePkce;
  private Boolean allowPartialScopes;
  private List<InboundAppScopeClaimMapping> scopeClaimMapping;
  private Boolean forceDpop;
  private InboundAppRarSettings rarSettings;
  private Map<String, InboundAppIdJagTargetClient> idJagTargetClients;
  private InboundAppClientAuthMethod clientAuthMethod;
  private List<InboundAppClientAssertion> clientAssertions;
  private List<InboundAppWorkloadClientAssertion> workloadClientAssertions;
  private Boolean forcePar;
  private InboundAppMtlsClientAuthMethods mtlsClientAuthMethods;
  private Boolean forceMtls;
  private Boolean authorizationCodeDisabled;
  private Boolean refreshTokenDisabled;
  private Boolean deviceCodeDisabled;
  private Boolean tokenExchangeDisabled;
  private List<String> tags;
  private InboundAppNoScopeBehavior noScopeBehavior;
  private List<String> defaultScopes;
  private Boolean agentic;
  private String createdBy;
}
