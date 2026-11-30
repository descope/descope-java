package com.descope.sdk.mgmt;

import com.descope.exception.DescopeException;
import com.descope.model.scopeclaimmapping.ScopeClaimMappingEntry;
import java.util.List;

// Provides functions for managing the project-wide mapping of OIDC scopes to JWT claims.
public interface ScopeClaimMappingService {
  /**
   * Get the project-wide scope to claims mapping.
   *
   * @return The ordered mapping entries, or an empty list when none has been configured
   * @throws DescopeException in case of errors
   */
  List<ScopeClaimMappingEntry> getScopeClaimMapping() throws DescopeException;

  /**
   * Replace the project-wide scope to claims mapping. Each claim value may be a static string or a {{...}} template
   * resolved at token-generation time. When two entries set the same claim name, the later entry wins.
   *
   * @param mappings The ordered mapping entries. An empty or null list clears the mapping, though
   *     {@link #deleteScopeClaimMapping()} is preferred for full removal.
   * @throws DescopeException in case of errors
   */
  void setScopeClaimMapping(List<ScopeClaimMappingEntry> mappings) throws DescopeException;

  /**
   * Delete the project-wide scope to claims mapping. This action is irreversible.
   *
   * @throws DescopeException in case of errors
   */
  void deleteScopeClaimMapping() throws DescopeException;
}
