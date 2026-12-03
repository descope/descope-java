package com.descope.sdk.mgmt;

import com.descope.exception.DescopeException;
import com.descope.model.auth.AuthenticationInfo;
import com.descope.model.jwt.JwtTemplate;
import com.descope.model.jwt.JwtTemplateLibraryEntry;
import com.descope.model.jwt.MgmtSignUpUser;
import com.descope.model.jwt.Token;
import com.descope.model.jwt.request.AnonymousUserRequest;
import com.descope.model.jwt.request.ApplyJwtTemplateFromLibraryRequest;
import com.descope.model.jwt.response.ClientAssertionResponse;
import com.descope.model.jwt.response.ValidateJwtTemplateResponse;
import com.descope.model.magiclink.LoginOptions;
import java.util.List;
import java.util.Map;

/** Provide functions for manipulating valid JWT. */
public interface JwtService {

  /**
   * Update a valid JWT with the custom claims provided. The new JWT will be
   * returned.
   *
   * @param jwt          - Old JWT
   * @param customClaims - Custom Claims
   * @return - New JWT
   */
  Token updateJWTWithCustomClaims(String jwt, Map<String, Object> customClaims)
      throws DescopeException;

  /**
   * Update a valid JWT with the custom claims provided, optionally changing its expiration. The
   * new JWT will be returned.
   *
   * @param jwt             - Old JWT
   * @param customClaims    - Custom Claims
   * @param refreshDuration - New expiration in seconds; null or 0 keeps the current expiration
   * @return - New JWT
   */
  Token updateJWTWithCustomClaims(String jwt, Map<String, Object> customClaims, Integer refreshDuration)
      throws DescopeException;

  /**
   * Create a JWT template. The template is validated first and is not saved if validation fails.
   *
   * @param template - The template to create; name and type are required
   * @return the created template
   */
  JwtTemplate createJwtTemplate(JwtTemplate template) throws DescopeException;

  /**
   * Update an existing JWT template by its ID. All fields override the existing template.
   *
   * @param template - The template to update; id, name and type are required
   * @return the updated template
   */
  JwtTemplate updateJwtTemplate(JwtTemplate template) throws DescopeException;

  /**
   * Delete a JWT template by its ID. This action is irreversible.
   *
   * @param id - The template ID
   */
  void deleteJwtTemplate(String id) throws DescopeException;

  /**
   * Load a JWT template by its ID.
   *
   * @param id - The template ID
   * @return the template
   */
  JwtTemplate loadJwtTemplate(String id) throws DescopeException;

  /**
   * List all the JWT templates of the project.
   *
   * @return the templates
   */
  List<JwtTemplate> listJwtTemplates() throws DescopeException;

  /**
   * Validate a JWT template without saving it. Pass an existing template ID, an inline template,
   * or both. A template that fails validation returns valid false with its issues, not an error.
   *
   * @param id       - An existing template ID (optional if template is given)
   * @param template - An inline template (optional if id is given)
   * @return the validation result
   */
  ValidateJwtTemplateResponse validateJwtTemplate(String id, JwtTemplate template) throws DescopeException;

  /**
   * List the JWT template library: read-only starter templates shipped by Descope.
   *
   * @return the library entries
   */
  List<JwtTemplateLibraryEntry> listJwtTemplateLibrary() throws DescopeException;

  /**
   * Load a JWT template library entry by its ID, including its claims.
   *
   * @param id - The library entry ID
   * @return the library entry
   */
  JwtTemplateLibraryEntry loadJwtTemplateLibraryEntry(String id) throws DescopeException;

  /**
   * Create a new JWT template from a library entry, with optional overrides applied before save.
   *
   * @param request - The library entry ID (required) and overrides
   * @return the created template
   */
  JwtTemplate applyJwtTemplateFromLibrary(ApplyJwtTemplateFromLibraryRequest request) throws DescopeException;

  AuthenticationInfo signUp(String loginId, MgmtSignUpUser signUpUserDetails)
          throws DescopeException;

  AuthenticationInfo signUpOrIn(String loginId, MgmtSignUpUser signUpUserDetails)
          throws DescopeException;

  AuthenticationInfo signIn(String loginId, LoginOptions loginOptions) throws DescopeException;

  AuthenticationInfo anonymous(AnonymousUserRequest request) throws DescopeException;

  /**
   * Generate a client assertion JWT for OAuth 2.0 client credentials flow.
   * This JWT can be used as a client authentication method when requesting access tokens.
   *
   * @param issuer          - The issuer of the JWT (typically the client ID)
   * @param subject         - The subject of the JWT (typically the client ID)
   * @param audience        - The audience of the JWT (typically the authorization server)
   * @param expiresIn       - Expiration time in seconds
   * @param flattenAudience - Whether to flatten the audience array to a single string (optional)
   * @param algorithm       - The signing algorithm to use: RS256, RS384, or ES384 (optional)
   * @return ClientAssertionResponse containing the generated JWT
   * @throws DescopeException if validation fails or the request cannot be completed
   */
  ClientAssertionResponse generateClientAssertionJwt(String issuer, String subject,
      List<String> audience, Integer expiresIn, Boolean flattenAudience, String algorithm)
      throws DescopeException;

