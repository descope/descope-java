package com.descope.sdk.mgmt.impl;

import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_AUTH_ACCESS_REORDER_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_AUTH_ACCESS_RULES_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_AUTH_ACCESS_RULE_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_AUTH_ACCESS_SETTINGS_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_AUTH_ACCESS_TENANT_REORDER_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_AUTH_ACCESS_TENANT_RULES_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_AUTH_ACCESS_TENANT_RULE_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_AUTH_ACCESS_TENANT_SETTINGS_LINK;
import static com.descope.utils.CollectionUtils.mapOf;

import com.descope.exception.DescopeException;
import com.descope.exception.ServerCommonException;
import com.descope.model.authaccess.AuthAccessRule;
import com.descope.model.authaccess.AuthAccessRules;
import com.descope.model.authaccess.AuthAccessSettings;
import com.descope.model.client.Client;
import com.descope.proxy.ApiProxy;
import com.descope.sdk.mgmt.AuthAccessService;
import java.net.URLEncoder;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.SneakyThrows;
import org.apache.commons.lang3.StringUtils;

class AuthAccessServiceImpl extends ManagementsBase implements AuthAccessService {

  AuthAccessServiceImpl(Client client) {
    super(client);
  }

  @Override
  public AuthAccessRule loadRule(String id) throws DescopeException {
    return loadRuleAt(MANAGEMENT_AUTH_ACCESS_RULE_LINK, id);
  }

  @Override
  public AuthAccessRule loadTenantRule(String tenantId, String id) throws DescopeException {
    return loadRuleAt(tenantPath(MANAGEMENT_AUTH_ACCESS_TENANT_RULE_LINK, tenantId), id);
  }

  @Override
  public List<AuthAccessRule> loadAllRules() throws DescopeException {
    return loadAllRulesAt(MANAGEMENT_AUTH_ACCESS_RULES_LINK);
  }

  @Override
  public List<AuthAccessRule> loadAllTenantRules(String tenantId) throws DescopeException {
    return loadAllRulesAt(tenantPath(MANAGEMENT_AUTH_ACCESS_TENANT_RULES_LINK, tenantId));
  }

  @Override
  public AuthAccessRule createRule(AuthAccessRule rule) throws DescopeException {
    return createRuleAt(MANAGEMENT_AUTH_ACCESS_RULE_LINK, rule);
  }

  @Override
  public AuthAccessRule createTenantRule(String tenantId, AuthAccessRule rule) throws DescopeException {
    return createRuleAt(tenantPath(MANAGEMENT_AUTH_ACCESS_TENANT_RULE_LINK, tenantId), rule);
  }

  @Override
  public AuthAccessRule updateRule(AuthAccessRule rule) throws DescopeException {
    return updateRuleAt(MANAGEMENT_AUTH_ACCESS_RULE_LINK, rule);
  }

  @Override
  public AuthAccessRule updateTenantRule(String tenantId, AuthAccessRule rule) throws DescopeException {
    return updateRuleAt(tenantPath(MANAGEMENT_AUTH_ACCESS_TENANT_RULE_LINK, tenantId), rule);
  }

  @Override
  public void deleteRule(String id) throws DescopeException {
    deleteRuleAt(MANAGEMENT_AUTH_ACCESS_RULE_LINK, id);
  }

  @Override
  public void deleteTenantRule(String tenantId, String id) throws DescopeException {
    deleteRuleAt(tenantPath(MANAGEMENT_AUTH_ACCESS_TENANT_RULE_LINK, tenantId), id);
  }

  @Override
  public List<AuthAccessRule> reorderRule(String id, int position) throws DescopeException {
    return reorderRuleAt(MANAGEMENT_AUTH_ACCESS_REORDER_LINK, null, id, position);
  }

  @Override
  public List<AuthAccessRule> reorderTenantRule(String tenantId, String id, int position)
      throws DescopeException {
    return reorderRuleAt(tenantPath(MANAGEMENT_AUTH_ACCESS_TENANT_REORDER_LINK, tenantId), tenantId, id, position);
  }

  @Override
  public AuthAccessSettings loadSettings() throws DescopeException {
    return getApiProxy().get(getUri(MANAGEMENT_AUTH_ACCESS_SETTINGS_LINK), AuthAccessSettings.class);
  }

  @Override
  public AuthAccessSettings loadTenantSettings(String tenantId) throws DescopeException {
    String path = tenantPath(MANAGEMENT_AUTH_ACCESS_TENANT_SETTINGS_LINK, tenantId);
    return getApiProxy().get(getUri(path), AuthAccessSettings.class);
  }

  @Override
  public AuthAccessSettings configureSettings(AuthAccessSettings settings) throws DescopeException {
    return configureSettingsAt(MANAGEMENT_AUTH_ACCESS_SETTINGS_LINK, settings);
  }

  @Override
  public AuthAccessSettings configureTenantSettings(String tenantId, AuthAccessSettings settings)
      throws DescopeException {
    return configureSettingsAt(tenantPath(MANAGEMENT_AUTH_ACCESS_TENANT_SETTINGS_LINK, tenantId), settings);
  }

  private AuthAccessRule loadRuleAt(String path, String id) {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.get(getQueryParamUri(path, mapOf("id", id)), AuthAccessRule.class);
  }

  private List<AuthAccessRule> loadAllRulesAt(String path) {
    ApiProxy apiProxy = getApiProxy();
    return rules(apiProxy.get(getUri(path), AuthAccessRules.class));
  }

  private AuthAccessRule createRuleAt(String path, AuthAccessRule rule) {
    if (rule == null) {
      throw ServerCommonException.invalidArgument("rule");
    }
    if (rule.getEffect() == null) {
      throw ServerCommonException.invalidArgument("effect");
    }
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(path), rule, AuthAccessRule.class);
  }

  private AuthAccessRule updateRuleAt(String path, AuthAccessRule rule) {
    if (rule == null) {
      throw ServerCommonException.invalidArgument("rule");
    }
    if (StringUtils.isBlank(rule.getId())) {
      throw ServerCommonException.invalidArgument("id");
    }
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.put(getUri(path), rule, AuthAccessRule.class);
  }

  private void deleteRuleAt(String path, String id) {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }
    ApiProxy apiProxy = getApiProxy();
    apiProxy.delete(getQueryParamUri(path, mapOf("id", id)), null, Void.class);
  }

  private List<AuthAccessRule> reorderRuleAt(String path, String tenantId, String id, int position) {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }
    Map<String, Object> request = new HashMap<>();
    if (tenantId != null) {
      request.put("tenantId", tenantId);
    }
    request.put("id", id);
    request.put("position", position);
    ApiProxy apiProxy = getApiProxy();
    return rules(apiProxy.post(getUri(path), request, AuthAccessRules.class));
  }

  private AuthAccessSettings configureSettingsAt(String path, AuthAccessSettings settings) {
    if (settings == null) {
      throw ServerCommonException.invalidArgument("settings");
    }
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(path), settings, AuthAccessSettings.class);
  }

  private static List<AuthAccessRule> rules(AuthAccessRules res) {
    return res == null || res.getRules() == null ? Collections.emptyList() : res.getRules();
  }

  @SneakyThrows
  private static String tenantPath(String prefix, String tenantId) {
    if (StringUtils.isBlank(tenantId)) {
      throw ServerCommonException.invalidArgument("tenantId");
    }
    return prefix + URLEncoder.encode(tenantId, "UTF-8").replace("+", "%20");
  }
}
