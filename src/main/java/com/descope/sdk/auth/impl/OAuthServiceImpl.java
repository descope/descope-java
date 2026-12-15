package com.descope.sdk.auth.impl;

import static com.descope.literals.Routes.AuthEndPoints.COMPOSE_OAUTH_LINK;
import static com.descope.literals.Routes.AuthEndPoints.COMPOSE_OAUTH_LINK_SIGN_IN;
import static com.descope.literals.Routes.AuthEndPoints.COMPOSE_OAUTH_LINK_SIGN_UP;
import static com.descope.literals.Routes.AuthEndPoints.COMPOSE_OAUTH_LINK_UPDATE_USER;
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
import java.util.Collections;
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
    return startWithUrl(url, provider, redirectURL, loginOptions, loginOptions, authParams, null, null, null);
  }

  private String startWithUrl(String url, String provider, String redirectURL, LoginOptions loginOptions,
      Object body, Map<String, String> authParams, List<OAuthPrompt> prompt, String loginHint,
      String initiatedEmail) throws DescopeException {
    Map<String, String> params = mapOf("provider", provider);
    if (StringUtils.isNotBlank(redirectURL)) {
      params.put("redirectURL", redirectURL);
    }
    URI oauthURL = composeAuthorizeURI(url, params, prompt, loginHint, initiatedEmail);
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
    OAuthResponse res = apiProxy.post(oauthURL, body, OAuthResponse.class);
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
    validateProvider(provider);
    return startWithUrl(COMPOSE_OAUTH_LINK, provider, redirectURL, loginOptions, bodyOf(loginOptions), authParams,
        prompt, loginHint, initiatedEmail);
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
    validateProvider(provider);
    return startWithUrl(COMPOSE_OAUTH_LINK_SIGN_IN, provider, redirectURL, loginOptions, bodyOf(loginOptions),
        authParams, prompt, loginHint, initiatedEmail);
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
    validateProvider(provider);
    return startWithUrl(COMPOSE_OAUTH_LINK_SIGN_UP, provider, redirectURL, loginOptions, bodyOf(loginOptions),
        authParams, prompt, loginHint, initiatedEmail);
  }

  @Override
  public String updateUser(String provider, String redirectURL, String refreshToken, boolean allowAllMerge,
      LoginOptions loginOptions) throws DescopeException {
    return updateUser(provider, redirectURL, refreshToken, allowAllMerge, loginOptions, null, null, null, null);
  }

  @Override
  public String updateUser(String provider, String redirectURL, String refreshToken, boolean allowAllMerge,
      LoginOptions loginOptions, Map<String, String> authParams, List<OAuthPrompt> prompt, String loginHint,
      String initiatedEmail) throws DescopeException {
    validateProvider(provider);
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
    URI oauthURL = composeAuthorizeURI(COMPOSE_OAUTH_LINK_UPDATE_USER, params, prompt, loginHint, initiatedEmail);
    OAuthResponse res = getApiProxy(refreshToken).post(oauthURL, bodyOf(loginOptions), OAuthResponse.class);
    return appendQueryParams(res.getUrl(), authParams);
  }

  private static void validateProvider(String provider) {
    if (StringUtils.isBlank(provider)) {
      throw ServerCommonException.invalidArgument("provider");
    }
  }

  // The body is required, so send {} without login options
  private static Object bodyOf(LoginOptions loginOptions) {
    return loginOptions != null ? loginOptions : Collections.emptyMap();
  }

  // Prompt repeats as one query param per value
  @SneakyThrows
  private URI composeAuthorizeURI(String url, Map<String, String> params, List<OAuthPrompt> prompt,
      String loginHint, String initiatedEmail) {
    if (StringUtils.isNotBlank(loginHint)) {
      params.put("loginHint", loginHint);
    }
    if (StringUtils.isNotBlank(initiatedEmail)) {
      params.put("initiatedEmail", initiatedEmail);
    }
    URI uri = getQueryParamUri(url, params);
    if (prompt == null || prompt.isEmpty()) {
      return uri;
    }
    StringBuilder sb = new StringBuilder(uri.toString());
    for (OAuthPrompt p : prompt) {
      if (p != null) {
        sb.append("&prompt=").append(URLEncoder.encode(p.getValue(), "UTF-8"));
      }
    }
    return URI.create(sb.toString());
  }

  @Override
  public AuthenticationInfo exchangeToken(String code) throws DescopeException {
    return exchangeToken(code, composeOAuthExchangeTokenURL());
  }

  private URI composeOAuthExchangeTokenURL() {
    return getUri(EXCHANGE_OAUTH_LINK);
  }
}
