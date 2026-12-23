package com.descope.sdk.auth;

import com.descope.exception.DescopeException;
import com.descope.model.auth.AuthenticationInfo;
import com.descope.model.auth.UpdateOptions;
import com.descope.model.enchantedlink.EnchantedLinkResponse;
import com.descope.model.enchantedlink.EnchantedLinkSignUpLoginOptions;
import com.descope.model.enchantedlink.EnchantedLinkSignUpUser;
import com.descope.model.enchantedlink.PhoneEnchantedLinkResponse;
import com.descope.model.magiclink.LoginOptions;
import com.descope.model.magiclink.SignUpOptions;
import com.descope.model.user.User;
import java.util.Map;

public interface EnchantedLinkService {
  /**
   * Use to login a user based on an enchanted link that will be sent by email.
   *
   * @param loginId      - User login ID
   * @param uri          - Base URI
   * @param token        - when doing step-up or mfa then we need current session token
   * @param loginOptions - {@link LoginOptions LoginOptions}
   * @return pendingRef, linkId and masked email
   * @throws DescopeException - error upon failure
   */
  EnchantedLinkResponse signIn(
      String loginId,
      String uri,
      String token,
      LoginOptions loginOptions)
      throws DescopeException;

  /**
   * Use to login a user based on an enchanted link that will be sent by email.
   *
   * @param loginId      - User login ID
   * @param uri          - Base URI
   * @param token        - the user's refresh token, required for step-up or mfa
   * @param loginOptions - {@link LoginOptions LoginOptions}
   * @param providerId   - optional ID of the messaging provider that sends the link
   * @param templateId   - optional ID of the message template
   *                     (loginOptions.templateId wins when both are set)
   * @param ssoAppId     - optional ID of the SSO application
   *                     (loginOptions.ssoAppId wins when both are set)
   * @param useRecovery  - optional, use the user's recovery email
   * @return pendingRef, linkId and masked email
   * @throws DescopeException - error upon failure
   */
  EnchantedLinkResponse signIn(String loginId, String uri, String token, LoginOptions loginOptions,
      String providerId, String templateId, String ssoAppId, Boolean useRecovery) throws DescopeException;

  /**
   * Use to login a user based on an enchanted link that will be sent by SMS.
   *
   * @param loginId      - User login ID
   * @param uri          - Base URI
   * @param token        - when doing step-up or mfa then we need current session token
   * @param loginOptions - {@link LoginOptions LoginOptions}
   * @return pendingRef, linkId and masked phone
   * @throws DescopeException - error upon failure
   */
  PhoneEnchantedLinkResponse signInWithPhone(
      String loginId,
      String uri,
      String token,
      LoginOptions loginOptions)
      throws DescopeException;

  /**
   * Use to login a user based on an enchanted link that will be sent by SMS.
   *
   * @param loginId      - User login ID, a phone number
   * @param uri          - Base URI
   * @param token        - the user's refresh token, required for step-up or mfa
   * @param loginOptions - {@link LoginOptions LoginOptions}
   * @param providerId   - optional ID of the messaging provider that sends the link
   * @param templateId   - optional ID of the message template
   *                     (loginOptions.templateId wins when both are set)
   * @param ssoAppId     - optional ID of the SSO application
   *                     (loginOptions.ssoAppId wins when both are set)
   * @param useRecovery  - optional, use the user's recovery phone
   * @return pendingRef, linkId and masked phone
   * @throws DescopeException - error upon failure
   */
  PhoneEnchantedLinkResponse signInWithPhone(String loginId, String uri, String token, LoginOptions loginOptions,
      String providerId, String templateId, String ssoAppId, Boolean useRecovery) throws DescopeException;

  /**
   * Use to create a new user based on the given loginID either email or a phone.
   *
   * @param loginId - User login ID
   * @param uri     - Base URI
   * @param user    - {@link User User}
   * @return pendingRef, linkId and masked email
   * @throws DescopeException - error upon failure
   */
  EnchantedLinkResponse signUp(String loginId, String uri, User user)
      throws DescopeException;

