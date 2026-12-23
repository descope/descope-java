package com.descope.sdk.auth;

import com.descope.exception.DescopeException;
import com.descope.model.auth.AccessKeyLoginOptions;
import com.descope.model.auth.AuthenticationInfo;
import com.descope.model.auth.ExchangeAccessKeyResponse;
import com.descope.model.auth.LogoutOptions;
import com.descope.model.auth.LogoutResponse;
import com.descope.model.auth.MyTenantsResponse;
import com.descope.model.jwt.Token;
import com.descope.model.user.response.UserHistoryResponse;
import com.descope.model.user.response.UserResponse;
import java.util.List;

public interface AuthenticationService {

  /**
   * Use to validate a session token directly. Should be called before any private API call that
   * requires authorization.
   *
   * @param sessionToken - JWT Session Token
   * @return {@link Token Token}
   * @throws DescopeException - error upon failure
   */
  Token validateSessionWithToken(String sessionToken) throws DescopeException;

  /**
   * Use to refresh the given session using a refresh token. Returns the new session token.
   * Alternatively use ValidateAndRefreshSessionWithTokens to only refresh the session token if not valid.
   *
   * @param refreshToken - Refresh Token
   * @return {@link Token Token}
   * @throws DescopeException - error upon failure
   */
  Token refreshSessionWithToken(String refreshToken) throws DescopeException;

  /**
   * Use to refresh the given session using a refresh token. Returns the new authentication info with tokens.
   * Should be used when jwt rotation is enabled in the project configuration to retrieve the new refresh token.
   * Alternatively use ValidateAndRefreshSessionWithTokensAuthenticationInfo
   * to only refresh the session token if not valid.
   *
   * @param refreshToken - Refresh Token
   * @return {@link AuthenticationInfo the full authentication info including refresh token and user}
   * @throws DescopeException - error upon failure
   */
  AuthenticationInfo refreshSessionWithTokenAuthenticationInfo(String refreshToken) throws DescopeException;

  /**
    * For a user with access to multiple tenants, set a specific tenant as the
    * current selected one.
    * This returns updated JWTs.
    *
    * @param tenantId     - Tenant ID to select
    * @param refreshToken - Refresh token
    * @return {@link AuthenticationInfo} the full authentication info including new
    *         tokens
    * @throws DescopeException - error upon failure
    */
  AuthenticationInfo selectTenant(String tenantId, String refreshToken) throws DescopeException;

  /**
   * Use to validate a session with the session and refresh tokens.
   * If the session token is valid, it is returned in the form of a Token object.
   * If not, use the refresh token to refresh and return the new session token.
   *
   * @param sessionToken - Session Token
   * @param refreshToken - Refresh Token
   * @return {@link Token Token}
   * @throws DescopeException - error upon failure
   */
  Token validateAndRefreshSessionWithTokens(String sessionToken, String refreshToken)
      throws DescopeException;

  /**
   * Use to validate a session with the session and refresh tokens.
   * Should be used when jwt rotation is enabled in the project configuration to retrieve the new refresh token.
   * If the session token is valid, it is returned in the form of an AuthenticationInfo object.
   * If not, use the refresh token to refresh and return the new session token.
   *
   * @param sessionToken - Session Token
   * @param refreshToken - Refresh Token
   * @return {@link AuthenticationInfo the full authentication info including refresh token and user}
   * @throws DescopeException - error upon failure
   */
  AuthenticationInfo validateAndRefreshSessionWithTokensAuthenticationInfo(String sessionToken, String refreshToken)
      throws DescopeException;

  /**
   * Use to exchange an access key for a session token.
   *
   * @param accessKey - Access Key
   * @return {@link Token Token}
   * @throws DescopeException if there is an error
   */
  Token exchangeAccessKey(String accessKey) throws DescopeException;

  /**
   * Use to exchange an access key for a session token with login options.
   *
   * @param accessKey - Access Key
   * @param loginOptions - {@link AccessKeyLoginOptions loginOptions}
   * @return {@link Token Token}
   * @throws DescopeException if there is an error
   */
  Token exchangeAccessKey(String accessKey, AccessKeyLoginOptions loginOptions) throws DescopeException;

