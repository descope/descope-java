package com.descope.model.sso;

import com.fasterxml.jackson.annotation.JsonProperty;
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
public class SSOOIDCSettings {
  private String name;
  private String clientId;
  private String clientSecret;
  private String redirectUrl;
  private String authUrl;
  private String tokenUrl;
  private String userDataUrl;
  private List<String> scope;
  @JsonProperty("JWKsUrl")
  private String jwksUrl;
  private OIDCAttributeMapping userAttrMapping;
  private Boolean manageProviderTokens;
  private String callbackDomain;
  private List<String> prompt;
  private String grantType;
  private String issuer;
  private List<String> defaultSSORoles;
  private Map<String, FGAGroupsMapping> fgaMappings;
  private List<RoleMapping> roleMappings;
  private String providerID;
  private String scimProviderID;
  private List<String> groupsPriority;
  private Integer lastSuccessTestTime;
  // Write-only: never set on load, read SSOTenantSettingsResponse.authenticationOnly
  private Boolean authenticationOnly;
  // Write-only: lets an empty defaultSSORoles clear the stored roles
  private Boolean replaceDefaultSSORoles;
  private Boolean usePkce;
  // Write-only: never set on load, read SSOTenantSettingsResponse.jitDisabled
  private Boolean jitDisabled;
  private List<FGAGroupsMappingRelation> defaultFgaRelations;
  // Lets an empty defaultFgaRelations clear the stored relations
  private Boolean replaceDefaultFgaRelations;

  public SSOOIDCSettings(String name, String clientId, String clientSecret, String redirectUrl, String authUrl,
      String tokenUrl, String userDataUrl, List<String> scope, String jwksUrl, OIDCAttributeMapping userAttrMapping,
      Boolean manageProviderTokens, String callbackDomain, List<String> prompt, String grantType, String issuer) {
    this(name, clientId, clientSecret, redirectUrl, authUrl, tokenUrl, userDataUrl, scope, jwksUrl, userAttrMapping,
        manageProviderTokens, callbackDomain, prompt, grantType, issuer, null, null, null, null, null, null, null, null,
        null, null, null, null, null);
  }
}