  /**
   * Use to create a new user based on the given loginID either email or a phone.
   *
   * @param loginId - User login ID
   * @param uri     - Base URI
   * @param user    - {@link User User}
   * @param signupOptions - optional claims and template strings
   * @return pendingRef, linkId and masked email
   * @throws DescopeException - error upon failure
   */
  EnchantedLinkResponse signUp(String loginId, String uri, User user, SignUpOptions signupOptions)
      throws DescopeException;

  /**
   * Use to create a new user based on the given loginID, verified by an enchanted link sent by email.
   *
   * @param loginId      - User login ID, an email address unless the user's email is set
   * @param uri          - Base URI
   * @param user         - {@link EnchantedLinkSignUpUser EnchantedLinkSignUpUser}
   * @param loginOptions - {@link EnchantedLinkSignUpLoginOptions EnchantedLinkSignUpLoginOptions}
   * @param providerId   - optional ID of the messaging provider that sends the link
   * @param templateId   - optional ID of the message template
   *                     (loginOptions.templateId wins when both are set)
   * @return pendingRef, linkId and masked email
   * @throws DescopeException - error upon failure
   */
  EnchantedLinkResponse signUp(String loginId, String uri, EnchantedLinkSignUpUser user,
      EnchantedLinkSignUpLoginOptions loginOptions, String providerId, String templateId)
      throws DescopeException;

  /**
   * Use to create a new user with a phone number as the loginID, verified by an enchanted link
   * sent by SMS.
   *
   * @param loginId - User login ID, a phone number
   * @param uri     - Base URI
   * @param user    - {@link User User}
   * @return pendingRef, linkId and masked phone
   * @throws DescopeException - error upon failure
   */
  PhoneEnchantedLinkResponse signUpWithPhone(String loginId, String uri, User user)
      throws DescopeException;

  /**
   * Use to create a new user with a phone number as the loginID, verified by an enchanted link
   * sent by SMS.
   *
   * @param loginId - User login ID, a phone number
   * @param uri     - Base URI
   * @param user    - {@link User User}
   * @param signupOptions - optional claims and template strings
   * @return pendingRef, linkId and masked phone
   * @throws DescopeException - error upon failure
   */
  PhoneEnchantedLinkResponse signUpWithPhone(String loginId, String uri, User user,
      SignUpOptions signupOptions) throws DescopeException;

  /**
   * Use to create a new user based on the given loginID, verified by an enchanted link sent by SMS.
   *
   * @param loginId      - User login ID, a phone number unless the user's phone is set
   * @param uri          - Base URI
   * @param user         - {@link EnchantedLinkSignUpUser EnchantedLinkSignUpUser}
   * @param loginOptions - {@link EnchantedLinkSignUpLoginOptions EnchantedLinkSignUpLoginOptions}
   * @param providerId   - optional ID of the messaging provider that sends the link
   * @param templateId   - optional ID of the message template
   *                     (loginOptions.templateId wins when both are set)
   * @return pendingRef, linkId and masked phone
   * @throws DescopeException - error upon failure
   */
  PhoneEnchantedLinkResponse signUpWithPhone(String loginId, String uri, EnchantedLinkSignUpUser user,
      EnchantedLinkSignUpLoginOptions loginOptions, String providerId, String templateId)
      throws DescopeException;

  /**
   * Use to login in using loginID, if user does not exist, a new user will be created.
   *
   * @param loginId - User login ID
   * @param uri     - Base URI
   * @return pendingRef, linkId and masked email
   * @throws DescopeException - error upon failure
   */
  EnchantedLinkResponse signUpOrIn(String loginId, String uri)
      throws DescopeException;

