package com.descope.model.auth;

import com.descope.model.jwt.Token;
import com.descope.model.jwt.response.JWTResponse;
import com.descope.model.user.response.UserResponse;
import lombok.Data;

@Data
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

  /** Leaves ssoAuthenticationOnly unset: only auth code exchanges read it. */
  public static AuthenticationInfo from(JWTResponse jwtResponse, Token token, Token refreshToken) {
    AuthenticationInfo info = new AuthenticationInfo(token, refreshToken, jwtResponse.getUser(),
        jwtResponse.getFirstSeen(), jwtResponse.getIdpResponse());
    info.setCookieDomain(jwtResponse.getCookieDomain());
    info.setCookiePath(jwtResponse.getCookiePath());
    info.setCookieMaxAge(jwtResponse.getCookieMaxAge());
    info.setCookieExpiration(jwtResponse.getCookieExpiration());
    info.setCookieName(jwtResponse.getCookieName());
    info.setSessionCookieName(jwtResponse.getSessionCookieName());
    info.setSessionCookieDomain(jwtResponse.getSessionCookieDomain());
    info.setExternalToken(jwtResponse.getExternalToken());
    info.setTenantSSOID(jwtResponse.getTenantSSOID());
    info.setTrustedDeviceJwt(jwtResponse.getTrustedDeviceJwt());
    info.setKnownDeviceJwt(jwtResponse.getKnownDeviceJwt());
    info.setNextRefreshSeconds(jwtResponse.getNextRefreshSeconds());
    info.setExternalPasskey(jwtResponse.getExternalPasskey());
    return info;
  }
}
