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
public class InboundAppRequest {
  private String id;
  private String name;
  private String description;
  private String logo;
  private String loginPageUrl;
  private String[] approvedCallbackUrls;
  private InboundAppScope[] permissionsScopes;
  private InboundAppScope[] attributesScopes;
  // Create only
  private String consentFlowId;
  private String logoUrl;
  private InboundAppJwtBearerSettings jwtBearerSettings;
  private InboundAppSessionSettings sessionSettings;
  // Create only
  private Boolean nonConfidentialClient;
  // Up to 100 entries
  private List<String> audienceWhitelist;
  // Create only
  private String clientId;
  // Create only
  private String clientSecret;
  private Boolean forceAddAllAuthorizationInfo;
  private List<InboundAppScope> connectionsScopes;
  private InboundAppDefaultAudience defaultAudience;
  private Map<String, Object> customAttributes;
  private InboundAppCibaSettings cibaSettings;
  private InboundAppJarSettings jarSettings;
  private List<String> allowedTenants;
  private InboundAppClientType clientType;
  private Boolean forcePkce;
  private Boolean allowPartialScopes;
  // Ignored by createApplication
  private List<InboundAppScopeClaimMapping> scopeClaimMapping;
  private InboundAppMtlsClientAuthMethods mtlsClientAuthMethods;
  private Boolean forceDpop;
  private InboundAppRarSettings rarSettings;
  private Map<String, InboundAppIdJagTargetClient> idJagTargetClients;
  private InboundAppClientAuthMethod clientAuthMethod;
  private List<InboundAppClientAssertion> clientAssertions;
  private List<InboundAppWorkloadClientAssertion> workloadClientAssertions;
  private Boolean forcePar;
  private Boolean forceMtls;
  private Boolean authorizationCodeDisabled;
  private Boolean clientCredentialsDisabled;
  private Boolean refreshTokenDisabled;
  private Boolean jwtBearerDisabled;
  private Boolean deviceCodeDisabled;
  private Boolean tokenExchangeDisabled;
  private Boolean cibaEnabled;
  // Up to 100 tags
  private List<String> tags;
  private InboundAppNoScopeBehavior noScopeBehavior;
  // Up to 100 scopes
  private List<String> defaultScopes;
  private Boolean agentic;
  // User ID or login ID of the owner
  private String createdBy;

  public InboundAppRequest(String id, String name, String description, String logo, String loginPageUrl,
      String[] approvedCallbackUrls, InboundAppScope[] permissionsScopes, InboundAppScope[] attributesScopes) {
    this.id = id;
    this.name = name;
    this.description = description;
    this.logo = logo;
    this.loginPageUrl = loginPageUrl;
    this.approvedCallbackUrls = approvedCallbackUrls;
    this.permissionsScopes = permissionsScopes;
    this.attributesScopes = attributesScopes;
  }
}
