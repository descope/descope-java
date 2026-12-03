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
   *     role in every tag and project role. Tags are referred to by name, without the company ID prefix.
   * @return The created descopers and their total
   * @throws DescopeException in case of errors
   */
  DescopersResponse createDescopers(List<DescoperCreate> descopers) throws DescopeException;

  /**
   * Load a descoper by ID.
   *
   * @param id The descoper ID
   * @return The descoper
   * @throws DescopeException in case of errors
   */
  Descoper loadDescoper(String id) throws DescopeException;

  /**
   * Update a descoper. Every field that is set overrides the descoper's current value.
   *
   * @param id The descoper ID
   * @param attributes Optional attributes to update; updating attributes has additional constraints
   * @param rbac Optional RBAC to update, with a required role in every tag and project role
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
   * List all descopers.
   *
   * @return The descopers and their total
   * @throws DescopeException in case of errors
   */
  DescopersResponse listDescopers() throws DescopeException;
}
