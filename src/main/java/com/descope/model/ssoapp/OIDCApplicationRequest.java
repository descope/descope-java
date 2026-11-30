package com.descope.model.ssoapp;

import com.descope.enums.SSOAppAudience;
import com.descope.enums.SSOAppClientType;
import com.descope.enums.SSOAppLogoutPropagation;
import com.descope.enums.SSOAppNoScopeBehavior;
import com.descope.model.sso.JWTBearerSettings;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OIDCApplicationRequest {
  /**
   * Optional ID that if given must be unique per project. Will be generated if not given.
   */
  private String id;
  /**
   * The sso application's name. Must be unique per project.
   */
  private String name;
  /**
   * Optional sso application description.
   */
  private String description;
  /**
   * Optional set the sso application as enabled or disabled.
   */
  private Boolean enabled;
  /**
   * Optional sso application logo.
   */
  private String logo;
  /**
   * The URL where login page is hosted.
   */
  private String loginPageUrl;
  /**
   * Optional determine if the IdP should force the user to re-authenticate.
   */
  private Boolean forceAuthentication;
  private String darkLogo;
  /**
   * Optional claims the application's tokens include.
   */
  private List<String> claims;
  /**
   * Optional back-channel logout URL. Must use https.
   */
  private String backChannelLogoutUrl;
  /**
   * Optional JWT bearer grant settings. On update, {@code null} keeps the current settings and an empty object
   * clears them.
   */
  private JWTBearerSettings jwtBearerSettings;
  private String customIdpInitiatedLoginPageUrl;
  /**
   * Optional token lifetimes and JWT templates of the application. On update, {@code null} keeps the current
   * settings, and {@code enabled} false uses the project's.
   */
  private SSOApplicationSessionSettings sessionSettings;
  /**
   * How the application authenticates as an OAuth client: confidential (client ID and secret) or public (client
   * ID and PKCE). Empty on create means the legacy type, where the project ID is the client ID.
   */
  private SSOAppClientType clientType;
  private List<String> approvedRedirectUrls;
  private Boolean authorizationCodeDisabled;
  private Boolean clientCredentialsDisabled;
  private Boolean refreshTokenDisabled;
  private Boolean jwtBearerDisabled;
  private Boolean deviceCodeDisabled;
  private Boolean forcePkce;
  /**
   * Optional, on create only: imports an existing OIDC client ID, which must be unique in the project. Empty
   * means it is computed.
   */
  private String clientId;
  /**
   * Optional, on create only: imports an existing OIDC client secret. Empty means it is generated.
   */
  @ToString.Exclude
  private String clientSecret;
  /**
   * Default audience of issued tokens, for applications with a clientType. Empty means both the project ID and
   * the client ID.
   */
  private SSOAppAudience defaultAudience;
  /**
   * Sibling SSO applications whose roles are included in this application's JWT under the
   * {@code trustedApps} claim.
   */
  private List<String> trustedAppIds;
  /**
   * The audience added for trusted applications, independent of defaultAudience.
   */
  private SSOAppAudience trustedAppsAudience;
  /**
   * Application roles this application holds in its trusted applications, when client credentials is enabled.
   */
  private List<SSOAppServiceAccountRole> serviceAccountRoles;
  /**
   * This app's custom attribute values, keyed by attribute name. On update, {@code null} keeps the current values
   * and an empty map clears them.
   */
  private Map<String, Object> customAttributes;
  /**
   * Project-level roles that grant access to this application, in addition to its directly assigned users and
   * tenants. Tenant scoped roles are rejected.
   */
  private List<String> assignedRoleIds;
  private MTLSClientAuthMethods mtlsClientAuthMethods;
  private WellKnownCustomization wellKnownCustomization;
  /**
   * Require a DPoP proof at the token endpoint, for applications with a clientType.
   */
  private Boolean forceDpop;
  /**
   * How far a logout at the application's end-session endpoint reaches. An update without it sets it back to
   * none.
   */
  private SSOAppLogoutPropagation logoutPropagation;
  /**
   * Whether a force logout of the user sends the application a back-channel logout token. Needs
   * backChannelLogoutUrl.
   */
  private Boolean notifyOnForceLogout;
  /**
   * What the application grants when a request names no scopes.
   */
  private SSOAppNoScopeBehavior noScopeBehavior;
  /**
   * Scopes granted when noScopeBehavior is grantDefaultScopes and a request names no scopes. Up to 100.
   */
  private List<String> defaultScopes;

  public OIDCApplicationRequest(String id, String name, String description, Boolean enabled, String logo,
      String loginPageUrl, Boolean forceAuthentication) {
    this(id, name, description, enabled, logo, loginPageUrl, forceAuthentication, null, null, null, null, null,
        null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
        null, null, null, null, null, null);
  }
}
