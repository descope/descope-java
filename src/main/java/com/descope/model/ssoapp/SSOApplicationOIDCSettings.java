package com.descope.model.ssoapp;

import com.descope.enums.SSOAppAudience;
import com.descope.enums.SSOAppClientType;
import com.descope.enums.SSOAppLogoutPropagation;
import com.descope.enums.SSOAppNoScopeBehavior;
import com.descope.model.sso.JWTBearerSettings;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SSOApplicationOIDCSettings {
  private String loginPageUrl;
  private String issuer;
  private String discoveryUrl;
  private Boolean forceAuthentication;
  private List<String> claims;
  private JWTBearerSettings jwtBearerSettings;
  private String backChannelLogoutUrl;
  private String customIdpInitiatedLoginPageUrl;
  private SSOAppSessionSettings sessionSettings;
  private String clientId;
  /** Always empty on load: get it with {@code getApplicationSecret}. */
  private String clientSecret;
  private SSOAppClientType clientType;
  private List<String> approvedRedirectUrls;
  private Boolean authorizationCodeDisabled;
  private Boolean clientCredentialsDisabled;
  private Boolean refreshTokenDisabled;
  private Boolean jwtBearerDisabled;
  private Boolean deviceCodeDisabled;
  private Boolean forcePkce;
  private SSOAppAudience defaultAudience;
  /** Per-app scope to claims mapping. */
  private List<SSOAppScopeClaimMapping> scopeClaimMapping;
  private SSOAppAudience trustedAppsAudience;
  private MTLSClientAuthMethods mtlsClientAuthMethods;
  private WellKnownCustomization wellKnownCustomization;
  private Boolean forceDpop;
  private SSOAppLogoutPropagation logoutPropagation;
  private Boolean notifyOnForceLogout;
  private SSOAppNoScopeBehavior noScopeBehavior;
  private List<String> defaultScopes;

  public SSOApplicationOIDCSettings(String loginPageUrl, String issuer, String discoveryUrl,
      Boolean forceAuthentication) {
    this(loginPageUrl, issuer, discoveryUrl, forceAuthentication, null, null, null, null, null, null, null, null,
        null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null);
  }
}
