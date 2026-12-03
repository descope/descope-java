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
  private List<GroupsMapping> groupsMapping;
  /**
   * Roles given to every user who logs in through this SSO configuration. {@code null} keeps the stored roles; an
   * empty list clears them.
   */
  private List<String> defaultSSORoles;
  /** FGA relations granted per IdP group, keyed by group name. */
  private Map<String, FGAGroupsMapping> fgaMappings;
  private List<RoleMapping> roleMappings;
  @JsonProperty("providerID")
  private String providerID;
  @JsonProperty("scimProviderID")
  private String scimProviderID;
  /** Group names in priority order, the first being the highest. */
  private List<String> groupsPriority;
  /** Epoch seconds of the last successful SSO test login. Read-only: ignored on configure. */
  private Integer lastSuccessTestTime;
  /**
   * Verify identity only: a login through this SSO configuration creates no user and issues no session. Applies to
   * the whole configuration. {@code null} keeps the stored value.
   */
  private Boolean authenticationOnly;
  /**
   * Send a PKCE (S256) code challenge to the IdP. Applies to the authorization_code grant type only.
   * {@code null} keeps the stored value.
   */
  private Boolean usePkce;
  /**
   * JIT provisioning off: a login through this SSO configuration signs in only users who already exist.
   * {@code null} keeps the stored value.
   */
  private Boolean jitDisabled;
  /**
   * FGA relations granted to every user who logs in through this SSO configuration, used when fgaMappings is empty.
   * {@code null} keeps the stored relations; an empty list clears them.
   */
  private List<FGAGroupsMappingRelation> defaultFgaRelations;

  public SSOOIDCSettings(String name, String clientId, String clientSecret, String redirectUrl, String authUrl,
      String tokenUrl, String userDataUrl, List<String> scope, String jwksUrl, OIDCAttributeMapping userAttrMapping,
      Boolean manageProviderTokens, String callbackDomain, List<String> prompt, String grantType, String issuer) {
    this(name, clientId, clientSecret, redirectUrl, authUrl, tokenUrl, userDataUrl, scope, jwksUrl, userAttrMapping,
        manageProviderTokens, callbackDomain, prompt, grantType, issuer, null, null, null, null, null, null, null, null,
        null, null, null, null);
  }

  // Tells the server that an empty defaultSSORoles clears the stored roles.
  @JsonProperty(value = "replaceDefaultSSORoles", access = JsonProperty.Access.READ_ONLY)
  private Boolean replaceDefaultSSORoles() {
    return defaultSSORoles != null && defaultSSORoles.isEmpty() ? Boolean.TRUE : null;
  }

  // Tells the server that an empty defaultFgaRelations clears the stored relations.
  @JsonProperty(value = "replaceDefaultFgaRelations", access = JsonProperty.Access.READ_ONLY)
  private Boolean replaceDefaultFgaRelations() {
    return defaultFgaRelations != null && defaultFgaRelations.isEmpty() ? Boolean.TRUE : null;
  }
}