  /**
   * Use to exchange an access key for a session token, also returning the access key's ID.
   *
   * @param accessKey - Access Key
   * @return {@link ExchangeAccessKeyResponse ExchangeAccessKeyResponse}
   * @throws DescopeException if there is an error
   */
  ExchangeAccessKeyResponse exchangeAccessKeyWithResponse(String accessKey) throws DescopeException;

  /**
   * Use to exchange an access key for a session token with login options, also returning the access key's ID.
   *
   * @param accessKey - Access Key
   * @param loginOptions - {@link AccessKeyLoginOptions loginOptions}
   * @return {@link ExchangeAccessKeyResponse ExchangeAccessKeyResponse}
   * @throws DescopeException if there is an error
   */
  ExchangeAccessKeyResponse exchangeAccessKeyWithResponse(String accessKey, AccessKeyLoginOptions loginOptions)
      throws DescopeException;

  /**
   * Use to ensure that a validated session token has been granted the specified permissions. This
   * is a shortcut for validatePermissions(token, "", permissions)
   *
   * @param token - {@link Token Token}
   * @param permissions - List of permissions.
   * @return is valid permissions.
   * @throws DescopeException if there is an error
   */
  boolean validatePermissions(Token token, List<String> permissions) throws DescopeException;

  /**
   * Use to ensure that a validated session token has been granted the specified permissions for a
   * specific tenant.
   *
   * @param token - {@link Token Token}
   * @param tenant - Tenant ID.
   * @param permissions - List of permissions.
   * @return is valid permissions.
   * @throws DescopeException if there is an error
   */
  boolean validatePermissions(Token token, String tenant, List<String> permissions)
      throws DescopeException;

  /**
   * Use to retrieves the permissions from top level token's claims that match the specified permissions list. This
   * is a shortcut for getMatchedPermissions(token, "", permissions)
   *
   * @param token - {@link Token Token}
   * @param permissions - List of permissions.
   * @return is valid permissions.
   * @throws DescopeException if there is an error
   */
  List<String> getMatchedPermissions(Token token, List<String> permissions) throws DescopeException;

  /**
   * Use to retrieves the permissions from token's claims of a specific tenant
  * that match the specified permissions list.
  * This is a shortcut for getMatchedPermissions(token, "", permissions)
   *
   * @param token - {@link Token Token}
   * @param tenant - Tenant ID.
   * @param permissions - List of permissions.
   * @return is valid permissions.
   * @throws DescopeException if there is an error
   */
  List<String> getMatchedPermissions(Token token, String tenant, List<String> permissions) throws DescopeException;

  /**
   * Use to ensure that a validated session token has been granted the specified roles. This is a
   * shortcut for validateRoles(token, "", roles)
   *
   * @param token - {@link Token Token}
   * @param roles - List of roles.
   * @return is valid roles.
   * @throws DescopeException if there is an error
   */
  boolean validateRoles(Token token, List<String> roles) throws DescopeException;

  /**
   * Use to ensure that a validated session token has been granted the specified roles for a
   * specific tenant.
   *
   * @param token - {@link Token Token}
   * @param tenant - Tenant ID.
   * @param roles - List of roles.
   * @return is valid roles.
   * @throws DescopeException if there is an error
   */
  boolean validateRoles(Token token, String tenant, List<String> roles) throws DescopeException;

  /**
  * Use to retrieves the roles from top level token's claims that match the specified roles list. This
  * is a shortcut for getMatchedRoles(token, "", roles)
  *
  * @param token - {@link Token Token}
  * @param roles - List of roles.
  * @return is valid roles.
  * @throws DescopeException if there is an error
  */
  List<String> getMatchedRoles(Token token, List<String> roles) throws DescopeException;

  /**
  * Use to retrieves the roles from token's claims of a specific tenant
  * that match the specified roles list.
  *
  * @param token - {@link Token Token}
  * @param tenant - Tenant ID.
  * @param roles - List of roles.
  * @return is valid permissions.
  * @throws DescopeException if there is an error
  */
  List<String> getMatchedRoles(Token token, String tenant, List<String> roles) throws DescopeException;

