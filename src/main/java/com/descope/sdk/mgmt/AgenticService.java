package com.descope.sdk.mgmt;

import com.descope.exception.DescopeException;
import com.descope.model.agentic.AgenticGovernanceSettings;
import com.descope.model.agentic.CreateGovernanceAccessRequestRequest;
import com.descope.model.agentic.GovernanceAccessRequest;
import com.descope.model.agentic.RevokeAgenticIdentitiesRequest;
import com.descope.model.agentic.RevokeAgenticIdentitiesResponse;
import com.descope.model.agentic.SearchAgenticIdentitiesRequest;
import com.descope.model.agentic.SearchAgenticIdentitiesResponse;
import com.descope.model.agentic.SearchGovernanceAccessRequestsRequest;
import com.descope.model.agentic.SearchGovernanceAccessRequestsResponse;
import com.descope.model.agentic.XaaAgenticIdentitiesResponse;
import java.util.List;

// Provides functions for managing agentic identities and the Agentic Governance Suite.
public interface AgenticService {
  /**
   * Create an Agentic Governance Suite access request to provision an agent client on behalf of a developer. When
   * auto-approval is on and the current policies already permit the request, it is approved and the client provisioned
   * immediately. Requires the Agentic Governance Suite in the company license, and fails while the suite is disabled.
   *
   * @param request The request, with a required requestorUserId: an existing, active console user in your company
   * @return The created access request
   * @throws DescopeException in case of errors
   */
  GovernanceAccessRequest createGovernanceAccessRequest(CreateGovernanceAccessRequestRequest request)
      throws DescopeException;

  /**
   * Load a single Agentic Governance Suite access request by ID. Requires the Agentic Governance Suite in the company
   * license.
   *
   * @param id The access request ID
   * @return The access request
   * @throws DescopeException in case of errors
   */
  GovernanceAccessRequest getGovernanceAccessRequest(String id) throws DescopeException;

  /**
   * Approve or deny a pending Agentic Governance Suite access request. Approving provisions the requested agent client.
   * Requires the Agentic Governance Suite in the company license.
   *
   * @param id The access request ID
   * @param action "approve" or "deny"
   * @param resolutionNote Optional note recorded with the resolution
   * @return The resolved access request
   * @throws DescopeException in case of errors
   */
  GovernanceAccessRequest resolveGovernanceAccessRequest(String id, String action, String resolutionNote)
      throws DescopeException;

  /**
   * Search the project's Agentic Governance Suite access requests, with filtering, sorting and paging. Requires the
   * Agentic Governance Suite in the company license.
   *
   * @param request Optional search criteria; null returns all requests
   * @return The matching access requests and their total
   * @throws DescopeException in case of errors
   */
  SearchGovernanceAccessRequestsResponse searchGovernanceAccessRequests(SearchGovernanceAccessRequestsRequest request)
      throws DescopeException;

  /**
   * Load the project's Agentic Governance Suite settings: the stored settings or the defaults.
   *
   * @return The settings
   * @throws DescopeException in case of errors
   */
  AgenticGovernanceSettings loadGovernanceSettings() throws DescopeException;

  /**
   * Update the project's Agentic Governance Suite settings. Only the fields that are set are changed. Requires the
   * Agentic Governance Suite in the company license, unless the update changes nothing.
   *
   * @param settings The settings to change
   * @return The updated settings
   * @throws DescopeException in case of errors
   */
  AgenticGovernanceSettings updateGovernanceSettings(AgenticGovernanceSettings settings) throws DescopeException;

  /**
   * Revoke agentic identities and their consents. A request with only a user ID revokes all of the user's agentic
   * identities across MCP servers.
   *
   * @param request At least one of userId, clientId, resourceId or consentId must be set
   * @return The number of revoked identities
   * @throws DescopeException in case of errors
   */
  RevokeAgenticIdentitiesResponse revokeAgenticIdentities(RevokeAgenticIdentitiesRequest request)
      throws DescopeException;

  /**
   * Search agentic identities (consents granted to agentic apps).
   *
   * @param request Optional search criteria; null returns all identities
   * @return The matching identities and their total
   * @throws DescopeException in case of errors
   */
  SearchAgenticIdentitiesResponse searchAgenticIdentities(SearchAgenticIdentitiesRequest request)
      throws DescopeException;

  /**
   * Block XAA (ID-JAG) agentic identities. While an identity is blocked, its token exchanges are rejected with an
   * invalid_grant error. A block can take up to 5 minutes to apply. Blocking does not revoke the identity or delete its
   * consent.
   *
   * @param consentIds Between 1 and 100 consent IDs, as returned by {@link #searchAgenticIdentities}
   * @return The updated identities, and the requested consent IDs that were not updated
   * @throws DescopeException in case of errors
   */
  XaaAgenticIdentitiesResponse blockXaaAgenticIdentities(List<String> consentIds) throws DescopeException;

  /**
   * Unblock XAA (ID-JAG) agentic identities, restoring their token exchanges. An unblock can take up to 5 minutes to
   * apply.
   *
   * @param consentIds Between 1 and 100 consent IDs, as returned by {@link #searchAgenticIdentities}
   * @return The updated identities, and the requested consent IDs that were not updated
   * @throws DescopeException in case of errors
   */
  XaaAgenticIdentitiesResponse unblockXaaAgenticIdentities(List<String> consentIds) throws DescopeException;
}
