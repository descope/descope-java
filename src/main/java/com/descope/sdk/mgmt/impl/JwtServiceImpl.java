package com.descope.sdk.mgmt.impl;

import static com.descope.literals.Routes.ManagementEndPoints.CLIENT_ASSERTION;
import static com.descope.literals.Routes.ManagementEndPoints.IMPERSONATE_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.IMPERSONATE_STEPUP_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_ANONYMOUS_USER;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_SIGN_IN;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_SIGN_UP;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_SIGN_UP_OR_IN;
import static com.descope.literals.Routes.ManagementEndPoints.STOP_IMPERSONATION_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.UPDATE_JWT_LINK;
import static com.descope.utils.CollectionUtils.addIfNotNull;
import static com.descope.utils.CollectionUtils.mapOf;
import static com.descope.utils.JwtUtils.ALLOWED_ALGORITHMS;

import com.descope.exception.ClientFunctionalException;
import com.descope.exception.DescopeException;
import com.descope.exception.ServerCommonException;
import com.descope.model.auth.AuthenticationInfo;
import com.descope.model.client.Client;
import com.descope.model.jwt.MgmtSignUpUser;
import com.descope.model.jwt.Token;
import com.descope.model.jwt.request.AnonymousUserRequest;
import com.descope.model.jwt.request.ClientAssertionRequest;
import com.descope.model.jwt.request.ManagementSignInRequest;
import com.descope.model.jwt.request.ManagementSignUpRequest;
import com.descope.model.jwt.request.UpdateJwtRequest;
import com.descope.model.jwt.response.ClientAssertionResponse;
import com.descope.model.jwt.response.JWTResponse;
import com.descope.model.jwt.response.UpdateJwtResponse;
import com.descope.model.magiclink.LoginOptions;
import com.descope.proxy.ApiProxy;
import com.descope.sdk.mgmt.JwtService;
import com.descope.utils.MgmtUtils;
import java.net.URI;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.StringUtils;

class JwtServiceImpl extends ManagementsBase implements JwtService {
  JwtServiceImpl(Client client) {
    super(client);
  }

  @Override
  public AuthenticationInfo anonymous(AnonymousUserRequest request)
          throws DescopeException {
    // Make the API call
    URI uri = getUri(MANAGEMENT_ANONYMOUS_USER);
    ApiProxy apiProxy = getApiProxy();
    JWTResponse jwtResponse = apiProxy.post(uri, request, JWTResponse.class);
    // Validate the JWT and return AuthenticationInfo
    return validateAndCreateAuthInfo(jwtResponse);
  }

  @Override
  public Token updateJWTWithCustomClaims(String jwt, Map<String, Object> customClaims)
      throws DescopeException {
    if (StringUtils.isBlank(jwt)) {
      throw ServerCommonException.invalidArgument("JWT");
    }

    // customClaims can be nil, it will mean that this JWT will be validated, and updated authz data
    // will be set
    UpdateJwtRequest updateJwtRequest = new UpdateJwtRequest(jwt, customClaims);
    URI updateJwtUri = composeUpdateJwtUri();
    ApiProxy apiProxy = getApiProxy();

    UpdateJwtResponse jwtResponse = apiProxy.post(updateJwtUri, updateJwtRequest, UpdateJwtResponse.class);
    return validateAndCreateToken(jwtResponse.getJwt());
  }

  @Override
  public AuthenticationInfo signIn(String loginId, LoginOptions loginOptions) throws DescopeException {
    return sendSignInRequest(createSignInRequest(loginId, loginOptions));
  }

  @Override
  public AuthenticationInfo signIn(String loginId, LoginOptions loginOptions, Integer refreshDuration,
      String selectedTenantId, Boolean ignoreEnforceSSO) throws DescopeException {
    ManagementSignInRequest request = createSignInRequest(loginId, loginOptions);
    // Without the types, the API would revoke all other sessions
    if (request.isRevokeOtherSessions() && ArrayUtils.isNotEmpty(request.getRevokeOtherSessionsTypes())) {
      throw ServerCommonException.invalidArgument(
          "revokeOtherSessionsTypes (this API can't limit the revocation by session type)");
    }
    // Not part of this API's request
    request.setRevokeOtherSessionsTypes(null);
    request.setSsoAppId(loginOptions == null ? null : loginOptions.getSsoAppId());
    request.setRefreshDuration(refreshDuration);
    request.setSelectedTenantId(selectedTenantId);
    request.setIgnoreEnforceSSO(ignoreEnforceSSO);
    return sendSignInRequest(request);
  }

