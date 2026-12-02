package com.descope.sdk.auth.impl;

import static com.descope.enums.DeliveryMethod.EMAIL;
import static com.descope.enums.DeliveryMethod.IM;
import static com.descope.enums.DeliveryMethod.SMS;
import static com.descope.enums.DeliveryMethod.VOICE;
import static com.descope.enums.DeliveryMethod.WHATSAPP;
import static com.descope.literals.Routes.AuthEndPoints.OTP_UPDATE_EMAIL_LINK;
import static com.descope.literals.Routes.AuthEndPoints.OTP_UPDATE_PHONE_LINK;
import static com.descope.literals.Routes.AuthEndPoints.SIGN_IN_OTP_LINK;
import static com.descope.literals.Routes.AuthEndPoints.SIGN_UP_OR_IN_OTP_LINK;
import static com.descope.literals.Routes.AuthEndPoints.SIGN_UP_OTP_LINK;
import static com.descope.literals.Routes.AuthEndPoints.VERIFY_OTP_LINK;
import static com.descope.utils.PatternUtils.EMAIL_PATTERN;
import static com.descope.utils.PatternUtils.PHONE_PATTERN;

import com.descope.enums.DeliveryMethod;
import com.descope.exception.DescopeException;
import com.descope.exception.ServerCommonException;
import com.descope.model.auth.AuthenticationInfo;
import com.descope.model.auth.UpdateOptions;
import com.descope.model.client.Client;
import com.descope.model.jwt.response.JWTResponse;
import com.descope.model.magiclink.LoginOptions;
import com.descope.model.magiclink.SignUpOptions;
import com.descope.model.magiclink.response.Masked;
import com.descope.model.otp.AuthenticationVerifyRequestBody;
import com.descope.model.otp.OTPOperationResponse;
import com.descope.model.otp.OTPSignInOptions;
import com.descope.model.otp.OTPSignUpOptions;
import com.descope.model.otp.OTPUpdateOptions;
import com.descope.model.otp.SignInRequest;
import com.descope.model.otp.SignUpRequest;
import com.descope.model.otp.UpdateEmailRequestBody;
import com.descope.model.otp.UpdatePhoneRequestBody;
import com.descope.model.user.User;
import com.descope.proxy.ApiProxy;
import com.descope.sdk.auth.OTPService;
import com.descope.utils.JwtUtils;
import java.net.URI;
import java.util.Map;
import org.apache.commons.lang3.StringUtils;

class OTPServiceImpl extends AuthenticationServiceImpl implements OTPService {

  OTPServiceImpl(Client client) {
    super(client);
  }

  @Override
  public String signIn(DeliveryMethod deliveryMethod, String loginId, LoginOptions loginOptions) {
    return signIn(deliveryMethod, loginId, loginOptions, null);
  }

  @Override
  public String signIn(DeliveryMethod deliveryMethod, String loginId, LoginOptions loginOptions, String refreshToken)
      throws DescopeException {
    if (StringUtils.isBlank(loginId)) {
      throw ServerCommonException.invalidArgument("Login ID");
    }
    Class<? extends Masked> maskedClass = getMaskedValue(deliveryMethod);
    Masked masked = sendSignIn(composeSignInURL(deliveryMethod), loginId, loginOptions, refreshToken, null,
        maskedClass);
    return masked.getMasked();
  }

  @Override
  public OTPOperationResponse signIn(DeliveryMethod deliveryMethod, String loginId, LoginOptions loginOptions,
      String refreshToken, OTPSignInOptions signInOptions) throws DescopeException {
    verifyLoginIdAndMethod(deliveryMethod, loginId);
    return sendSignIn(composeSignInURL(deliveryMethod), loginId, loginOptions, refreshToken, signInOptions,
        OTPOperationResponse.class);
  }

  private <T> T sendSignIn(URI uri, String loginId, LoginOptions loginOptions, String refreshToken,
      OTPSignInOptions signInOptions, Class<T> responseClass) {
    ApiProxy apiProxy;
    SignInRequest signInRequest = new SignInRequest(loginId, loginOptions);
    if (signInOptions != null) {
      signInRequest.setProviderId(signInOptions.getProviderId());
      signInRequest.setSsoAppId(signInOptions.getSsoAppId());
      signInRequest.setUseRecovery(signInOptions.getUseRecovery());
    }
    if (JwtUtils.isJWTRequired(loginOptions)) {
      if (StringUtils.isBlank(refreshToken)) {
        throw ServerCommonException.invalidArgument("refreshToken");
      }
      apiProxy = getApiProxy(refreshToken);
    } else {
      apiProxy = getApiProxy();
    }
    return apiProxy.post(uri, signInRequest, responseClass);
  }

