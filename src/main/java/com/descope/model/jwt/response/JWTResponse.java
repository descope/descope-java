package com.descope.model.jwt.response;

import com.descope.model.auth.IDPResponse;
import com.descope.model.user.response.UserResponse;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class JWTResponse {
  private String sessionJwt;
  private String refreshJwt;
  private String cookieDomain;
  private String cookiePath;
  private Integer cookieMaxAge;
  private Integer cookieExpiration;
  private UserResponse user;
  private Boolean firstSeen;
  private IDPResponse idpResponse;
  // Set when an authentication-only SSO login issued no session
  private Boolean ssoAuthenticationOnly;
  private String externalToken;
  private String tenantSSOID;
  private String trustedDeviceJwt;
  private Integer nextRefreshSeconds;
  private String cookieName;
  private String sessionCookieName;
  private String sessionCookieDomain;
  private String knownDeviceJwt;
  private Boolean externalPasskey;
  private Integer sessionExpiration;
  private Map<String, Object> claims;

  // Kept so that adding fields does not change the existing all-fields constructor
  public JWTResponse(String sessionJwt, String refreshJwt, String cookieDomain, String cookiePath,
      Integer cookieMaxAge, Integer cookieExpiration, UserResponse user, Boolean firstSeen,
      IDPResponse idpResponse, Boolean ssoAuthenticationOnly, String externalToken, String tenantSSOID,
      String trustedDeviceJwt, Integer nextRefreshSeconds, String cookieName, String sessionCookieName,
      String sessionCookieDomain, String knownDeviceJwt, Boolean externalPasskey) {
    this(sessionJwt, refreshJwt, cookieDomain, cookiePath, cookieMaxAge, cookieExpiration, user,
        firstSeen, idpResponse, ssoAuthenticationOnly, externalToken, tenantSSOID, trustedDeviceJwt,
        nextRefreshSeconds, cookieName, sessionCookieName, sessionCookieDomain, knownDeviceJwt,
        externalPasskey, null, null);
  }

  public JWTResponse(String sessionJwt, String refreshJwt, String cookieDomain, String cookiePath,
      Integer cookieMaxAge, Integer cookieExpiration, UserResponse user, Boolean firstSeen) {
    this(sessionJwt, refreshJwt, cookieDomain, cookiePath, cookieMaxAge, cookieExpiration, user,
        firstSeen, null);
  }

  public JWTResponse(String sessionJwt, String refreshJwt, String cookieDomain, String cookiePath,
      Integer cookieMaxAge, Integer cookieExpiration, UserResponse user, Boolean firstSeen,
      IDPResponse idpResponse) {
    this(sessionJwt, refreshJwt, cookieDomain, cookiePath, cookieMaxAge, cookieExpiration, user,
        firstSeen, idpResponse, null);
  }

  public JWTResponse(String sessionJwt, String refreshJwt, String cookieDomain, String cookiePath,
      Integer cookieMaxAge, Integer cookieExpiration, UserResponse user, Boolean firstSeen,
      IDPResponse idpResponse, Boolean ssoAuthenticationOnly) {
    this.sessionJwt = sessionJwt;
    this.refreshJwt = refreshJwt;
    this.cookieDomain = cookieDomain;
    this.cookiePath = cookiePath;
    this.cookieMaxAge = cookieMaxAge;
    this.cookieExpiration = cookieExpiration;
    this.user = user;
    this.firstSeen = firstSeen;
    this.idpResponse = idpResponse;
    this.ssoAuthenticationOnly = ssoAuthenticationOnly;
  }
}