  /**
   * Use to login a user, or create the user if it does not exist, based on an enchanted link
   * that will be sent by email.
   *
   * @param loginId      - User login ID
   * @param uri          - Base URI
   * @param token        - the user's refresh token, required for step-up or mfa
   * @param loginOptions - {@link LoginOptions LoginOptions}
   * @param providerId   - optional ID of the messaging provider that sends the link
   * @param templateId   - optional ID of the message template
   *                     (loginOptions.templateId wins when both are set)
   * @param ssoAppId     - optional ID of the SSO application
   *                     (loginOptions.ssoAppId wins when both are set)
   * @return pendingRef, linkId and masked email
   * @throws DescopeException - error upon failure
   */
  EnchantedLinkResponse signUpOrIn(String loginId, String uri, String token, LoginOptions loginOptions,
      String providerId, String templateId, String ssoAppId) throws DescopeException;

  /**
   * Use to login in using a phone number as the loginID, if user does not exist, a new user will
   * be created. The enchanted link is sent by SMS.
   *
   * @param loginId - User login ID, a phone number
   * @param uri     - Base URI
   * @return pendingRef, linkId and masked phone
   * @throws DescopeException - error upon failure
   */
  PhoneEnchantedLinkResponse signUpOrInWithPhone(String loginId, String uri)
      throws DescopeException;

  /**
   * Use to login a user, or create the user if it does not exist, based on an enchanted link
   * that will be sent by SMS.
   *
   * @param loginId      - User login ID, a phone number
   * @param uri          - Base URI
   * @param token        - the user's refresh token, required for step-up or mfa
   * @param loginOptions - {@link LoginOptions LoginOptions}
   * @param providerId   - optional ID of the messaging provider that sends the link
   * @param templateId   - optional ID of the message template
   *                     (loginOptions.templateId wins when both are set)
   * @param ssoAppId     - optional ID of the SSO application
   *                     (loginOptions.ssoAppId wins when both are set)
   * @return pendingRef, linkId and masked phone
   * @throws DescopeException - error upon failure
   */
  PhoneEnchantedLinkResponse signUpOrInWithPhone(String loginId, String uri, String token,
      LoginOptions loginOptions, String providerId, String templateId, String ssoAppId) throws DescopeException;

  /**
   * Use to get a session that was generated by SignIn/SignUp request.
   *
   * @param pendingRef - pending Ref
   * @return authentication info
   * @throws DescopeException - error upon failure
   */
  AuthenticationInfo getSession(String pendingRef) throws DescopeException;

  /**
   * Use to verify a SignIn/SignUp request, based on the enchanted link token generated.
   *
   * @param token - token to be validate
   * @throws DescopeException - error upon failure
   */
  void verify(String token) throws DescopeException;

  /**
   * Use to verify a SignIn/SignUp request that was sent with a PKCE challenge.
   *
   * @param token        - token to be validate
   * @param pkceVerifier - Base64 encoding of exactly 32 raw bytes. The pkceChallenge sent in the login
   *                     options must be the Base64-encoded SHA-256 digest of those raw bytes, not of
   *                     the encoded string. A failed attempt uses up the link
   * @throws DescopeException - error upon failure
   */
  void verify(String token, String pkceVerifier) throws DescopeException;

  /**
   * Use to update email and validate via enchanted link.
   *
   * @param loginId - User login ID
   * @param email   - User email
   * @param uri     - Base URI
   * @param refreshToken - refresh token to perform the update
   * @param updateOptions - update options for the update
   * @return {@link EnchantedLinkResponse} including masked address where the link was sent (email),
   *         link to chose and link to retrieve new session from
   * @throws DescopeException - error upon failure
   */
  EnchantedLinkResponse updateUserEmail(String loginId, String email, String uri, String refreshToken,
      UpdateOptions updateOptions) throws DescopeException;