  /**
   * Return the list of roles granted to the validated session token in the given tenant.
   *
   * @param token - {@link Token Token}
   * @param tenant - Tenant ID.
   * @return {@link List} of {@link String} roles the user has in the tenant
   * @throws DescopeException if there is an error
   */
  List<String> getRoles(Token token, String tenant) throws DescopeException;

  /**
   * Return the list of roles granted to the validated session token.
   *
   * @param token - {@link Token Token}
   * @return {@link List} of {@link String} roles the user has globally in the project
   * @throws DescopeException if there is an error
   */
  List<String> getRoles(Token token) throws DescopeException;

  /**
   * Return the list of permissions granted to the validated session token in the given tenant.
   *
   * @param token - {@link Token Token}
   * @param tenant - Tenant ID.
   * @return {@link List} of {@link String} permissions the user has in the tenant
   * @throws DescopeException if there is an error
   */
  List<String> getPermissions(Token token, String tenant) throws DescopeException;

  /**
   * Return the list of permissions granted to the validated session token.
   *
   * @param token - {@link Token Token}
   * @return {@link List} of {@link String} permissions the user has globally in the project
   * @throws DescopeException if there is an error
   */
  List<String> getPermissions(Token token) throws DescopeException;

  /**
   * Return the list of associated tenant IDs in the given token.
   *
   * @param token - {@link Token Token}
   * @return {@link List} of {@link String} tenant IDs that the user is associated with
   * @throws DescopeException if there is an error
   */
  List<String> getTenantIds(Token token) throws DescopeException;

  /**
   * Used to log out of current device session.
   *
   * @param refreshToken - token
   * @throws DescopeException if there is an error
   */
  void logout(String refreshToken) throws DescopeException;

  /**
   * Used to log out of current device session, optionally also logging the user out of their SSO identity provider.
   *
   * @param refreshToken - token
   * @param options - {@link LogoutOptions LogoutOptions}, may be null
   * @return {@link LogoutResponse LogoutResponse} with the ssoLogoutUrl to send the browser to, when set
   * @throws DescopeException if there is an error
   */
  LogoutResponse logout(String refreshToken, LogoutOptions options) throws DescopeException;

  /**
   * Used to log out of all device sessions.
   *
   * @param refreshToken - token
   * @throws DescopeException if there is an error
   */
  void logoutAll(String refreshToken) throws DescopeException;

  /**
   * Used to log out of all device sessions, optionally also logging the user out of their SSO identity provider.
   *
   * @param refreshToken - token
   * @param options - optional {@link LogoutOptions}, may be null
   * @return {@link LogoutResponse} with the SSO logout URL to send the browser to, when there is one
   * @throws DescopeException if there is an error
   */
  LogoutResponse logoutAll(String refreshToken, LogoutOptions options) throws DescopeException;

  /**
   * Use to retrieve current session user details. The request requires a valid refresh token.
   *
   * @param refreshToken a valid refresh token
   * @return {@link UserResponse} returns the user details.
   * @throws DescopeException if there is an error or token is not valid
   */
  UserResponse me(String refreshToken) throws DescopeException;

  /**
   * Use to retrieve current session user history. The request requires a valid refresh token.
   *
   * @param refreshToken a valid refresh token
   * @return {@link UserHistoryResponse} returns the user authentication history.
   * @throws DescopeException if there is an error or token is not valid
   */
  List<UserHistoryResponse> history(String refreshToken) throws DescopeException;

  /**
   * Use to retrieve details of tenants the current session user belongs to. The request requires a valid refresh token.
   * Either set dct to true or provide tenant IDs, not both.
   *
   * @param refreshToken a valid refresh token
   * @param dct true to get the currently selected tenant, taken from the token's dct claim
   * @param ids IDs of the tenants to get, may be null when dct is true
   * @return {@link MyTenantsResponse} returns the tenants' details.
   * @throws DescopeException if there is an error or token is not valid
   */
  MyTenantsResponse myTenants(String refreshToken, boolean dct, List<String> ids) throws DescopeException;
}
