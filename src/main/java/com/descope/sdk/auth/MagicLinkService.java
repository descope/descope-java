package com.descope.sdk.auth;

import com.descope.enums.DeliveryMethod;
import com.descope.exception.DescopeException;
import com.descope.model.auth.AuthenticationInfo;
import com.descope.model.auth.UpdateOptions;
import com.descope.model.magiclink.LoginOptions;
import com.descope.model.magiclink.SignUpOptions;
import com.descope.model.user.User;
import java.util.Map;

public interface MagicLinkService {

  /**
   * SignIn - Use to login a user based on a magic link that will be sent either email, sms or
   * whatsapp and choose the selected delivery method for verification (see auth/DeliveryMethod).
   * returns the masked address where the link was sent (email, sms or whatsapp) or an error upon
   * failure.
   *
   * @param deliveryMethod - {@link DeliveryMethod DeliveryMethod}
   * @param loginId - User login ID
   * @param uri - Base URI
   * @param token - when doing step-up or mfa then we need current session token
   * @param loginOptions - {@link LoginOptions LoginOptions}
   * @return masked address where the link was sent (email, whatsapp or phone)
   * @throws DescopeException - error upon failure
   */
  String signIn(
      DeliveryMethod deliveryMethod,
      String loginId,
      String uri,
      String token,
      LoginOptions loginOptions)
      throws DescopeException;

  /**
   * Use to login a user based on a magic link, choosing the provider, template and SSO application.
   *
   * @param deliveryMethod - {@link com.descope.enums.DeliveryMethod DeliveryMethod}
   * @param loginId - User login ID
   * @param uri - Base URI
   * @param token - the user's refresh token, required for step-up or mfa
   * @param loginOptions - {@link LoginOptions LoginOptions}. Don't set pkceChallenge for magic links: the
   *     link is sent, but verify always fails for it
   * @param providerId - optional ID of the messaging provider to send with
   * @param templateId - optional ID of the message template to use. Takes effect only with a custom messaging
   *     provider (providerId, or the one set in the project), and is ignored with Descope's built-in one.
   *     The templateId in loginOptions, when set, is used instead
   * @param ssoAppId - optional ID of the SSO application the user signs in to. The ssoAppId in
   *     loginOptions, when set, is used instead
   * @param useRecovery - optional, use the recovery email or phone of the user
   * @return masked address where the link was sent (email, whatsapp or phone)
   * @throws DescopeException - error upon failure
   */
  String signIn(DeliveryMethod deliveryMethod, String loginId, String uri, String token, LoginOptions loginOptions,
      String providerId, String templateId, String ssoAppId, Boolean useRecovery) throws DescopeException;

  /**
   * Use to create a new user based on the given loginID either email, sms or whatsapp. Choose the
   * selected delivery method for verification.
   *
   * @param deliveryMethod - {@link com.descope.enums.DeliveryMethod DeliveryMethod}
   * @param loginId - User login ID
   * @param uri - Base URI
   * @param user - {@link User User}
   * @return masked address where the link was sent (email, whatsapp or phone)
   * @throws DescopeException - error upon failure
   */
  String signUp(DeliveryMethod deliveryMethod, String loginId, String uri, User user)
      throws DescopeException;

  /**
   * Use to create a new user based on the given loginID either email, sms or whatsapp. Choose the
   * selected delivery method for verification.
   *
   * @param deliveryMethod - {@link com.descope.enums.DeliveryMethod DeliveryMethod}
   * @param loginId - User login ID
   * @param uri - Base URI
   * @param user - {@link User User}
   * @param signupOptions - optional claims and template strings
   * @return masked address where the link was sent (email, whatsapp or phone)
   * @throws DescopeException - error upon failure
   */
  String signUp(DeliveryMethod deliveryMethod, String loginId, String uri, User user, SignUpOptions signupOptions)
      throws DescopeException;

