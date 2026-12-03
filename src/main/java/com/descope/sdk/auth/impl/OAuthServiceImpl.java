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
import com.descope.model.client.Client;
import com.descope.model.magiclink.LoginOptions;
import com.descope.proxy.ApiProxy;
import com.descope.sdk.auth.OAuthService;
import com.descope.utils.JwtUtils;
import java.net.URI;
import java.net.URLEncoder;
import java.util.List;
import java.util.Map;
import lombok.SneakyThrows;
import org.apache.commons.lang3.StringUtils;

class OAuthServiceImpl extends AuthenticationServiceImpl implements OAuthService {
  OAuthServiceImpl(Client client) {
    super(client);
  }

  protected String startWithUrl(String url, String provider, String redirectURL, LoginOptions loginOptions,
      Map<String, String> authParams) throws DescopeException {
    return startWithUrl(url, provider, redirectURL, loginOptions, authParams, null, null, null);
  }

  private String startWithUrl(String url, String provider, String redirectURL, LoginOptions loginOptions,
      Map<String, String> authParams, List<OAuthPrompt> prompt, String loginHint, String initiatedEmail)
      throws DescopeException {
    Map<String, String> params = mapOf("provider", provider);
    if (StringUtils.isNotBlank(redirectURL)) {
      params.put("redirectURL", redirectURL);
    }
    putHintParams(params, loginHint, initiatedEmail);
    URI oauthURL = withPrompt(getQueryParamUri(url, params), prompt);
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
      List<OAuthPrompt> prompt, String loginHint, String initiatedEmail) throws DescopeException {
    return startWithUrl(COMPOSE_OAUTH_LINK, provider, redirectURL, loginOptions, authParams, prompt, loginHint,
        initiatedEmail);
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
      Map<String, String> authParams, List<OAuthPrompt> prompt, String loginHint, String initiatedEmail)
      throws DescopeException {
    return startWithUrl(COMPOSE_OAUTH_LINK_SIGN_IN, provider, redirectURL, loginOptions, authParams, prompt,
        loginHint, initiatedEmail);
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
      Map<String, String> authParams, List<OAuthPrompt> prompt, String loginHint, String initiatedEmail)
      throws DescopeException {
    return startWithUrl(COMPOSE_OAUTH_LINK_SIGN_UP, provider, redirectURL, loginOptions, authParams, prompt,
        loginHint, initiatedEmail);
  }

  @Override
  public String updateUser(String provider, String redirectURL, String refreshToken, boolean allowAllMerge,
      LoginOptions loginOptions) throws DescopeException {
    return updateUser(provider, redirectURL, refreshToken, allowAllMerge, loginOptions, null, null, null);
  }

  @Override
  public String updateUser(String provider, String redirectURL, String refreshToken, boolean allowAllMerge,
      LoginOptions loginOptions, List<OAuthPrompt> prompt, String loginHint, String initiatedEmail)
      throws DescopeException {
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
    putHintParams(params, loginHint, initiatedEmail);
    URI oauthURL = withPrompt(getQueryParamUri(COMPOSE_OAUTH_LINK_UPDATE, params), prompt);
    OAuthResponse res = getApiProxy(refreshToken).post(oauthURL, loginOptions, OAuthResponse.class);
    return res.getUrl();
  }

  private static void putHintParams(Map<String, String> params, String loginHint, String initiatedEmail) {
    if (StringUtils.isNotBlank(loginHint)) {
      params.put("loginHint", loginHint);
    }
    if (StringUtils.isNotBlank(initiatedEmail)) {
      params.put("initiatedEmail", initiatedEmail);
    }
  }

  // prompt is an array: one query param per value
  @SneakyThrows
  private static URI withPrompt(URI uri, List<OAuthPrompt> prompt) {
    if (prompt == null) {
      return uri;
    }
    StringBuilder sb = new StringBuilder(uri.toString());
    for (OAuthPrompt p : prompt) {
      if (p != null && StringUtils.isNotBlank(p.getValue())) {
        sb.append(sb.indexOf("?") < 0 ? '?' : '&');
        sb.append("prompt=").append(URLEncoder.encode(p.getValue(), "UTF-8"));
      }
    }
    return new URI(sb.toString());
  }

  @Override
  public AuthenticationInfo exchangeToken(String code) throws DescopeException {
    return exchangeToken(code, composeOAuthExchangeTokenURL());
  }

  private URI composeOAuthExchangeTokenURL() {
    return getUri(EXCHANGE_OAUTH_LINK);
  }
}
