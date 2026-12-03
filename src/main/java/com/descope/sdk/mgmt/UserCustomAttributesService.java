package com.descope.sdk.mgmt;

import com.descope.exception.DescopeException;
import com.descope.model.customattributes.CreateCustomAttributesRequest;
import com.descope.model.customattributes.CustomAttributesResponse;
import com.descope.model.customattributes.DeleteCustomAttributesRequest;

/** Provides audit records search capabilities. */
public interface UserCustomAttributesService {

  /**
   * Get all user custom attributes.
   *
   * @return {@link CustomAttributesResponse}
   * @throws DescopeException If there occurs any exception, a subtype of this exception will be thrown.
   */
  CustomAttributesResponse getCustomAttributes() throws DescopeException;

  /**
   * Create custom attributes.
   *
   * @param request the custom attribtues (1 or more) to create
   * @return {@link CustomAttributesResponse}
   * @throws DescopeException If there occurs any exception, a subtype of this exception will be thrown.
   */
  CustomAttributesResponse createCustomAttributes(CreateCustomAttributesRequest request) throws DescopeException;

  /**
   * Delete custom attributes.
   *
   * @param request the names of the attributes to delete
   * @return {@link CustomAttributesResponse}
   * @throws DescopeException If there occurs any exception, a subtype of this exception will be thrown.
   */
  CustomAttributesResponse deleteCustomAttributes(DeleteCustomAttributesRequest request) throws DescopeException;

  /**
   * Get all family scoped user custom attributes.
   *
   * @return {@link CustomAttributesResponse}
   * @throws DescopeException If there occurs any exception, a subtype of this exception will be thrown.
   */
  CustomAttributesResponse getFamilyScopedCustomAttributes() throws DescopeException;

  /**
   * Create family scoped user custom attributes, whose values a user holds per family.
   *
   * @param request the custom attributes (1 or more) to create, each with a name and a type
   * @return {@link CustomAttributesResponse}
   * @throws DescopeException If there occurs any exception, a subtype of this exception will be thrown.
   */
  CustomAttributesResponse createFamilyScopedCustomAttributes(CreateCustomAttributesRequest request)
      throws DescopeException;

  /**
   * Delete family scoped user custom attributes.
   *
   * @param request the names of the attributes to delete
   * @return {@link CustomAttributesResponse}
   * @throws DescopeException If there occurs any exception, a subtype of this exception will be thrown.
   */
  CustomAttributesResponse deleteFamilyScopedCustomAttributes(DeleteCustomAttributesRequest request)
      throws DescopeException;
}