  @Override
  public String signUp(DeliveryMethod deliveryMethod, String loginId, User user) {
    return signUp(deliveryMethod, loginId, user, null);
  }

  @Override
  public String signUp(DeliveryMethod deliveryMethod, String loginId, User user, SignUpOptions signUpOptions)
      throws DescopeException {
    if (user == null) {
      user = new User();
    }
    verifyDeliveryMethod(deliveryMethod, loginId, user);
    SignUpRequest signUpRequest = newSignUpRequest(deliveryMethod, loginId, user, signUpOptions, null);
    Class<? extends Masked> maskedClass = getMaskedValue(deliveryMethod);
    URI otpSignUpURL = composeSignUpURI(deliveryMethod);
    ApiProxy apiProxy = getApiProxy();
    Masked masked = apiProxy.post(otpSignUpURL, signUpRequest, maskedClass);
    return masked.getMasked();
  }

  @Override
  public OTPOperationResponse signUp(DeliveryMethod deliveryMethod, String loginId, User user,
      SignUpOptions signUpOptions, OTPSignUpOptions otpSignUpOptions) throws DescopeException {
    verifyLoginIdAndMethod(deliveryMethod, loginId);
    if (user == null) {
      user = new User();
    }
    verifyDeliveryMethod(deliveryMethod, loginId, user);
    SignUpRequest signUpRequest = newSignUpRequest(deliveryMethod, loginId, user, signUpOptions, otpSignUpOptions);
    if (WHATSAPP.equals(deliveryMethod)) {
      // The API reads the WhatsApp number from phone
      signUpRequest.setPhone(signUpRequest.getWhatsApp());
      signUpRequest.setWhatsApp(null);
    }
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(composeSignUpURI(deliveryMethod), signUpRequest, OTPOperationResponse.class);
  }

  @Override
  public String signUpOrIn(DeliveryMethod deliveryMethod, String loginId) throws DescopeException {

    if (StringUtils.isBlank(loginId)) {
      throw ServerCommonException.invalidArgument("Login ID");
    }

    Class<? extends Masked> maskedClass = getMaskedValue(deliveryMethod);
    URI otpSignUpOrInURL = composeSignUpOrInURL(deliveryMethod);
    SignInRequest signInRequest = new SignInRequest(loginId, null);
    ApiProxy apiProxy = getApiProxy();
    Masked masked = apiProxy.post(otpSignUpOrInURL, signInRequest, maskedClass);
    return masked.getMasked();
  }

  @Override
  public OTPOperationResponse signUpOrIn(DeliveryMethod deliveryMethod, String loginId, LoginOptions loginOptions,
      String refreshToken, OTPSignInOptions signInOptions) throws DescopeException {
    verifyLoginIdAndMethod(deliveryMethod, loginId);
    return sendSignIn(composeSignUpOrInURL(deliveryMethod), loginId, loginOptions, refreshToken, signInOptions,
        OTPOperationResponse.class);
  }

  private static void verifyLoginIdAndMethod(DeliveryMethod deliveryMethod, String loginId) {
    if (StringUtils.isBlank(loginId)) {
      throw ServerCommonException.invalidArgument("Login ID");
    }
    if (deliveryMethod == null) {
      throw ServerCommonException.invalidArgument("Method");
    }
  }

  @Override
  public AuthenticationInfo verifyCode(DeliveryMethod deliveryMethod, String loginId, String code)
      throws DescopeException {
    if (StringUtils.isBlank(loginId)) {
      throw ServerCommonException.invalidArgument("Login ID");
    }
    if (deliveryMethod == null) {
      if (PHONE_PATTERN.matcher(loginId).matches()) {
        deliveryMethod = SMS;
      } else if (EMAIL_PATTERN.matcher(loginId).matches()) {
        deliveryMethod = EMAIL;
      }
    }
    if (deliveryMethod == null) {
      throw ServerCommonException.invalidArgument("Method");
    }
    AuthenticationVerifyRequestBody authenticationVerifyRequestBody =
        new AuthenticationVerifyRequestBody(loginId, code, null);
    URI otpVerifyCode = composeVerifyCodeURL(deliveryMethod);
    ApiProxy apiProxy = getApiProxy();
    JWTResponse jwtResponse =
        apiProxy.post(otpVerifyCode, authenticationVerifyRequestBody, JWTResponse.class);

    AuthenticationInfo authenticationInfo = getAuthenticationInfo(jwtResponse);
    authenticationInfo.setSessionExpiration(jwtResponse.getSessionExpiration());
    authenticationInfo.setExternalToken(jwtResponse.getExternalToken());
    authenticationInfo.setClaims(jwtResponse.getClaims());
    authenticationInfo.setTenantSSOID(jwtResponse.getTenantSSOID());
    authenticationInfo.setTrustedDeviceJwt(jwtResponse.getTrustedDeviceJwt());
    authenticationInfo.setNextRefreshSeconds(jwtResponse.getNextRefreshSeconds());
    authenticationInfo.setCookieName(jwtResponse.getCookieName());
    authenticationInfo.setSessionCookieName(jwtResponse.getSessionCookieName());
    authenticationInfo.setSessionCookieDomain(jwtResponse.getSessionCookieDomain());
    authenticationInfo.setKnownDeviceJwt(jwtResponse.getKnownDeviceJwt());
    authenticationInfo.setExternalPasskey(jwtResponse.getExternalPasskey());
    return authenticationInfo;
  }

