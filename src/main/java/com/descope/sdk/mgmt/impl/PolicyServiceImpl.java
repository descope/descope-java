package com.descope.sdk.mgmt.impl;

import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_POLICY_RULE_CREATE_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_POLICY_RULE_DELETE_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_POLICY_RULE_LOAD_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_POLICY_RULE_REORDER_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_POLICY_RULE_SEARCH_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_POLICY_RULE_UPDATE_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_POLICY_SETTINGS_LOAD_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_POLICY_SETTINGS_UPDATE_LINK;
import static com.descope.utils.CollectionUtils.mapOf;

import com.descope.exception.DescopeException;
import com.descope.exception.ServerCommonException;
import com.descope.model.client.Client;
import com.descope.model.policy.PolicyRule;
import com.descope.model.policy.PolicyRuleCondition;
import com.descope.model.policy.PolicyRuleResponse;
import com.descope.model.policy.PolicyRuleSearchOptions;
import com.descope.model.policy.PolicyRuleSettings;
import com.descope.model.policy.PolicyRuleSettingsResponse;
import com.descope.model.policy.PolicyRulesResponse;
import com.descope.model.policy.RuleResourceTarget;
import com.descope.model.policy.SortField;
import com.descope.proxy.ApiProxy;
import com.descope.sdk.mgmt.PolicyService;
import java.util.Collections;
import java.util.List;
import org.apache.commons.lang3.StringUtils;

public class PolicyServiceImpl extends ManagementsBase implements PolicyService {

  PolicyServiceImpl(Client client) {
    super(client);
  }

  @Override
  public PolicyRule createPolicyRule(PolicyRule policyRule) throws DescopeException {
    validatePolicyRule(policyRule);
    ApiProxy apiProxy = getApiProxy();
    PolicyRuleResponse res = apiProxy.post(getUri(MANAGEMENT_POLICY_RULE_CREATE_LINK),
        mapOf("policyRule", policyRule), PolicyRuleResponse.class);
    return res == null ? null : res.getPolicyRule();
  }

  @Override
  public PolicyRule updatePolicyRule(PolicyRule policyRule) throws DescopeException {
    validatePolicyRule(policyRule);
    if (StringUtils.isBlank(policyRule.getId())) {
      throw ServerCommonException.invalidArgument("id");
    }
    ApiProxy apiProxy = getApiProxy();
    PolicyRuleResponse res = apiProxy.post(getUri(MANAGEMENT_POLICY_RULE_UPDATE_LINK),
        mapOf("policyRule", policyRule), PolicyRuleResponse.class);
    return res == null ? null : res.getPolicyRule();
  }

  @Override
  public void deletePolicyRule(String id) throws DescopeException {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }
    ApiProxy apiProxy = getApiProxy();
    apiProxy.post(getUri(MANAGEMENT_POLICY_RULE_DELETE_LINK), mapOf("id", id), Void.class);
  }

  @Override
  public PolicyRule loadPolicyRule(String id) throws DescopeException {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }
    ApiProxy apiProxy = getApiProxy();
    PolicyRuleResponse res =
        apiProxy.post(getUri(MANAGEMENT_POLICY_RULE_LOAD_LINK), mapOf("id", id), PolicyRuleResponse.class);
    return res == null ? null : res.getPolicyRule();
  }

  @Override
  public PolicyRulesResponse searchPolicyRules(PolicyRuleSearchOptions options) throws DescopeException {
    if (options != null && options.getSort() != null) {
      for (SortField sort : options.getSort()) {
        if (sort == null || StringUtils.isBlank(sort.getField())) {
          throw ServerCommonException.invalidArgument("field");
        }
      }
    }
    Object request = options == null ? Collections.emptyMap() : options;
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(MANAGEMENT_POLICY_RULE_SEARCH_LINK), request, PolicyRulesResponse.class);
  }

  @Override
  public List<PolicyRule> reorderPolicyRule(String ruleId, int position) throws DescopeException {
    if (StringUtils.isBlank(ruleId)) {
      throw ServerCommonException.invalidArgument("ruleId");
    }
    ApiProxy apiProxy = getApiProxy();
    PolicyRulesResponse res = apiProxy.post(getUri(MANAGEMENT_POLICY_RULE_REORDER_LINK),
        mapOf("ruleId", ruleId, "position", position), PolicyRulesResponse.class);
    return res == null ? null : res.getPolicyRules();
  }

  @Override
  public PolicyRuleSettings loadPolicyRuleSettings() throws DescopeException {
    ApiProxy apiProxy = getApiProxy();
    PolicyRuleSettingsResponse res = apiProxy.post(getUri(MANAGEMENT_POLICY_SETTINGS_LOAD_LINK),
        Collections.emptyMap(), PolicyRuleSettingsResponse.class);
    return res == null ? null : res.getSettings();
  }

  @Override
  public PolicyRuleSettings updatePolicyRuleSettings(PolicyRuleSettings settings) throws DescopeException {
    if (settings == null) {
      throw ServerCommonException.invalidArgument("settings");
    }
    if (settings.getDefaultAction() == null) {
      throw ServerCommonException.invalidArgument("defaultAction");
    }
    ApiProxy apiProxy = getApiProxy();
    PolicyRuleSettingsResponse res = apiProxy.post(getUri(MANAGEMENT_POLICY_SETTINGS_UPDATE_LINK),
        mapOf("settings", settings), PolicyRuleSettingsResponse.class);
    return res == null ? null : res.getSettings();
  }

  private static void validatePolicyRule(PolicyRule policyRule) {
    if (policyRule == null) {
      throw ServerCommonException.invalidArgument("policyRule");
    }
    if (StringUtils.isBlank(policyRule.getName())) {
      throw ServerCommonException.invalidArgument("name");
    }
    if (policyRule.getResourceTargets() != null) {
      for (RuleResourceTarget target : policyRule.getResourceTargets()) {
        if (target == null || StringUtils.isBlank(target.getType())) {
          throw ServerCommonException.invalidArgument("type");
        }
      }
    }
    if (policyRule.getConditions() != null) {
      for (PolicyRuleCondition condition : policyRule.getConditions()) {
        if (condition == null || StringUtils.isBlank(condition.getKey())) {
          throw ServerCommonException.invalidArgument("key");
        }
      }
    }
  }
}