  /**
   * Use to create a new user based on the given loginID, choosing the provider and template.
   *
   * @param deliveryMethod - {@link com.descope.enums.DeliveryMethod DeliveryMethod}
   * @param loginId - User login ID, overrides the loginId in user
   * @param uri - Base URI
   * @param user - {@link User User}
   * @param signupOptions - {@link SignUpOptions SignUpOptions}
   * @param providerId - optional ID of the messaging provider to send with
   * @param templateId - optional ID of the message template to use. Takes effect only with a custom messaging
   *     provider (providerId, or the one set in the project), and is ignored with Descope's built-in one.
   *     The templateId in signupOptions, when set, is used instead
   * @return masked address where the link was sent (email, whatsapp or phone)
   * @throws DescopeException - error upon failure
   */
  String signUp(DeliveryMethod deliveryMethod, String loginId, String uri, User user, SignUpOptions signupOptions,
      String providerId, String templateId) throws DescopeException;

  /**
   * Verify - Use to verify a SignIn/SignUp request, based on the magic link token generated. if the
   * link was generated with crossDevice, the authentication info will be nil, and should returned
   * with GetSession.
   *
   * @param token - Token
   * @return {@link AuthenticationInfo}
   * @throws DescopeException when error occurs
   */
  AuthenticationInfo verify(String token) throws DescopeException;

  /**
   * Use to login in using loginID, if user does not exist, a new user will be created with the
   * given loginID. Choose the selected delivery method for verification
   *
   * @param deliveryMethod - {@link com.descope.enums.DeliveryMethod DeliveryMethod}
   * @param loginId - User login ID
   * @param uri - Base URI
   * @return masked address where the link was sent (email, whatsapp or phone)
   * @throws DescopeException - error upon failure
   */
  String signUpOrIn(DeliveryMethod deliveryMethod, String loginId, String uri)
      throws DescopeException;

  /**
   * Use to login in using loginID with login options. If the user does not exist, a new user will be created with
   * the given loginID.
   *
   * @param deliveryMethod - {@link com.descope.enums.DeliveryMethod DeliveryMethod}
   * @param loginId - User login ID
   * @param uri - Base URI
   * @param token - the user's refresh token, required for step-up or mfa
   * @param loginOptions - {@link LoginOptions LoginOptions}. Don't set pkceChallenge for magic links: the
   *     link is sent, but verify always fails for it
   * @param providerId - optional ID of the messaging provider to send with
   * @param templateId - optional ID of the message template to use. Takes effect only with a custom messaging
   *     provider (providerId, or the one set in the project), and is ignored with Descope's built-in one.
   *     The templateId in loginOptions, when set, is used instead
   * @param ssoAppId - optional ID of the SSO application the user signs in to. The ssoAppId in
   *     loginOptions, when set, is used instead
   * @return masked address where the link was sent (email, whatsapp or phone)
   * @throws DescopeException - error upon failure
   */
  String signUpOrIn(DeliveryMethod deliveryMethod, String loginId, String uri, String token, LoginOptions loginOptions,
      String providerId, String templateId, String ssoAppId) throws DescopeException;

  /**
   * Use to update email and validate via magiclink.
   *
   * @param loginId - User login ID
   * @param email - User email
   * @param uri - Base URI
   * @param refreshToken - refresh token to perform the update
   * @param updateOptions - update options for the update
   * @return masked address where the link was sent (email)
   * @throws DescopeException - error upon failure
   */
  String updateUserEmail(String loginId, String email, String uri, String refreshToken, UpdateOptions updateOptions)
      throws DescopeException;

  /**
   * Use to update email and validate via magiclink.
   *
   * @param loginId - User login ID
   * @param email - User email
   * @param uri - Base URI
   * @param refreshToken - refresh token to perform the update
   * @param updateOptions - update options for the update
   * @param templateOptions - optional parameters for template
   * @return masked address where the link was sent (email)
   * @throws DescopeException - error upon failure
   */
  String updateUserEmail(String loginId, String email, String uri, String refreshToken, UpdateOptions updateOptions,
        Map<String, String> templateOptions)
      throws DescopeException;

