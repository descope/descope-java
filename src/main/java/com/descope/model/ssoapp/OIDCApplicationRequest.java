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
  /**
   * Optional claims the application's tokens include.
   */
  private List<String> claims;
  /**
   * Optional back-channel logout URL. Must use https and not resolve to an internal or private address.
   */
  private String backChannelLogoutUrl;
  /**
   * Optional trusted issuers for the JWT bearer grant. On update, {@code null} keeps the current settings and an
   * empty object clears them.
   */
  private JWTBearerSettings jwtBearerSettings;
  /**
   * Optional custom URL of the IdP-initiated login page.
   */
  private String customIdpInitiatedLoginPageUrl;
  /**
   * Optional token lifetimes and JWT templates of the application. On update, {@code null} keeps the current
   * settings, and settings with enabled false use the project's.
   */
  private SSOAppSessionSettings sessionSettings;
  /**
   * Optional OAuth client type: confidential (client ID and secret, for server-side apps) or public (client ID and
   * PKCE with no secret). Empty on create uses the legacy Access Key type.
   */
  private SSOAppClientType clientType;
  /**
   * Optional redirect URLs the application accepts.
   */
  private List<String> approvedRedirectUrls;
  private Boolean authorizationCodeDisabled;
  private Boolean clientCredentialsDisabled;
  private Boolean refreshTokenDisabled;
  private Boolean jwtBearerDisabled;
  private Boolean deviceCodeDisabled;
  /**
   * Optional require PKCE on the authorization code flow, in addition to client authentication.
   */
  private Boolean forcePkce;
  /**
   * Optional client ID of an existing OIDC client to import. Create only: it can't be changed afterward. Must be
   * unique within the project; empty means it is computed.
   */
  private String clientId;
  /**
   * Optional client secret of an existing OIDC client to import. Create only; empty means it is generated.
   */
  private String clientSecret;
  /**
   * Optional default audience of issued tokens, for apps with a clientType. Empty means both the project ID and the
   * client ID.
   */
  private SSOAppAudience defaultAudience;
  /**
   * Optional sibling SSO applications whose roles are included in this app's JWT under the trustedApps claim.
   */
  private List<String> trustedAppIds;
  /**
   * Optional per-app custom attribute values, keyed by attribute name. On update, {@code null} keeps the current
   * values and an empty map clears them.
   */
  private Map<String, Object> customAttributes;
  /**
   * Optional audience policy for the trusted apps' identifiers added to the token's aud. Empty means both.
   */
  private SSOAppAudience trustedAppsAudience;
  /**
   * Optional application roles this app holds in its trusted apps when client credentials are enabled.
   */
  private List<SSOAppServiceAccountRole> serviceAccountRoles;
  private MTLSClientAuthMethods mtlsClientAuthMethods;
  /**
   * Optional sso application logo for dark mode.
   */
  private String darkLogo;
  private WellKnownCustomization wellKnownCustomization;
  /**
   * Optional project-level roles whose holders can access this application. Tenant roles are rejected.
   */
  private List<String> assignedRoleIds;
  /**
   * Optional require a valid DPoP proof at the token endpoint, for apps with a clientType.
   */
  private Boolean forceDpop;
  /**
   * Optional how far a logout at the app's end-session endpoint reaches. An update without it sets it back to none.
   */
  private SSOAppLogoutPropagation logoutPropagation;
  /**
   * Optional send the app a back-channel logout token on a force logout of the user. Needs backChannelLogoutUrl.
   */
  private Boolean notifyOnForceLogout;
  /**
   * Optional what the app grants when a request names no scopes. {@code null} keeps the stored behavior.
   */
  private SSOAppNoScopeBehavior noScopeBehavior;
  /**
   * Optional scopes granted when noScopeBehavior is grantDefaultScopes and a request names no scopes. Up to 100.
   */
  private List<String> defaultScopes;

  public OIDCApplicationRequest(String id, String name, String description, Boolean enabled, String logo,
      String loginPageUrl, Boolean forceAuthentication) {
    this(id, name, description, enabled, logo, loginPageUrl, forceAuthentication, null, null, null, null, null, null,
        null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
        null, null, null, null, null);
  }
}
