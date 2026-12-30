package com.descope.sdk.mgmt;

import com.descope.exception.DescopeException;
import com.descope.model.group.Group;
import com.descope.model.group.GroupImportRequest;
import com.descope.model.group.GroupImportResult;
import com.descope.model.group.GroupRequest;
import java.util.List;

public interface GroupService {

  List<Group> loadAllGroups(String tenantID) throws DescopeException;

  /**
   * Load all groups for the given tenant, optionally only those from one SSO configuration.
   *
   * @param tenantID the tenant ID
   * @param ssoId optional SSO configuration ID; only groups from it are returned. Use
   *     {@code "default_ssoid"} for the tenant's default SSO configuration. Pass {@code null} or
   *     empty to get all the tenant's groups (same as {@link #loadAllGroups(String)}).
   * @return the groups
   * @throws DescopeException If error, a subtype of this exception will be thrown
   */
  List<Group> loadAllGroups(String tenantID, String ssoId) throws DescopeException;

  List<Group> loadAllGroupsForMembers(String tenantID, List<String> userIDs, List<String> loginIDs)
      throws DescopeException;

  /**
   * Load all groups of the given members, optionally only those from one SSO configuration.
   *
   * @param tenantID the tenant ID
   * @param userIDs the members' user IDs; at least one of userIDs or loginIDs is required
   * @param loginIDs the members' login IDs; at least one of userIDs or loginIDs is required
   * @param ssoId optional SSO configuration ID; only groups from it are returned. Use
   *     {@code "default_ssoid"} for the tenant's default SSO configuration. Pass {@code null} or
   *     empty for no filter (same as {@link #loadAllGroupsForMembers(String, List, List)}).
   * @return the groups
   * @throws DescopeException If error, a subtype of this exception will be thrown
   */
  List<Group> loadAllGroupsForMembers(
      String tenantID, List<String> userIDs, List<String> loginIDs, String ssoId) throws DescopeException;

  List<Group> loadAllGroupMembers(String tenantID, String groupID) throws DescopeException;

  /**
   * Load the given group's members, optionally only if the group came from one SSO configuration.
   *
   * @param tenantID the tenant ID
   * @param groupID the group ID
   * @param ssoId optional SSO configuration ID; the group is returned only if it came from it. Use
   *     {@code "default_ssoid"} for the tenant's default SSO configuration. Pass {@code null} or
   *     empty for no filter (same as {@link #loadAllGroupMembers(String, String)}).
   * @return the group with its members
   * @throws DescopeException If error, a subtype of this exception will be thrown
   */
  List<Group> loadAllGroupMembers(String tenantID, String groupID, String ssoId) throws DescopeException;

  /**
   * Create a custom group in the given tenant. Custom groups are managed only through Descope and are
   * never changed by the tenant's IdP. The members get the group's roles in the tenant.
   *
   * @param tenantID the tenant ID
   * @param request the group's settings. The name is required and must be unique among the tenant's
   *     custom groups. The description, roles, members and FGA relations are optional. The members
   *     must already be members of the tenant.
   * @return the created group, without its members
   * @throws DescopeException If error, a subtype of this exception will be thrown
   */
  Group create(String tenantID, GroupRequest request) throws DescopeException;

  /**
   * Update a custom group. This replaces the group's name, description, roles and FGA relations with
   * the given ones, so pass the current values to keep them. It does not change the members: use
   * {@link #addMembers(String, String, List, List)} and
   * {@link #removeMembers(String, String, List, List)} for that.
   *
   * @param tenantID the tenant ID
   * @param groupID the ID of the custom group
   * @param request the group's new settings. The name is required. The request must not have user IDs
   *     or login IDs, since an update does not change the members.
   * @return the updated group, without its members
   * @throws DescopeException If error, a subtype of this exception will be thrown
   */
  Group update(String tenantID, String groupID, GroupRequest request) throws DescopeException;

  /**
   * Delete a custom group, its members and its mappings. The members lose the roles they only had
   * through the group. This cannot be undone.
   *
   * @param tenantID the tenant ID
   * @param groupID the ID of the custom group
   * @throws DescopeException If error, a subtype of this exception will be thrown
   */
  void delete(String tenantID, String groupID) throws DescopeException;

  /**
   * Add members to a custom group. Adding a user that is already a member is not an error.
   *
   * @param tenantID the tenant ID
   * @param groupID the ID of the custom group
   * @param userIDs the user IDs of the members to add; at least one of userIDs or loginIDs is required
   * @param loginIDs the login IDs of the members to add; at least one of userIDs or loginIDs is required
   * @return the updated group, without its members
   * @throws DescopeException If error, a subtype of this exception will be thrown
   */
  Group addMembers(String tenantID, String groupID, List<String> userIDs, List<String> loginIDs)
      throws DescopeException;

  /**
   * Remove members from a custom group. Removing a user that is not a member is not an error.
   *
   * @param tenantID the tenant ID
   * @param groupID the ID of the custom group
   * @param userIDs the user IDs of the members to remove; at least one of userIDs or loginIDs is required
   * @param loginIDs the login IDs of the members to remove; at least one of userIDs or loginIDs is required
   * @return the updated group, without its members
   * @throws DescopeException If error, a subtype of this exception will be thrown
   */
  Group removeMembers(String tenantID, String groupID, List<String> userIDs, List<String> loginIDs)
      throws DescopeException;

  /**
   * Add roles to the roles a custom group gives its members. Adding a role the group already has is
   * not an error.
   *
   * @param tenantID the tenant ID
   * @param groupID the ID of the custom group
   * @param roleNames the names of the roles to add: project roles or roles of the group's tenant
   * @return the updated group, without its members
   * @throws DescopeException If error, a subtype of this exception will be thrown
   */
  Group addRoles(String tenantID, String groupID, List<String> roleNames) throws DescopeException;

  /**
   * Remove roles from the roles a custom group gives its members. Removing a role the group does not
   * have is not an error.
   *
   * @param tenantID the tenant ID
   * @param groupID the ID of the custom group
   * @param roleNames the names of the roles to remove
   * @return the updated group, without its members
   * @throws DescopeException If error, a subtype of this exception will be thrown
   */
  Group removeRoles(String tenantID, String groupID, List<String> roleNames) throws DescopeException;

  /**
   * Import custom groups. A group whose tenant already has a custom group with the same name is
   * updated additively: its description is replaced when a non-empty one is given, its roles and
   * members are added, and nothing is removed. Any other group is created. So running the same
   * import again does not create duplicates.
   *
   * @param groups the groups to import
   * @return one result per given group, in the same order. A group that failed has a non-empty
   *     failure and does not fail the others.
   * @throws DescopeException If error, a subtype of this exception will be thrown
   */
  List<GroupImportResult> importGroups(List<GroupImportRequest> groups) throws DescopeException;
}
