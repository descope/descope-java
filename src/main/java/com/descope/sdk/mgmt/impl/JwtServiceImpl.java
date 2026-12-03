package com.descope.sdk.mgmt.impl;

import static com.descope.literals.Routes.ManagementEndPoints.CLIENT_ASSERTION;
import static com.descope.literals.Routes.ManagementEndPoints.IMPERSONATE_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.IMPERSONATE_STEPUP_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.JWT_TEMPLATE_CREATE_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.JWT_TEMPLATE_DELETE_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.JWT_TEMPLATE_LIBRARY_APPLY_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.JWT_TEMPLATE_LIBRARY_LIST_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.JWT_TEMPLATE_LIBRARY_LOAD_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.JWT_TEMPLATE_LIST_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.JWT_TEMPLATE_LOAD_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.JWT_TEMPLATE_UPDATE_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.JWT_TEMPLATE_VALIDATE_LINK;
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
import com.descope.model.jwt.JwtTemplate;
import com.descope.model.jwt.JwtTemplateLibraryEntry;
import com.descope.model.jwt.MgmtSignUpUser;
import com.descope.model.jwt.Token;
import com.descope.model.jwt.request.AnonymousUserRequest;
import com.descope.model.jwt.request.ApplyJwtTemplateFromLibraryRequest;
import com.descope.model.jwt.request.ClientAssertionRequest;
import com.descope.model.jwt.request.ManagementSignInRequest;
import com.descope.model.jwt.request.ManagementSignUpRequest;
import com.descope.model.jwt.request.UpdateJwtRequest;
import com.descope.model.jwt.request.ValidateJwtTemplateRequest;
import com.descope.model.jwt.response.ClientAssertionResponse;
import com.descope.model.jwt.response.JWTResponse;
import com.descope.model.jwt.response.JwtTemplateResponse;
import com.descope.model.jwt.response.ListJwtTemplateLibraryResponse;
import com.descope.model.jwt.response.ListJwtTemplatesResponse;
import com.descope.model.jwt.response.LoadJwtTemplateLibraryEntryResponse;
import com.descope.model.jwt.response.UpdateJwtResponse;
import com.descope.model.jwt.response.ValidateJwtTemplateResponse;
import com.descope.model.magiclink.LoginOptions;
import com.descope.proxy.ApiProxy;
import com.descope.sdk.mgmt.JwtService;
import java.net.URI;
import java.util.Collections;
import java.util.List;
import java.util.Map;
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
    return updateJWTWithCustomClaims(jwt, customClaims, null);
  }

  @Override
  public Token updateJWTWithCustomClaims(String jwt, Map<String, Object> customClaims, Integer refreshDuration)
      throws DescopeException {
    if (StringUtils.isBlank(jwt)) {
      throw ServerCommonException.invalidArgument("JWT");
    }

    // customClaims can be nil, it will mean that this JWT will be validated, and updated authz data
    // will be set
    UpdateJwtRequest updateJwtRequest = new UpdateJwtRequest(jwt, customClaims, refreshDuration);
    URI updateJwtUri = composeUpdateJwtUri();
    ApiProxy apiProxy = getApiProxy();

    UpdateJwtResponse jwtResponse = apiProxy.post(updateJwtUri, updateJwtRequest, UpdateJwtResponse.class);
    return validateAndCreateToken(jwtResponse.getJwt());
  }

  @Override
  public AuthenticationInfo signIn(String loginId, LoginOptions loginOptions) throws DescopeException {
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
    ManagementSignInRequest request = new ManagementSignInRequest(
            loginId,
            loginOptions.isStepup(),
            loginOptions.isMfa(),
            loginOptions.isRevokeOtherSessions(),
            loginOptions.getRevokeOtherSessionsTypes(),
            loginOptions.getCustomClaims(),
            loginOptions.getJwt());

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
            signUpUserDetails.getCustomClaims()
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
    return new AuthenticationInfo(sessionToken, refreshToken, jwtResponse.getUser(), jwtResponse.getFirstSeen(),
        jwtResponse.getIdpResponse());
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

  @Override
  public JwtTemplate createJwtTemplate(JwtTemplate template) throws DescopeException {
    validateJwtTemplateFields(template);
    return postJwtTemplate(JWT_TEMPLATE_CREATE_LINK, template);
  }

  @Override
  public JwtTemplate updateJwtTemplate(JwtTemplate template) throws DescopeException {
    validateJwtTemplateFields(template);
    if (StringUtils.isBlank(template.getId())) {
      throw ServerCommonException.invalidArgument("template.id");
    }
    return postJwtTemplate(JWT_TEMPLATE_UPDATE_LINK, template);
  }

  @Override
  public void deleteJwtTemplate(String id) throws DescopeException {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }
    ApiProxy apiProxy = getApiProxy();
    apiProxy.post(getUri(JWT_TEMPLATE_DELETE_LINK), mapOf("id", id), Void.class);
  }

  @Override
  public JwtTemplate loadJwtTemplate(String id) throws DescopeException {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }
    ApiProxy apiProxy = getApiProxy();
    JwtTemplateResponse res = apiProxy.post(getUri(JWT_TEMPLATE_LOAD_LINK), mapOf("id", id),
        JwtTemplateResponse.class);
    return res == null ? null : res.getTemplate();
  }

  @Override
  public List<JwtTemplate> listJwtTemplates() throws DescopeException {
    ApiProxy apiProxy = getApiProxy();
    ListJwtTemplatesResponse res = apiProxy.post(getUri(JWT_TEMPLATE_LIST_LINK), Collections.emptyMap(),
        ListJwtTemplatesResponse.class);
    return res == null || res.getTemplates() == null ? Collections.emptyList() : res.getTemplates();
  }

  @Override
  public ValidateJwtTemplateResponse validateJwtTemplate(String id, JwtTemplate template)
      throws DescopeException {
    if (StringUtils.isBlank(id) && template == null) {
      throw ServerCommonException.invalidArgument("template");
    }
    ValidateJwtTemplateRequest request = new ValidateJwtTemplateRequest(StringUtils.trimToNull(id), template);
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(JWT_TEMPLATE_VALIDATE_LINK), request, ValidateJwtTemplateResponse.class);
  }

  @Override
  public List<JwtTemplateLibraryEntry> listJwtTemplateLibrary() throws DescopeException {
    ApiProxy apiProxy = getApiProxy();
    ListJwtTemplateLibraryResponse res = apiProxy.post(getUri(JWT_TEMPLATE_LIBRARY_LIST_LINK),
        Collections.emptyMap(), ListJwtTemplateLibraryResponse.class);
    return res == null || res.getEntries() == null ? Collections.emptyList() : res.getEntries();
  }

  @Override
  public JwtTemplateLibraryEntry loadJwtTemplateLibraryEntry(String id) throws DescopeException {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }
    ApiProxy apiProxy = getApiProxy();
    LoadJwtTemplateLibraryEntryResponse res = apiProxy.post(getUri(JWT_TEMPLATE_LIBRARY_LOAD_LINK),
        mapOf("id", id), LoadJwtTemplateLibraryEntryResponse.class);
    return res == null ? null : res.getEntry();
  }

  @Override
  public JwtTemplate applyJwtTemplateFromLibrary(ApplyJwtTemplateFromLibraryRequest request)
      throws DescopeException {
    if (request == null) {
      throw ServerCommonException.invalidArgument("request");
    }
    if (StringUtils.isBlank(request.getLibraryEntryId())) {
      throw ServerCommonException.invalidArgument("request.libraryEntryId");
    }
    ApiProxy apiProxy = getApiProxy();
    JwtTemplateResponse res = apiProxy.post(getUri(JWT_TEMPLATE_LIBRARY_APPLY_LINK), request,
        JwtTemplateResponse.class);
    return res == null ? null : res.getTemplate();
  }

  private static void validateJwtTemplateFields(JwtTemplate template) {
    if (template == null) {
      throw ServerCommonException.invalidArgument("template");
    }
    if (StringUtils.isBlank(template.getName())) {
      throw ServerCommonException.invalidArgument("template.name");
    }
    if (template.getType() == null) {
      throw ServerCommonException.invalidArgument("template.type");
    }
  }

  private JwtTemplate postJwtTemplate(String path, JwtTemplate template) {
    ApiProxy apiProxy = getApiProxy();
    JwtTemplateResponse res = apiProxy.post(getUri(path), mapOf("template", template), JwtTemplateResponse.class);
    return res == null ? null : res.getTemplate();
  }
}
