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
import com.descope.model.inbound.LoadAllApplicationsResponse;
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
}