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
public class InboundApp {
  private String id;
  private String name;
  private String description; 
  private String logo;
  private String loginPageUrl;
  private String clientId;
  private String[] approvedCallbackUrls;
  private InboundAppScope[] permissionsScopes;
  private InboundAppScope[] attributesScopes;
  private Boolean dynamic;
  private String status;
  private String logoUrl;
  private InboundAppJwtBearerSettings jwtBearerSettings;
  private InboundAppSessionSettings sessionSettings;
  private Boolean nonConfidentialClient;
  private List<String> audienceWhitelist;
  private Boolean forceAddAllAuthorizationInfo;
  private List<InboundAppScope> connectionsScopes;
  private InboundAppDefaultAudience defaultAudience;
  private Boolean skipConsentScreen;
  private Boolean useResources;
  private Map<String, Object> customAttributes;
  private InboundAppCibaSettings cibaSettings;
  private InboundAppJarSettings jarSettings;
  private List<String> allowedTenants;
  private InboundAppClientType clientType;
  private Boolean forcePkce;
  private Boolean allowPartialScopes;
  private List<InboundAppScopeClaimMapping> scopeClaimMapping;
  private InboundAppMtlsClientAuthMethods mtlsClientAuthMethods;
  // Epoch seconds
  private Long createdTime;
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
  private List<String> tags;
  private InboundAppNoScopeBehavior noScopeBehavior;
  private List<String> defaultScopes;
  private Boolean agentic;
  // Owner's display name
  private String createdBy;

  public InboundApp(String id, String name, String description, String logo, String loginPageUrl, String clientId,
      String[] approvedCallbackUrls, InboundAppScope[] permissionsScopes, InboundAppScope[] attributesScopes) {
    this.id = id;
    this.name = name;
    this.description = description;
    this.logo = logo;
    this.loginPageUrl = loginPageUrl;
    this.clientId = clientId;
    this.approvedCallbackUrls = approvedCallbackUrls;
    this.permissionsScopes = permissionsScopes;
    this.attributesScopes = attributesScopes;
  }
}