  private ManagementSignInRequest createSignInRequest(String loginId, LoginOptions loginOptions) {
    // validate input
    if (StringUtils.isBlank(loginId)) {
      throw ServerCommonException.invalidArgument("loginId");
    }
    if (loginOptions == null) {
      loginOptions = new LoginOptions(); // Default values
    }
    if (loginOptions.isJWTRequired() && StringUtils.isBlank(loginOptions.getJwt())) {
      throw ServerCommonException.invalidArgument("JWT is required for step-up or MFA authentication");
    }
    // Construct request payload
    return new ManagementSignInRequest(
            loginId,
            loginOptions.isStepup(),
            loginOptions.isMfa(),
            loginOptions.isRevokeOtherSessions(),
            loginOptions.getRevokeOtherSessionsTypes(),
            loginOptions.getCustomClaims(),
            loginOptions.getJwt());
  }

  private AuthenticationInfo sendSignInRequest(ManagementSignInRequest request) {
    // Make the API call
    URI signInUri = getUri(MANAGEMENT_SIGN_IN);
    ApiProxy apiProxy = getApiProxy();
    JWTResponse jwtResponse = apiProxy.post(signInUri, request, JWTResponse.class);
    // Validate the JWT and return AuthenticationInfo
    return validateAndCreateAuthInfo(jwtResponse);
  }

  @Override
  public AuthenticationInfo signUpOrIn(String loginId, MgmtSignUpUser signUpUserDetails)
          throws DescopeException {
    return signUp(loginId, signUpUserDetails, MANAGEMENT_SIGN_UP_OR_IN);
  }

  @Override
  public AuthenticationInfo signUp(String loginId, MgmtSignUpUser signUpUserDetails)
          throws DescopeException {
    return signUp(loginId,  signUpUserDetails, MANAGEMENT_SIGN_UP);
  }

  private AuthenticationInfo signUp(String loginId, MgmtSignUpUser signUpUserDetails,
                                    String path) {
    // validate input
    if (StringUtils.isBlank(loginId)) {
      throw ServerCommonException.invalidArgument("loginId");
    }
    // Construct request payload
    if (signUpUserDetails == null) {
      signUpUserDetails = new MgmtSignUpUser();
    }
    ManagementSignUpRequest request = new ManagementSignUpRequest(
            loginId,
            signUpUserDetails.getUser(),
            signUpUserDetails.isVerifiedEmail(),
            signUpUserDetails.isVerifiedPhone(),
            signUpUserDetails.getSsoAppId(),
            signUpUserDetails.getCustomClaims(),
            signUpUserDetails.getRefreshDuration(),
            signUpUserDetails.getSelectedTenantId(),
            MgmtUtils.createAssociatedTenantList(signUpUserDetails.getUserTenants()),
            signUpUserDetails.getIgnoreEnforceSSO()
    );
    // Make the API call
    URI uri = getUri(path);
    ApiProxy apiProxy = getApiProxy();
    JWTResponse jwtResponse = apiProxy.post(uri, request, JWTResponse.class);
    // Validate the JWT and return AuthenticationInfo
    return validateAndCreateAuthInfo(jwtResponse);
  }

  private AuthenticationInfo validateAndCreateAuthInfo(JWTResponse jwtResponse) throws DescopeException {
    if (jwtResponse == null) {
      throw ClientFunctionalException.invalidToken(); //TODO: consider changing error type here
    }
    Token sessionToken = validateAndCreateToken(jwtResponse.getSessionJwt());
    Token refreshToken = validateAndCreateToken(jwtResponse.getRefreshJwt());
    AuthenticationInfo info = new AuthenticationInfo(sessionToken, refreshToken, jwtResponse.getUser(),
        jwtResponse.getFirstSeen(), jwtResponse.getIdpResponse(), jwtResponse.getSsoAuthenticationOnly());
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
    info.setSessionExpiration(jwtResponse.getSessionExpiration());
    info.setClaims(jwtResponse.getClaims());
    return info;
  }

  private URI composeUpdateJwtUri() {
    return getUri(UPDATE_JWT_LINK);
  }

