package com.descope.sdk.mgmt;

import com.descope.enums.ManagementKeyStatus;
import com.descope.exception.DescopeException;
import com.descope.model.managementkey.ManagementKey;
import com.descope.model.managementkey.ManagementKeyCreateOptions;
import com.descope.model.managementkey.ManagementKeyCreateResponse;
import com.descope.model.managementkey.ManagementKeyReBac;
import com.descope.model.managementkey.ManagementKeyUpdateOptions;
import java.util.List;

// Provides functions for managing management keys using another management key.
public interface ManagementKeyService {
  /**
   * Create a management key.
   *
   * @param name The key name
   * @param reBac The roles granted to the key: company roles, otherwise project roles, otherwise tag roles. Every
   *     role is granted on every listed project or tag, up to 20000 grants in total.
   * @param options Optional description, expiration, permitted IPs and trusted issuer, or null
   * @return The created key and its cleartext secret, which is returned only here
   * @throws DescopeException in case of errors
   */
  ManagementKeyCreateResponse createManagementKey(String name, ManagementKeyReBac reBac,
      ManagementKeyCreateOptions options) throws DescopeException;

  /**
   * Load a management key by ID.
   *
   * @param id The key ID
   * @return The key
   * @throws DescopeException in case of errors
   */
  ManagementKey loadManagementKey(String id) throws DescopeException;

  /**
   * Update a management key. Every field is reset when not provided, except the roles in the options, which keep
   * the key's current roles when null. A key cannot change its own roles.
   *
   * @param id The key ID
   * @param name The key name
   * @param description The key description
   * @param status The key status
   * @param options Optional permitted IPs, roles and trusted issuer, or null
   * @return The updated key
   * @throws DescopeException in case of errors
   */
  ManagementKey updateManagementKey(String id, String name, String description, ManagementKeyStatus status,
      ManagementKeyUpdateOptions options) throws DescopeException;

  /**
   * Delete management keys. This action is irreversible.
   *
   * @param ids At least one key ID
   * @return The number of deleted keys
   * @throws DescopeException in case of errors
   */
  int deleteManagementKeys(List<String> ids) throws DescopeException;

  /**
   * Search all management keys.
   *
   * @return The management keys
   * @throws DescopeException in case of errors
   */
  List<ManagementKey> searchManagementKeys() throws DescopeException;
}