  /**
   * Use to update email and validate via enchanted link.
   *
   * @param loginId - User login ID
   * @param email   - User email
   * @param uri     - Base URI
   * @param refreshToken - refresh token to perform the update
   * @param updateOptions - update options for the update
   * @param templateOptions - optional parameters for template
   * @return {@link EnchantedLinkResponse} including masked address where the link was sent (email),
   *         link to chose and link to retrieve new session from
   * @throws DescopeException - error upon failure
   */
  EnchantedLinkResponse updateUserEmail(String loginId, String email, String uri, String refreshToken,
      UpdateOptions updateOptions, Map<String, String> templateOptions) throws DescopeException;

  /**
   * Use to update email and validate via enchanted link.
   *
   * @param loginId         - User login ID
   * @param email           - User email
   * @param uri             - Base URI
   * @param refreshToken    - refresh token to perform the update
   * @param updateOptions   - update options for the update
   * @param templateOptions - optional parameters for template
   * @param providerId      - optional ID of the messaging provider that sends the link
   * @param templateId      - optional ID of the message template
   * @param locale          - optional locale of the message
   * @param failOnConflict  - optional, fail the verification of the link, not this call, when the new
   *                        email becomes a login ID (added with addToLoginIds, or replacing one)
   *                        that another user already has. Otherwise the two users are merged
   * @return {@link EnchantedLinkResponse} including masked address where the link was sent
   *         (email), link to chose and link to retrieve new session from
   * @throws DescopeException - error upon failure
   */
  EnchantedLinkResponse updateUserEmail(String loginId, String email, String uri, String refreshToken,
      UpdateOptions updateOptions, Map<String, String> templateOptions, String providerId, String templateId,
      String locale, Boolean failOnConflict) throws DescopeException;

  /**
   * Use to update phone and validate via enchanted link sent by SMS.
   *
   * @param loginId - User login ID
   * @param phone   - User phone number
   * @param uri     - Base URI
   * @param refreshToken - refresh token to perform the update
   * @param updateOptions - update options for the update
   * @return {@link PhoneEnchantedLinkResponse} including masked address where the link was sent
   *         (phone), link to chose and link to retrieve new session from
   * @throws DescopeException - error upon failure
   */
  PhoneEnchantedLinkResponse updateUserPhone(String loginId, String phone, String uri, String refreshToken,
      UpdateOptions updateOptions) throws DescopeException;

  /**
   * Use to update phone and validate via enchanted link sent by SMS.
   *
   * @param loginId - User login ID
   * @param phone   - User phone number
   * @param uri     - Base URI
   * @param refreshToken - refresh token to perform the update
   * @param updateOptions - update options for the update
   * @param templateOptions - optional parameters for template
   * @return {@link PhoneEnchantedLinkResponse} including masked address where the link was sent
   *         (phone), link to chose and link to retrieve new session from
   * @throws DescopeException - error upon failure
   */
  PhoneEnchantedLinkResponse updateUserPhone(String loginId, String phone, String uri, String refreshToken,
      UpdateOptions updateOptions, Map<String, String> templateOptions) throws DescopeException;

  /**
   * Use to update phone and validate via enchanted link sent by SMS.
   *
   * @param loginId         - User login ID
   * @param phone           - User phone number
   * @param uri             - Base URI
   * @param refreshToken    - refresh token to perform the update
   * @param updateOptions   - update options for the update
   * @param templateOptions - optional parameters for template
   * @param providerId      - optional ID of the messaging provider that sends the link
   * @param templateId      - optional ID of the message template
   * @param locale          - optional locale of the message
   * @param failOnConflict  - optional, fail the verification of the link, not this call, when the new
   *                        phone becomes a login ID (added with addToLoginIds, or replacing one)
   *                        that another user already has. Otherwise the two users are merged
   * @return {@link PhoneEnchantedLinkResponse} including masked address where the link was sent
   *         (phone), link to chose and link to retrieve new session from
   * @throws DescopeException - error upon failure
   */
  PhoneEnchantedLinkResponse updateUserPhone(String loginId, String phone, String uri, String refreshToken,
      UpdateOptions updateOptions, Map<String, String> templateOptions, String providerId, String templateId,
      String locale, Boolean failOnConflict) throws DescopeException;
}
