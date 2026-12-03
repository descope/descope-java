package com.descope.sdk.auth;

import com.descope.enums.SAMLPrompt;
import com.descope.exception.DescopeException;
import com.descope.model.auth.AuthenticationInfo;
import com.descope.model.magiclink.LoginOptions;
import java.util.List;

public interface SAMLService {
  /**
   * tart will initiate a SAML login flow.
   *
   * @param tenant       - tenant
   * @param returnURL    - return url
   * @param loginOptions - {@link LoginOptions loginOptions}
   * @return will be the redirect URL that needs to return to client
   * @throws DescopeException - error upon failure
   */
  String start(String tenant, String returnURL, LoginOptions loginOptions) throws DescopeException;

  /**
   * Start will initiate a SAML login flow.
   *
   * @param tenant         - tenant
   * @param returnURL      - return url
   * @param loginOptions   - {@link LoginOptions loginOptions}. When step-up or MFA is set, its
   *                       {@code jwt} must hold the user's refresh JWT.
   * @param prompt         - optional prompt values to pass to the IdP
   * @param forceAuthn     - force the IdP to re-authenticate the user
   * @param loginHint      - optional login hint to pass to the IdP
   * @param initiatedEmail - optional email the login was initiated with
   * @return will be the redirect URL that needs to return to client
   * @throws DescopeException - error upon failure
   */
  String start(String tenant, String returnURL, LoginOptions loginOptions, List<SAMLPrompt> prompt,
      boolean forceAuthn, String loginHint, String initiatedEmail) throws DescopeException;

  /**
   * ExchangeToken - Finalize SAML authentication.
   *
   * @param code - Code to be validated
   * @return Authentication info. When {@code getSsoAuthenticationOnly()} is true, no session
   *     was issued and the token is null: do not treat the result as a login.
   * @throws DescopeException - error upon failure
   */

  AuthenticationInfo exchangeToken(String code) throws DescopeException;

}