  @Override
  public String updateUserEmail(String loginId, String email, String refreshToken, UpdateOptions updateOptions)
      throws DescopeException {
    return updateUserEmail(loginId, email, refreshToken, updateOptions, null);
  }

  @Override
  public String updateUserEmail(String loginId, String email, String refreshToken, UpdateOptions updateOptions,
      Map<String, String> templateOptions) throws DescopeException {
    Masked masked = sendUpdateUserEmail(loginId, email, refreshToken, updateOptions, templateOptions, null,
        getMaskedValue(EMAIL));
    return masked.getMasked();
  }

  @Override
  public OTPOperationResponse updateUserEmail(String loginId, String email, String refreshToken,
      UpdateOptions updateOptions, Map<String, String> templateOptions, OTPUpdateOptions otpUpdateOptions)
      throws DescopeException {
    return sendUpdateUserEmail(loginId, email, refreshToken, updateOptions, templateOptions, otpUpdateOptions,
        OTPOperationResponse.class);
  }

  private <T> T sendUpdateUserEmail(String loginId, String email, String refreshToken, UpdateOptions updateOptions,
      Map<String, String> templateOptions, OTPUpdateOptions otpUpdateOptions, Class<T> responseClass) {
    if (StringUtils.isBlank(loginId)) {
      throw ServerCommonException.invalidArgument("Login ID");
    }
    if (StringUtils.isBlank(email) || !EMAIL_PATTERN.matcher(email).matches()) {
      throw ServerCommonException.invalidArgument("Email");
    }
    if (StringUtils.isBlank(refreshToken)) {
      throw ServerCommonException.invalidArgument("Refresh Token");
    }
    URI otpUpdateUserEmail = composeUpdateUserEmailOTP();
    if (updateOptions == null) {
      updateOptions = new UpdateOptions();
    }
    if (otpUpdateOptions == null) {
      otpUpdateOptions = new OTPUpdateOptions();
    }
    UpdateEmailRequestBody updateEmailRequest = UpdateEmailRequestBody
        .builder()
        .email(email)
        .loginId(loginId)
        .addToLoginIds(updateOptions.isAddToLoginIds())
        .onMergeUseExisting(updateOptions.isOnMergeUseExisting())
        .templateOptions(templateOptions)
        .providerId(otpUpdateOptions.getProviderId())
        .templateId(otpUpdateOptions.getTemplateId())
        .locale(otpUpdateOptions.getLocale())
        .failOnConflict(otpUpdateOptions.getFailOnConflict())
        .mfa(otpUpdateOptions.getMfa())
        .build();
    ApiProxy apiProxy = getApiProxy(refreshToken);
    return apiProxy.post(otpUpdateUserEmail, updateEmailRequest, responseClass);
  }

  @Override
  public String updateUserPhone(DeliveryMethod deliveryMethod, String loginId, String phone, String refreshToken,
      UpdateOptions updateOptions) throws DescopeException {
    return updateUserPhone(deliveryMethod, loginId, phone, refreshToken, updateOptions, null);
  }

  @Override
  public String updateUserPhone(DeliveryMethod deliveryMethod, String loginId, String phone, String refreshToken,
      UpdateOptions updateOptions, Map<String, String> templateOptions) throws DescopeException {
    Masked masked = sendUpdateUserPhone(deliveryMethod, loginId, phone, refreshToken, updateOptions,
        templateOptions, null, getMaskedValue(SMS));
    return masked.getMasked();
  }