  /**
   * Impersonate another user. The impersonator user must have the requested permission
   * otherwise the operation will fail. A new JWT for the impersonated user will be returned.
   *
   * @param impersonatorId  - The ID of the impersonator (a valid login ID or user ID)
   * @param loginId         - The login ID of the user to impersonate
   * @param validateConsent - Whether to validate that consent to impersonation was given
   * @param customClaims    - Custom claims to add to the impersonated JWT (optional)
   * @param tenantId        - The tenant to select for the impersonated user (optional)
   * @return - New JWT for the impersonated user
   */
  String impersonate(String impersonatorId, String loginId, boolean validateConsent,
      Map<String, Object> customClaims, String tenantId) throws DescopeException;

  /**
   * Impersonate another user. The impersonator user must have the requested permission
   * otherwise the operation will fail. A new JWT for the impersonated user will be returned.
   *
   * @param impersonatorId    - The ID of the impersonator (a valid login ID or user ID)
   * @param loginId           - The login ID of the user to impersonate
   * @param validateConsent   - Whether to validate that consent to impersonation was given
   * @param customClaims      - Custom claims to add to the impersonated JWT (optional)
   * @param tenantId          - The tenant to select for the impersonated user (optional)
   * @param refreshDuration   - Refresh token duration in seconds (optional)
   * @param sessionCookieName - Session cookie name (optional)
   * @return - New JWT for the impersonated user
   */
  String impersonate(String impersonatorId, String loginId, boolean validateConsent,
      Map<String, Object> customClaims, String tenantId, Integer refreshDuration, String sessionCookieName)
      throws DescopeException;

  /**
   * Impersonate another user with a step-up JWT. The impersonator user must have the requested
   * permission otherwise the operation will fail. A new JWT for the impersonated user will be
   * returned.
   *
   * @param impersonatorId  - The ID of the impersonator (a valid login ID or user ID)
   * @param loginId         - The login ID of the user to impersonate
   * @param validateConsent - Whether to validate that consent to impersonation was given
   * @param customClaims    - Custom claims to add to the impersonated JWT (optional)
   * @param tenantId        - The tenant to select for the impersonated user (optional)
   * @return - New step-up JWT for the impersonated user
   */
  String impersonateStepup(String impersonatorId, String loginId, boolean validateConsent,
      Map<String, Object> customClaims, String tenantId) throws DescopeException;

  /**
   * Impersonate another user with a step-up JWT. The impersonator user must have the requested
   * permission otherwise the operation will fail. A new JWT for the impersonated user will be
   * returned.
   *
   * @param impersonatorId    - The ID of the impersonator (a valid login ID or user ID)
   * @param loginId           - The login ID of the user to impersonate
   * @param validateConsent   - Whether to validate that consent to impersonation was given
   * @param customClaims      - Custom claims to add to the impersonated JWT (optional)
   * @param tenantId          - The tenant to select for the impersonated user (optional)
   * @param refreshDuration   - Refresh token duration in seconds (optional)
   * @param sessionCookieName - Session cookie name (optional)
   * @return - New step-up JWT for the impersonated user
   */
  String impersonateStepup(String impersonatorId, String loginId, boolean validateConsent,
      Map<String, Object> customClaims, String tenantId, Integer refreshDuration, String sessionCookieName)
      throws DescopeException;

  /**
   * Stop an active impersonation given the impersonated user's JWT. A new JWT for the original
   * (impersonator) user will be returned.
   *
   * @param jwt          - The impersonated user's JWT
   * @param customClaims - Custom claims to add to the returned JWT (optional)
   * @param tenantId     - The tenant to select for the returned JWT (optional)
   * @return - New JWT for the original impersonator user
   */
  String stopImpersonation(String jwt, Map<String, Object> customClaims, String tenantId)
      throws DescopeException;

  /**
   * Stop an active impersonation given the impersonated user's JWT. A new JWT for the original
   * (impersonator) user will be returned.
   *
   * @param jwt             - The impersonated user's JWT
   * @param customClaims    - Custom claims to add to the returned JWT (optional)
   * @param tenantId        - The tenant to select for the returned JWT (optional)
   * @param refreshDuration - Refresh duration for the returned JWT (optional)
   * @return - New JWT for the original impersonator user
   */
  String stopImpersonation(String jwt, Map<String, Object> customClaims, String tenantId,
      Integer refreshDuration) throws DescopeException;
}
