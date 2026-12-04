package com.descope.sdk.mgmt;

import com.descope.exception.DescopeException;
import com.descope.model.resource.DynamicRegistrationTemplate;
import com.descope.model.resource.DynamicRegistrationTemplateCreate;
import com.descope.model.resource.DynamicRegistrationTemplatesResponse;
import java.util.List;

// Provides functions for managing resources and their dynamic registration templates.
public interface ResourceService {
  /**
   * Create a dynamic registration template.
   *
   * @param template The template to create, with a required name
   * @return The created template
   * @throws DescopeException in case of errors
   */
  DynamicRegistrationTemplate createDynamicRegistrationTemplate(DynamicRegistrationTemplateCreate template)
      throws DescopeException;

  /**
   * Update an existing dynamic registration template. To change only some fields, load the template with
   * {@link #loadDynamicRegistrationTemplate(String)}, change them and pass it back.
   *
   * @param template The template to update, with a required id and name
   * @return The updated template
   * @throws DescopeException in case of errors
   */
  DynamicRegistrationTemplate updateDynamicRegistrationTemplate(DynamicRegistrationTemplate template)
      throws DescopeException;

  /**
   * Load a dynamic registration template by ID.
   *
   * @param id The template ID
   * @return The template
   * @throws DescopeException in case of errors
   */
  DynamicRegistrationTemplate loadDynamicRegistrationTemplate(String id) throws DescopeException;

  /**
   * Load all dynamic registration templates.
   *
   * @return The templates and their total
   * @throws DescopeException in case of errors
   */
  DynamicRegistrationTemplatesResponse loadAllDynamicRegistrationTemplates() throws DescopeException;

  /**
   * Delete a dynamic registration template. This action is irreversible.
   *
   * @param id The template ID
   * @throws DescopeException in case of errors
   */
  void deleteDynamicRegistrationTemplate(String id) throws DescopeException;

  /**
   * Delete multiple dynamic registration templates. This action is irreversible.
   *
   * @param ids The template IDs
   * @throws DescopeException in case of errors
   */
  void deleteDynamicRegistrationTemplates(List<String> ids) throws DescopeException;
}