  @Override
  public OTPOperationResponse updateUserPhone(DeliveryMethod deliveryMethod, String loginId, String phone,
      String refreshToken, UpdateOptions updateOptions, Map<String, String> templateOptions,
      OTPUpdateOptions otpUpdateOptions) throws DescopeException {
    return sendUpdateUserPhone(deliveryMethod, loginId, phone, refreshToken, updateOptions, templateOptions,
        otpUpdateOptions, OTPOperationResponse.class);
  }

  private <T> T sendUpdateUserPhone(DeliveryMethod deliveryMethod, String loginId, String phone, String refreshToken,
      UpdateOptions updateOptions, Map<String, String> templateOptions, OTPUpdateOptions otpUpdateOptions,
      Class<T> responseClass) {
    if (StringUtils.isBlank(loginId)) {
      throw ServerCommonException.invalidArgument("Login ID");
    }
    if (StringUtils.isBlank(phone) || !PHONE_PATTERN.matcher(phone).matches()) {
      throw ServerCommonException.invalidArgument("Phone");
    }
    if (deliveryMethod != DeliveryMethod.WHATSAPP && deliveryMethod != DeliveryMethod.SMS
        && deliveryMethod != DeliveryMethod.VOICE && deliveryMethod != DeliveryMethod.IM) {
      throw ServerCommonException.invalidArgument("Method");
    }
    if (StringUtils.isBlank(refreshToken)) {
      throw ServerCommonException.invalidArgument("Refresh Token");
    }
    URI otpUpdateUserPhone = composeUpdateUserPhoneOTP(deliveryMethod);
    if (updateOptions == null) {
      updateOptions = new UpdateOptions();
    }
    if (otpUpdateOptions == null) {
      otpUpdateOptions = new OTPUpdateOptions();
    }
    UpdatePhoneRequestBody updatePhoneRequestBody = UpdatePhoneRequestBody
        .builder()
        .phone(phone)
        .loginId(loginId)
        .addToLoginIds(updateOptions.isAddToLoginIds())
        .onMergeUseExisting(updateOptions.isOnMergeUseExisting())
        .templateOptions(templateOptions)
        .providerId(otpUpdateOptions.getProviderId())
        .templateId(otpUpdateOptions.getTemplateId())
        .locale(otpUpdateOptions.getLocale())
        .failOnConflict(otpUpdateOptions.getFailOnConflict())
        .mfa(otpUpdateOptions.getMfa())
        .build();
    ApiProxy apiProxy = getApiProxy(refreshToken);
    return apiProxy.post(otpUpdateUserPhone, updatePhoneRequestBody, responseClass);
  }

  private URI composeUpdateUserPhoneOTP(DeliveryMethod deliveryMethod) {
    return composeURI(OTP_UPDATE_PHONE_LINK, deliveryMethod.getValue());
  }

  private URI composeUpdateUserEmailOTP() {
    return getUri(OTP_UPDATE_EMAIL_LINK);
  }

  private URI composeVerifyCodeURL(DeliveryMethod deliveryMethod) {
    return composeURI(VERIFY_OTP_LINK, deliveryMethod.getValue());
  }

  private URI composeSignUpOrInURL(DeliveryMethod deliveryMethod) {
    return composeURI(SIGN_UP_OR_IN_OTP_LINK, deliveryMethod.getValue());
  }

  private SignUpRequest newSignUpRequest(DeliveryMethod deliveryMethod, String loginId, User user,
      SignUpOptions signUpOptions, OTPSignUpOptions otpSignUpOptions) {
    SignUpRequest signUpRequest;
    if (SMS.equals(deliveryMethod) || VOICE.equals(deliveryMethod) || IM.equals(deliveryMethod)) {
      signUpRequest = SignUpRequest.builder().phone(user.getPhone()).build();
    } else if (WHATSAPP.equals(deliveryMethod)) {
      signUpRequest = SignUpRequest.builder().whatsApp(user.getPhone()).build();
    } else {
      signUpRequest = SignUpRequest.builder().email(user.getEmail()).build();
    }
    signUpRequest.setLoginId(loginId);
    signUpRequest.setUser(user);
    if (signUpOptions != null) {
      signUpRequest.setLoginOptions(signUpOptions);
    }
    if (otpSignUpOptions != null) {
      signUpRequest.setProviderId(otpSignUpOptions.getProviderId());
      signUpRequest.setTemplateId(otpSignUpOptions.getTemplateId());
    }
    return signUpRequest;
  }

  private URI composeSignUpURI(DeliveryMethod deliveryMethod) {
    return composeURI(SIGN_UP_OTP_LINK, deliveryMethod.getValue());
  }

  private URI composeSignInURL(DeliveryMethod deliveryMethod) {
    return composeURI(SIGN_IN_OTP_LINK, deliveryMethod.getValue());
  }
}
