package com.descope.model.auth;

import com.descope.model.jwt.Token;
import com.descope.model.user.response.UserResponse;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AuthenticationInfo {
  private Token token; // session token
  private Token refreshToken;
  private UserResponse user;
  private Boolean firstSeen;
  private IDPResponse idpResponse;
  // True when an authentication-only SSO login issued no session, so token is null
  private Boolean ssoAuthenticationOnly;
  private String cookieDomain;
  private String cookiePath;
  private Integer cookieMaxAge;
  private Integer cookieExpiration;
  private String cookieName;
  private String sessionCookieName;
  private String sessionCookieDomain;
  private String externalToken;
  private String tenantSSOID;
  private String trustedDeviceJwt;
  private String knownDeviceJwt;
  private Integer nextRefreshSeconds;
  private Boolean externalPasskey;
  private Integer sessionExpiration;
  private Map<String, Object> claims;

  // Kept so that adding fields does not change the existing all-fields constructor
  public AuthenticationInfo(Token token, Token refreshToken, UserResponse user, Boolean firstSeen,
      IDPResponse idpResponse, Boolean ssoAuthenticationOnly, String cookieDomain, String cookiePath,
      Integer cookieMaxAge, Integer cookieExpiration, String cookieName, String sessionCookieName,
      String sessionCookieDomain, String externalToken, String tenantSSOID, String trustedDeviceJwt,
      String knownDeviceJwt, Integer nextRefreshSeconds, Boolean externalPasskey) {
    this(token, refreshToken, user, firstSeen, idpResponse, ssoAuthenticationOnly, cookieDomain,
        cookiePath, cookieMaxAge, cookieExpiration, cookieName, sessionCookieName, sessionCookieDomain,
        externalToken, tenantSSOID, trustedDeviceJwt, knownDeviceJwt, nextRefreshSeconds,
        externalPasskey, null, null);
  }

  public AuthenticationInfo(Token token, Token refreshToken, UserResponse user, Boolean firstSeen) {
    this(token, refreshToken, user, firstSeen, null);
  }

  public AuthenticationInfo(Token token, Token refreshToken, UserResponse user, Boolean firstSeen,
      IDPResponse idpResponse) {
    this(token, refreshToken, user, firstSeen, idpResponse, null);
  }

  public AuthenticationInfo(Token token, Token refreshToken, UserResponse user, Boolean firstSeen,
      IDPResponse idpResponse, Boolean ssoAuthenticationOnly) {
    this.token = token;
    this.refreshToken = refreshToken;
    this.user = user;
    this.firstSeen = firstSeen;
    this.idpResponse = idpResponse;
    this.ssoAuthenticationOnly = ssoAuthenticationOnly;
  }
}
