package com.descope.sdk.mgmt;

import com.descope.exception.DescopeException;
import com.descope.model.authaccess.AuthAccessRule;
import com.descope.model.authaccess.AuthAccessSettings;
import java.util.List;

// Provides functions for managing auth access policy rules and settings, for the project and for tenants.
public interface AuthAccessService {
  /**
   * Load a project-level auth access rule.
   *
   * @param id The rule ID
   * @return The rule
   * @throws DescopeException in case of errors
   */
  AuthAccessRule loadRule(String id) throws DescopeException;

  /**
   * Load a tenant-level auth access rule.
   *
   * @param tenantId The tenant ID
   * @param id The rule ID
   * @return The rule
   * @throws DescopeException in case of errors
   */
  AuthAccessRule loadTenantRule(String tenantId, String id) throws DescopeException;

  /**
   * Load all project-level auth access rules in evaluation order.
   *
   * @return The rules
   * @throws DescopeException in case of errors
   */
  List<AuthAccessRule> loadAllRules() throws DescopeException;

  /**
   * Load all tenant-level auth access rules in evaluation order.
   *
   * @param tenantId The tenant ID
   * @return The rules
   * @throws DescopeException in case of errors
   */
  List<AuthAccessRule> loadAllTenantRules(String tenantId) throws DescopeException;

  /**
   * Create a project-level auth access rule. The rule is appended at the end of the evaluation order.
   *
   * @param rule The rule, with a required effect and no ID
   * @return The created rule
   * @throws DescopeException in case of errors
   */
  AuthAccessRule createRule(AuthAccessRule rule) throws DescopeException;

  /**
   * Create a tenant-level auth access rule. The rule is appended at the end of the tenant evaluation order.
   *
   * @param tenantId The tenant ID
   * @param rule The rule, with a required effect and no ID
   * @return The created rule
   * @throws DescopeException in case of errors
   */
  AuthAccessRule createTenantRule(String tenantId, AuthAccessRule rule) throws DescopeException;

  /**
   * Update a project-level auth access rule. Fields that are not set keep their stored values.
   *
   * @param rule The rule, with a required ID
   * @return The updated rule
   * @throws DescopeException in case of errors
   */
  AuthAccessRule updateRule(AuthAccessRule rule) throws DescopeException;

  /**
   * Update a tenant-level auth access rule. Fields that are not set keep their stored values.
   *
   * @param tenantId The tenant ID
   * @param rule The rule, with a required ID
   * @return The updated rule
   * @throws DescopeException in case of errors
   */
  AuthAccessRule updateTenantRule(String tenantId, AuthAccessRule rule) throws DescopeException;

  /**
   * Delete a project-level auth access rule.
   *
   * @param id The rule ID
   * @throws DescopeException in case of errors
   */
  void deleteRule(String id) throws DescopeException;

  /**
   * Delete a tenant-level auth access rule.
   *
   * @param tenantId The tenant ID
   * @param id The rule ID
   * @throws DescopeException in case of errors
   */
  void deleteTenantRule(String tenantId, String id) throws DescopeException;

  /**
   * Move a project-level auth access rule to a position in the evaluation order. Rules in between shift accordingly.
   *
   * @param id The rule ID
   * @param position The 1-based position
   * @return All rules in their new order
   * @throws DescopeException in case of errors
   */
  List<AuthAccessRule> reorderRule(String id, int position) throws DescopeException;

  /**
   * Move a tenant-level auth access rule to a position in the tenant evaluation order. Rules in between shift
   * accordingly.
   *
   * @param tenantId The tenant ID
   * @param id The rule ID
   * @param position The 1-based position
   * @return All rules in their new order
   * @throws DescopeException in case of errors
   */
  List<AuthAccessRule> reorderTenantRule(String tenantId, String id, int position) throws DescopeException;

  /**
   * Load the project-level auth access settings: the default action and the full rule evaluation order.
   *
   * @return The settings
   * @throws DescopeException in case of errors
   */
  AuthAccessSettings loadSettings() throws DescopeException;

  /**
   * Load the tenant-level auth access settings: the default action and the full rule evaluation order.
   *
   * @param tenantId The tenant ID
   * @return The settings
   * @throws DescopeException in case of errors
   */
  AuthAccessSettings loadTenantSettings(String tenantId) throws DescopeException;

  /**
   * Update the project-level auth access settings. Fields that are not set keep their stored values.
   *
   * @param settings The settings; ruleIds, when set, must list every rule exactly once
   * @return The updated settings
   * @throws DescopeException in case of errors
   */
  AuthAccessSettings configureSettings(AuthAccessSettings settings) throws DescopeException;

  /**
   * Update the tenant-level auth access settings. Fields that are not set keep their stored values.
   *
   * @param tenantId The tenant ID
   * @param settings The settings; ruleIds, when set, must list every rule exactly once
   * @return The updated settings
   * @throws DescopeException in case of errors
   */
  AuthAccessSettings configureTenantSettings(String tenantId, AuthAccessSettings settings) throws DescopeException;
}