  @Override
  public ClientAssertionResponse generateClientAssertionJwt(String issuer, String subject,
      List<String> audience, Integer expiresIn, Boolean flattenAudience, String algorithm)
      throws DescopeException {
    if (StringUtils.isBlank(issuer)) {
      throw ServerCommonException.invalidArgument("issuer");
    }
    if (StringUtils.isBlank(subject)) {
      throw ServerCommonException.invalidArgument("subject");
    }
    if (audience == null || audience.isEmpty()) {
      throw ServerCommonException.invalidArgument("audience");
    }
    if (expiresIn == null || expiresIn <= 0) {
      throw ServerCommonException.invalidArgument("expiresIn");
    }
    // Validate algorithm against whitelist to prevent algorithm confusion attacks
    if (algorithm != null && !ALLOWED_ALGORITHMS.contains(algorithm)) {
      throw ServerCommonException.invalidArgument("algorithm");
    }

    ClientAssertionRequest request = ClientAssertionRequest.builder()
        .issuer(issuer)
        .subject(subject)
        .audience(audience)
        .expiresIn(expiresIn)
        .flattenAudience(flattenAudience)
        .algorithm(algorithm)
        .build();

    URI uri = getUri(CLIENT_ASSERTION);
    ApiProxy apiProxy = getApiProxy();
    ClientAssertionResponse response = apiProxy.post(uri, request, ClientAssertionResponse.class);
    return response;
  }

  @Override
  public String impersonate(String impersonatorId, String loginId, boolean validateConsent,
      Map<String, Object> customClaims, String tenantId) throws DescopeException {
    return impersonate(impersonatorId, loginId, validateConsent, customClaims, tenantId, null, null);
  }

  @Override
  public String impersonate(String impersonatorId, String loginId, boolean validateConsent,
      Map<String, Object> customClaims, String tenantId, Integer refreshDuration, String sessionCookieName)
      throws DescopeException {
    Map<String, Object> request = impersonateRequest(impersonatorId, loginId, validateConsent, customClaims,
        tenantId, refreshDuration, sessionCookieName);
    ApiProxy apiProxy = getApiProxy();
    UpdateJwtResponse jwtResponse = apiProxy.post(getUri(IMPERSONATE_LINK), request, UpdateJwtResponse.class);
    return jwtResponse.getJwt();
  }

  @Override
  public String impersonateStepup(String impersonatorId, String loginId, boolean validateConsent,
      Map<String, Object> customClaims, String tenantId) throws DescopeException {
    return impersonateStepup(impersonatorId, loginId, validateConsent, customClaims, tenantId, null, null);
  }

  @Override
  public String impersonateStepup(String impersonatorId, String loginId, boolean validateConsent,
      Map<String, Object> customClaims, String tenantId, Integer refreshDuration, String sessionCookieName)
      throws DescopeException {
    Map<String, Object> request = impersonateRequest(impersonatorId, loginId, validateConsent, customClaims,
        tenantId, refreshDuration, sessionCookieName);
    ApiProxy apiProxy = getApiProxy();
    UpdateJwtResponse jwtResponse = apiProxy.post(getUri(IMPERSONATE_STEPUP_LINK), request, UpdateJwtResponse.class);
    return jwtResponse.getJwt();
  }

  @Override
  public String stopImpersonation(String jwt, Map<String, Object> customClaims, String tenantId)
      throws DescopeException {
    return stopImpersonation(jwt, customClaims, tenantId, null);
  }

  @Override
  public String stopImpersonation(String jwt, Map<String, Object> customClaims, String tenantId,
      Integer refreshDuration) throws DescopeException {
    if (StringUtils.isBlank(jwt)) {
      throw ServerCommonException.invalidArgument("jwt");
    }
    Map<String, Object> request = mapOf(
        "jwt", jwt,
        "customClaims", customClaims,
        "selectedTenant", tenantId);
    addIfNotNull(request, "refreshDuration", refreshDuration);
    ApiProxy apiProxy = getApiProxy();
    UpdateJwtResponse jwtResponse = apiProxy.post(getUri(STOP_IMPERSONATION_LINK), request, UpdateJwtResponse.class);
    return jwtResponse.getJwt();
  }

  private static Map<String, Object> impersonateRequest(String impersonatorId, String loginId,
      boolean validateConsent, Map<String, Object> customClaims, String tenantId, Integer refreshDuration,
      String sessionCookieName) {
    if (StringUtils.isBlank(loginId)) {
      throw ServerCommonException.invalidArgument("loginId");
    }
    if (StringUtils.isBlank(impersonatorId)) {
      throw ServerCommonException.invalidArgument("impersonatorId");
    }
    Map<String, Object> request = mapOf(
        "loginId", loginId,
        "impersonatorId", impersonatorId,
        "validateConsent", validateConsent,
        "customClaims", customClaims,
        "selectedTenant", tenantId);
    if (refreshDuration != null) {
      request.put("refreshDuration", refreshDuration);
    }
    if (StringUtils.isNotBlank(sessionCookieName)) {
      request.put("sessionCookieName", sessionCookieName);
    }
    return request;
  }
}
