package com.descope.sdk.mgmt;

import com.descope.enums.ScimKeyRevokeMode;
import com.descope.exception.DescopeException;
import com.descope.model.scim.SCIMAccessKey;
import com.descope.model.scim.SCIMAccessKeyCreateRequest;
import com.descope.model.scim.SCIMAccessKeyResponse;
import com.descope.model.scim.SCIMAccessKeyRotateRequest;
import java.util.List;

// Provides functions for managing the SCIM access keys of tenants.
public interface ScimService {
  /**
   * Create a SCIM access key for a tenant. Existing SCIM keys for the same SSO configuration stay valid.
   *
   * @param request The required tenantId, and an optional ssoId (omit it for the tenant's default SSO configuration),
   *     name, description and expireTime (epoch seconds; null or 0 means the key never expires)
   * @return The key, its cleartext bearer token (returned only once) and the SCIM base URL
   * @throws DescopeException in case of errors
   */
  SCIMAccessKeyResponse createKey(SCIMAccessKeyCreateRequest request) throws DescopeException;

  /**
   * Rotate the SCIM access keys of a tenant: create a new key and revoke the tenant's existing SCIM keys for the same
   * SSO configuration.
   *
   * @param request The required tenantId, and an optional ssoId (omit it for the tenant's default SSO configuration),
   *     name, description, expireTime (epoch seconds; null or 0 means the key never expires) and revokeMode
   * @return The new key, its cleartext bearer token (returned only once), the SCIM base URL and the revoked key IDs
   * @throws DescopeException in case of errors
   */
  SCIMAccessKeyResponse rotateKey(SCIMAccessKeyRotateRequest request) throws DescopeException;

  /**
   * Load the SCIM access keys of a tenant. Returns key metadata only, never the cleartext.
   *
   * @param tenantId The tenant ID
   * @param ssoId Optional SSO configuration ID; null returns the tenant's keys across every SSO configuration
   * @return The tenant's SCIM access keys
   * @throws DescopeException in case of errors
   */
  List<SCIMAccessKey> loadKeys(String tenantId, String ssoId) throws DescopeException;

  /**
   * Revoke every SCIM access key of a tenant for the given SSO configuration.
   *
   * @param tenantId The tenant ID
   * @param ssoId Optional SSO configuration ID; null targets the tenant's default SSO configuration, not every one
   * @param revokeMode Optional; DELETE (the default) deletes the keys, DEACTIVATE disables them reversibly
   * @return The revoked key IDs
   * @throws DescopeException in case of errors
   */
  List<String> revokeKeys(String tenantId, String ssoId, ScimKeyRevokeMode revokeMode) throws DescopeException;

  /**
   * Activate specific SCIM access keys of a tenant that were deactivated by a revoke.
   *
   * @param tenantId The tenant ID
   * @param ssoId Optional SSO configuration ID; null targets the tenant's default SSO configuration, not every one
   * @param keyIds The key IDs to activate, at least 1 and at most 100
   * @return The activated key IDs
   * @throws DescopeException in case of errors
   */
  List<String> activateKeys(String tenantId, String ssoId, List<String> keyIds) throws DescopeException;
}