  /**
   * Use to update email and validate via magiclink, choosing the provider, template and locale.
   *
   * @param loginId - User login ID
   * @param email - User email
   * @param uri - Base URI
   * @param refreshToken - refresh token to perform the update
   * @param updateOptions - update options for the update
   * @param templateOptions - optional parameters for template
   * @param providerId - optional ID of the messaging provider to send with
   * @param templateId - optional ID of the message template to use. Takes effect only with a custom messaging
   *     provider (providerId, or the one set in the project), and is ignored with Descope's built-in one
   * @param locale - optional locale of the message
   * @param failOnConflict - optional, fail the later verify of the link, not this call, when the new email becomes a
   *     login ID (added with addToLoginIds, or replacing one) that another user already has. Otherwise the two users
   *     are merged
   * @return masked address where the link was sent (email)
   * @throws DescopeException - error upon failure
   */
  String updateUserEmail(String loginId, String email, String uri, String refreshToken, UpdateOptions updateOptions,
      Map<String, String> templateOptions, String providerId, String templateId, String locale,
      Boolean failOnConflict) throws DescopeException;

  /**
   * Use to update phone and validate via magiclink. Allowed methods are phone based methods -
   * whatsapp and SMS
   *
   * @param deliveryMethod - {@link com.descope.enums.DeliveryMethod DeliveryMethod}
   * @param loginId - User login ID
   * @param phone - User phone
   * @param uri - Base URI
   * @param refreshToken - refresh token to perform the update
   * @param updateOptions - update options for the update
   * @return masked address where the link was sent (whatsapp or sms)
   * @throws DescopeException - error upon failure
   */
  String updateUserPhone(
      DeliveryMethod deliveryMethod, String loginId, String phone, String uri, String refreshToken,
      UpdateOptions updateOptions) throws DescopeException;

  /**
   * Use to update phone and validate via magiclink. Allowed methods are phone based methods -
   * whatsapp and SMS
   *
   * @param deliveryMethod - {@link com.descope.enums.DeliveryMethod DeliveryMethod}
   * @param loginId - User login ID
   * @param phone - User phone
   * @param uri - Base URI
   * @param refreshToken - refresh token to perform the update
   * @param updateOptions - update options for the update
   * @param templateOptions - optional parameters for template
   * @return masked address where the link was sent (whatsapp or sms)
   * @throws DescopeException - error upon failure
   */
  String updateUserPhone(
      DeliveryMethod deliveryMethod, String loginId, String phone, String uri, String refreshToken,
      UpdateOptions updateOptions, Map<String, String> templateOptions) throws DescopeException;

  /**
   * Use to update phone and validate via magiclink, choosing the provider, template and locale. Allowed methods are
   * phone based methods - whatsapp and SMS
   *
   * @param deliveryMethod - {@link com.descope.enums.DeliveryMethod DeliveryMethod}
   * @param loginId - User login ID
   * @param phone - User phone
   * @param uri - Base URI
   * @param refreshToken - refresh token to perform the update
   * @param updateOptions - update options for the update
   * @param templateOptions - optional parameters for template
   * @param providerId - optional ID of the messaging provider to send with
   * @param templateId - optional ID of the message template to use. Takes effect only with a custom messaging
   *     provider (providerId, or the one set in the project), and is ignored with Descope's built-in one
   * @param locale - optional locale of the message
   * @param failOnConflict - optional, fail the later verify of the link, not this call, when the new phone becomes a
   *     login ID (added with addToLoginIds, or replacing one) that another user already has. Otherwise the two users
   *     are merged
   * @return masked address where the link was sent (whatsapp or sms)
   * @throws DescopeException - error upon failure
   */
  String updateUserPhone(DeliveryMethod deliveryMethod, String loginId, String phone, String uri, String refreshToken,
      UpdateOptions updateOptions, Map<String, String> templateOptions, String providerId, String templateId,
      String locale, Boolean failOnConflict) throws DescopeException;
}
