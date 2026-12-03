package com.descope.sdk.mgmt;

import com.descope.exception.DescopeException;
import com.descope.model.inbound.InboundApp;
import com.descope.model.inbound.InboundAppConsent;
import com.descope.model.inbound.InboundAppConsentCreateRequest;
import com.descope.model.inbound.InboundAppConsentDeleteOptions;
import com.descope.model.inbound.InboundAppConsentSearchOptions;
import com.descope.model.inbound.InboundAppConsentSearchResponse;
import com.descope.model.inbound.InboundAppCreateResponse;
import com.descope.model.inbound.InboundAppLoadAllOptions;
import com.descope.model.inbound.InboundAppRequest;
import com.descope.model.inbound.InboundAppSecretAddResponse;
import com.descope.model.inbound.InboundAppSecretMeta;
import com.descope.model.inbound.InboundAppTenantConsentDeleteOptions;
import com.descope.model.inbound.InboundAppV2;
import com.descope.model.inbound.InboundAppV2CreateRequest;
import com.descope.model.inbound.InboundAppV2CreateResponse;
import com.descope.model.inbound.InboundAppV2LoadAllOptions;
import com.descope.model.inbound.InboundAppV2PatchRequest;
import com.descope.model.inbound.InboundAppV2UpdateRequest;
import com.descope.model.inbound.LoadAllApplicationsResponse;
import com.descope.model.inbound.LoadAllApplicationsV2Response;
import java.util.List;

// Provides functions for managing inbound applications in a project.
public interface InboundAppsService {
  InboundAppCreateResponse createApplication(InboundAppRequest appRequest) throws DescopeException;

  void updateApplication(InboundAppRequest appRequest) throws DescopeException;

  void patchApplication(InboundAppRequest appRequest) throws DescopeException;

  void deleteApplication(String id) throws DescopeException;

  InboundApp loadApplication(String id) throws DescopeException;

  InboundApp loadApplicationByClientId(String id) throws DescopeException;

  String getApplicationSecret(String id) throws DescopeException;

  /**
   * Get the cleartext of a named application secret.
   *
   * @param id required application ID
   * @param secretName optional secret name, the default secret when empty
   * @return The secret's cleartext
   * @throws DescopeException in case of errors
   */
  String getApplicationSecret(String id, String secretName) throws DescopeException;

  String rotateApplicationSecret(String id) throws DescopeException;

  InboundApp[] loadAllApplications() throws DescopeException;

  /**
   * Load inbound applications, a page at a time.
   *
   * @param options optional page, limit, createdBy (owner's display name) and agentic filters
   * @return The applications and the total count
   * @throws DescopeException in case of errors
   */
  LoadAllApplicationsResponse loadAllApplications(InboundAppLoadAllOptions options) throws DescopeException;

  void deleteConsents(InboundAppConsentDeleteOptions options) throws DescopeException;

  void deleteTenantConsents(InboundAppTenantConsentDeleteOptions options) throws DescopeException;

  InboundAppConsentSearchResponse searchConsents(InboundAppConsentSearchOptions options) throws DescopeException;

  /**
   * Delete several inbound applications.
   *
   * @param ids required, the IDs of the applications to delete
   * @throws DescopeException in case of errors
   */
  void deleteApplications(List<String> ids) throws DescopeException;

  /**
   * Add a named secret to an application.
   *
   * @param id required application ID
   * @param name required secret name
   * @param expireTime optional expiration in seconds since the epoch, null or 0 for never
   * @return The new secret's metadata and cleartext
   * @throws DescopeException in case of errors
   */
  InboundAppSecretAddResponse addApplicationSecret(String id, String name, Long expireTime)
      throws DescopeException;

  /**
   * Revoke a named secret of an application.
   *
   * @param id required application ID
   * @param name required secret name
   * @return The application's remaining secrets
   * @throws DescopeException in case of errors
   */
  List<InboundAppSecretMeta> revokeApplicationSecret(String id, String name) throws DescopeException;

  /**
   * Create a consent for a user on an application.
   *
   * @param request Required appId and userId; optional scopes (up to 1000), tenantId and expireTime
   * @return The created consent
   * @throws DescopeException in case of errors
   */
  InboundAppConsent createConsent(InboundAppConsentCreateRequest request) throws DescopeException;

  /**
   * Create an inbound application with the v2 model (scope claim mapping instead of attribute scopes).
   *
   * @param request {@link InboundAppV2CreateRequest}; name is required. When clientType is unset, the account's
   *     default applies. audienceWhitelist, tags and defaultScopes take up to 100 entries each.
   * @return {@link InboundAppV2CreateResponse} with the app ID, its client ID and its client secret
   * @throws DescopeException If there occurs any exception
   */
  InboundAppV2CreateResponse createApplicationV2(InboundAppV2CreateRequest request) throws DescopeException;

  /**
   * Replace an inbound application with the v2 model. Unset fields are reset, except agentic and createdBy, which
   * keep their stored value when unset. Pass the current clientType to keep it.
   *
   * @param request {@link InboundAppV2UpdateRequest}; id, name and loginPageUrl are required
   * @throws DescopeException If there occurs any exception
   */
  void updateApplicationV2(InboundAppV2UpdateRequest request) throws DescopeException;

  /**
   * Update only the fields set on the request; unset fields keep their stored value. Set a string, list or boolean
   * field to an empty value or false to clear it; enum fields can only be changed, not cleared. The legacy attribute
   * scopes are always cleared.
   *
   * @param request {@link InboundAppV2PatchRequest}; id is required
   * @throws DescopeException If there occurs any exception
   */
  void patchApplicationV2(InboundAppV2PatchRequest request) throws DescopeException;

  /**
   * Load an inbound application by its ID, with the v2 model.
   *
   * @param id the application ID
   * @return {@link InboundAppV2}
   * @throws DescopeException If there occurs any exception
   */
  InboundAppV2 loadApplicationV2(String id) throws DescopeException;

  /**
   * Load an inbound application by its client ID, with the v2 model.
   *
   * @param clientId the application's client ID
   * @return {@link InboundAppV2}
   * @throws DescopeException If there occurs any exception
   */
  InboundAppV2 loadApplicationByClientIdV2(String clientId) throws DescopeException;

  /**
   * Load a page of inbound applications, with the v2 model.
   *
   * @param options {@link InboundAppV2LoadAllOptions}, or null for the first page of every app. Pages start at 0;
   *     a limit of 0 returns the default amount.
   * @return {@link LoadAllApplicationsV2Response} with the apps and their total count
   * @throws DescopeException If there occurs any exception
   */
  LoadAllApplicationsV2Response loadAllApplicationsV2(InboundAppV2LoadAllOptions options) throws DescopeException;
}