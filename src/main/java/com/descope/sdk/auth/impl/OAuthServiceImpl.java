package com.descope.sdk.auth.impl;

import static com.descope.literals.Routes.AuthEndPoints.COMPOSE_OAUTH_LINK;
import static com.descope.literals.Routes.AuthEndPoints.COMPOSE_OAUTH_LINK_SIGN_IN;
import static com.descope.literals.Routes.AuthEndPoints.COMPOSE_OAUTH_LINK_SIGN_UP;
import static com.descope.literals.Routes.AuthEndPoints.COMPOSE_OAUTH_LINK_UPDATE;
import static com.descope.literals.Routes.AuthEndPoints.EXCHANGE_OAUTH_LINK;
import static com.descope.utils.CollectionUtils.mapOf;

import com.descope.enums.OAuthPrompt;
import com.descope.exception.DescopeException;
import com.descope.exception.ServerCommonException;
import com.descope.model.auth.AuthenticationInfo;
import com.descope.model.auth.OAuthResponse;
import com.descope.model.auth.OAuthStartOptions;
import com.descope.model.client.Client;
import com.descope.model.magiclink.LoginOptions;
import com.descope.proxy.ApiProxy;
import com.descope.sdk.auth.OAuthService;
import com.descope.utils.JwtUtils;
import java.net.URI;
import java.net.URLEncoder;
import java.util.Map;
import lombok.SneakyThrows;
import org.apache.commons.lang3.StringUtils;

class OAuthServiceImpl extends AuthenticationServiceImpl implements OAuthService {
  OAuthServiceImpl(Client client) {
    super(client);
  }

  protected String startWithUrl(String url, String provider, String redirectURL, LoginOptions loginOptions,
      Map<String, String> authParams) throws DescopeException {
    return startWithUrl(url, provider, redirectURL, loginOptions, authParams, null);
  }

  private String startWithUrl(String url, String provider, String redirectURL, LoginOptions loginOptions,
      Map<String, String> authParams, OAuthStartOptions startOptions) throws DescopeException {
    Map<String, String> params = mapOf("provider", provider);
    if (StringUtils.isNotBlank(redirectURL)) {
      params.put("redirectURL", redirectURL);
    }
    URI oauthURL = getStartUri(url, params, startOptions);
    ApiProxy apiProxy;
    if (JwtUtils.isJWTRequired(loginOptions)) {
      // Step-up and MFA need the user's refresh JWT as the bearer
      if (StringUtils.isBlank(loginOptions.getJwt())) {
        throw ServerCommonException.invalidArgument("refreshToken");
      }
      apiProxy = getApiProxy(loginOptions.getJwt());
    } else {
      apiProxy = getApiProxy();
    }
    OAuthResponse res = apiProxy.post(oauthURL, loginOptions, OAuthResponse.class);
    url = res.getUrl();
    String resUrl = appendQueryParams(url, authParams);
    return resUrl;
  }

  @Override
  public String start(String provider, String redirectURL, LoginOptions loginOptions) throws DescopeException {
    return startWithUrl(COMPOSE_OAUTH_LINK, provider, redirectURL, loginOptions, null);
  }

  @Override
  public String start(String provider, String redirectURL, LoginOptions loginOptions, Map<String, String> authParams)
      throws DescopeException {
    return startWithUrl(COMPOSE_OAUTH_LINK, provider, redirectURL, loginOptions, authParams);
  }

  @Override
  public String start(String provider, String redirectURL, LoginOptions loginOptions, Map<String, String> authParams,
      OAuthStartOptions startOptions) throws DescopeException {
    return startWithUrl(COMPOSE_OAUTH_LINK, provider, redirectURL, loginOptions, authParams, startOptions);
  }

  @Override
  public String startSignIn(String provider, String redirectURL, LoginOptions loginOptions) throws DescopeException {
    return startWithUrl(COMPOSE_OAUTH_LINK_SIGN_IN, provider, redirectURL, loginOptions, null);
  }

