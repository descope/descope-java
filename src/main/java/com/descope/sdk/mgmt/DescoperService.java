package com.descope.sdk.mgmt;

import com.descope.exception.DescopeException;
import com.descope.model.descoper.Descoper;
import com.descope.model.descoper.DescoperAttributes;
import com.descope.model.descoper.DescoperCreate;
import com.descope.model.descoper.DescoperRBAC;
import com.descope.model.descoper.DescopersResponse;
import java.util.List;

// Provides functions for managing descopers (console users of the company).
public interface DescoperService {
  /**
   * Create descopers.
   *
   * @param descopers At least one descoper, each with a required loginId (an email for now) and rbac, and a required
   *     role in every tag and project role. Each rbac needs isCompanyAdmin true or at least one project, tag or
   *     custom role. Tags are referred to by name, without the company ID prefix. Every
   *     entry in rbac.customRoles needs a role and 1 to 1000 project IDs or tags. For a user who already exists,
   *     the custom roles are added to the current ones. Custom roles can only be changed in the primary region.
   * @return The created descopers and their total
   * @throws DescopeException in case of errors
   */
  DescopersResponse createDescopers(List<DescoperCreate> descopers) throws DescopeException;

  /**
   * Load a descoper by ID. Custom role assignments are only returned in the primary region.
   *
   * @param id The descoper ID
   * @return The descoper
   * @throws DescopeException in case of errors
   */
  Descoper loadDescoper(String id) throws DescopeException;

  /**
   * Update a descoper. Null attributes or rbac are left as is, but the fields inside them are replaced together, so
   * send the attributes or rbac from {@link #loadDescoper(String)} with your change applied.
   *
   * @param id The descoper ID
   * @param attributes Optional attributes to update; updating attributes has additional constraints. displayName,
   *     email and phone are replaced together: one left out is cleared.
   * @param rbac Optional RBAC to update, with a required role in every tag and project role. isCompanyAdmin, tags and
   *     projects are replaced together: one left out is cleared, even when only customRoles is set. Leave
   *     customRoles null to keep the current custom role assignments, set lists to replace them (each entry needs a
   *     role and 1 to 1000 project IDs or tags), or set an empty DescoperCustomRoles to remove all of them, which
   *     needs a descoper who is a company admin or keeps at least one project or tag role. Custom roles can only be
   *     changed in the primary region.
   * @return The updated descoper
   * @throws DescopeException in case of errors
   */
  Descoper updateDescoper(String id, DescoperAttributes attributes, DescoperRBAC rbac) throws DescopeException;

  /**
   * Delete a descoper. This action is irreversible.
   *
   * @param id The descoper ID
   * @throws DescopeException in case of errors
   */
  void deleteDescoper(String id) throws DescopeException;

  /**
   * List all descopers. Custom role assignments are only returned in the primary region.
   *
   * @return The descopers and their total
   * @throws DescopeException in case of errors
   */
  DescopersResponse listDescopers() throws DescopeException;
}
