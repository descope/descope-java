package com.descope.sdk.auth.impl;

import static com.descope.literals.Routes.AuthEndPoints.COMPOSE_SAML_START_LINK;
import static com.descope.literals.Routes.AuthEndPoints.EXCHANGE_SAML_LINK;
import static com.descope.utils.CollectionUtils.mapOf;

import com.descope.enums.SAMLPrompt;
import com.descope.exception.DescopeException;
import com.descope.exception.ServerCommonException;
import com.descope.model.auth.AuthenticationInfo;
import com.descope.model.auth.SAMLResponse;
import com.descope.model.client.Client;
import com.descope.model.magiclink.LoginOptions;
import com.descope.proxy.ApiProxy;
import com.descope.sdk.auth.SAMLService;
import com.descope.utils.JwtUtils;
import java.net.URI;
import java.net.URLEncoder;
import java.util.List;
import java.util.Map;
import lombok.SneakyThrows;
import org.apache.commons.lang3.StringUtils;

class SAMLServiceImpl extends AuthenticationServiceImpl implements SAMLService {

  SAMLServiceImpl(Client client) {
    super(client);
  }

  @Override
  public String start(String tenant, String returnURL, LoginOptions loginOptions)
      throws DescopeException {
    Map<String, String> params = mapOf("tenant", tenant);
    if (StringUtils.isNotBlank(returnURL)) {
      params.put("redirectURL", returnURL);
    }
    URI samlStartURL = getQueryParamUri(COMPOSE_SAML_START_LINK, params);
    ApiProxy apiProxy = getApiProxy();
    SAMLResponse response = apiProxy.post(samlStartURL, loginOptions, SAMLResponse.class);
    return response.getUrl();
  }

  @Override
  public String start(String tenant, String returnURL, LoginOptions loginOptions, List<SAMLPrompt> prompt,
      boolean forceAuthn, String loginHint, String initiatedEmail) throws DescopeException {
    Map<String, String> params = mapOf("tenant", tenant);
    if (StringUtils.isNotBlank(returnURL)) {
      params.put("redirectURL", returnURL);
    }
    if (forceAuthn) {
      params.put("forceAuthn", "true");
    }
    if (StringUtils.isNotBlank(loginHint)) {
      params.put("loginHint", loginHint);
    }
    if (StringUtils.isNotBlank(initiatedEmail)) {
      params.put("initiatedEmail", initiatedEmail);
    }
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
    URI samlStartURL = appendPrompt(getQueryParamUri(COMPOSE_SAML_START_LINK, params), prompt);
    SAMLResponse response = apiProxy.post(samlStartURL, loginOptions, SAMLResponse.class);
    return response.getUrl();
  }

  // Repeats prompt once per value
  @SneakyThrows
  private static URI appendPrompt(URI uri, List<SAMLPrompt> prompt) {
    if (prompt == null || prompt.isEmpty()) {
      return uri;
    }
    StringBuilder sb = new StringBuilder(uri.toString());
    char sep = uri.getRawQuery() == null ? '?' : '&';
    for (SAMLPrompt p : prompt) {
      if (p == null) {
        continue;
      }
      sb.append(sep).append("prompt=").append(URLEncoder.encode(p.getValue(), "UTF-8"));
      sep = '&';
    }
    return URI.create(sb.toString());
  }

  @Override
  public AuthenticationInfo exchangeToken(String code) throws DescopeException {
    return exchangeToken(code, composeOAuthExchangeTokenURL());
  }

  private URI composeOAuthExchangeTokenURL() {
    return getUri(EXCHANGE_SAML_LINK);
  }
}