  @Override
  public String startSignIn(String provider, String redirectURL, LoginOptions loginOptions,
      Map<String, String> authParams) throws DescopeException {
    return startWithUrl(COMPOSE_OAUTH_LINK_SIGN_IN, provider, redirectURL, loginOptions, authParams);
  }

  @Override
  public String startSignIn(String provider, String redirectURL, LoginOptions loginOptions,
      Map<String, String> authParams, OAuthStartOptions startOptions) throws DescopeException {
    return startWithUrl(COMPOSE_OAUTH_LINK_SIGN_IN, provider, redirectURL, loginOptions, authParams, startOptions);
  }

  @Override
  public String startSignUp(String provider, String redirectURL, LoginOptions loginOptions) throws DescopeException {
    return startWithUrl(COMPOSE_OAUTH_LINK_SIGN_UP, provider, redirectURL, loginOptions, null);
  }

  @Override
  public String startSignUp(String provider, String redirectURL, LoginOptions loginOptions,
      Map<String, String> authParams) throws DescopeException {
    return startWithUrl(COMPOSE_OAUTH_LINK_SIGN_UP, provider, redirectURL, loginOptions, authParams);
  }

  @Override
  public String startSignUp(String provider, String redirectURL, LoginOptions loginOptions,
      Map<String, String> authParams, OAuthStartOptions startOptions) throws DescopeException {
    return startWithUrl(COMPOSE_OAUTH_LINK_SIGN_UP, provider, redirectURL, loginOptions, authParams, startOptions);
  }

  @Override
  public String updateUser(String provider, String redirectURL, String refreshToken, LoginOptions loginOptions,
      boolean allowAllMerge, OAuthStartOptions startOptions) throws DescopeException {
    if (StringUtils.isBlank(refreshToken)) {
      throw ServerCommonException.invalidArgument("refreshToken");
    }
    Map<String, String> params = mapOf("provider", provider);
    if (StringUtils.isNotBlank(redirectURL)) {
      params.put("redirectUrl", redirectURL);
    }
    if (allowAllMerge) {
      params.put("allowAllMerge", "true");
    }
    URI oauthURL = getStartUri(COMPOSE_OAUTH_LINK_UPDATE, params, startOptions);
    ApiProxy apiProxy = getApiProxy(refreshToken);
    LoginOptions body = loginOptions != null ? loginOptions : new LoginOptions();
    OAuthResponse res = apiProxy.post(oauthURL, body, OAuthResponse.class);
    return res.getUrl();
  }

  @Override
  public AuthenticationInfo exchangeToken(String code) throws DescopeException {
    return exchangeToken(code, composeOAuthExchangeTokenURL());
  }

  @SneakyThrows
  private URI getStartUri(String url, Map<String, String> params, OAuthStartOptions startOptions) {
    if (startOptions == null) {
      return getQueryParamUri(url, params);
    }
    if (StringUtils.isNotBlank(startOptions.getLoginHint())) {
      params.put("loginHint", startOptions.getLoginHint());
    }
    if (StringUtils.isNotBlank(startOptions.getInitiatedEmail())) {
      params.put("initiatedEmail", startOptions.getInitiatedEmail());
    }
    StringBuilder sb = new StringBuilder(getQueryParamUri(url, params).toString());
    if (startOptions.getPrompt() != null) {
      // Repeated as prompt=a&prompt=b
      for (OAuthPrompt prompt : startOptions.getPrompt()) {
        if (prompt != null) {
          sb.append(sb.indexOf("?") < 0 ? '?' : '&').append("prompt=")
              .append(URLEncoder.encode(prompt.getValue(), "UTF-8"));
        }
      }
    }
    return new URI(sb.toString());
  }

  private URI composeOAuthExchangeTokenURL() {
    return getUri(EXCHANGE_OAUTH_LINK);
  }
}
