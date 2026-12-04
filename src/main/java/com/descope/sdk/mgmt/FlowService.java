package com.descope.sdk.mgmt;

import com.descope.exception.DescopeException;
import com.descope.model.flow.ExportedTheme;
import com.descope.model.flow.Flow;
import com.descope.model.flow.FlowResponse;
import com.descope.model.flow.FlowsResponse;
import com.descope.model.flow.ManagementFlowOptions;
import com.descope.model.flow.ManagementFlowResponse;
import com.descope.model.flow.Screen;
import com.descope.model.flow.TenantTheme;
import com.descope.model.flow.Theme;
import java.util.List;
import java.util.Map;

public interface FlowService {
  
  FlowsResponse listFlows() throws DescopeException;

  /**
   * List the flows in the project, optionally only those with the given IDs.
   *
   * @param ids The IDs of the flows to list, or {@code null} to list all flows
   * @return The matching flows and their total count
   * @throws DescopeException If there occurs any exception, a subtype of this exception will be thrown.
   */
  FlowsResponse listFlows(List<String> ids) throws DescopeException;

  /**
   * Run a management flow and wait for its output.
   *
   * @param flowId The ID of the flow to run
   * @param options Optional input, preview mode and tenant for the run, or {@code null}
   * @return The flow execution output
   * @throws DescopeException If there occurs any exception, a subtype of this exception will be thrown.
   */
  ManagementFlowResponse runManagementFlow(String flowId, ManagementFlowOptions options) throws DescopeException;

  /**
   * Start a management flow without waiting for it to finish.
   *
   * @param flowId The ID of the flow to run
   * @param options Optional input, preview mode and tenant for the run, or {@code null}
   * @return The execution ID, to pass to {@link #getManagementFlowAsyncResult(String)}
   * @throws DescopeException If there occurs any exception, a subtype of this exception will be thrown.
   */
  String runManagementFlowAsync(String flowId, ManagementFlowOptions options) throws DescopeException;

  /**
   * Get the output of a management flow started with {@link #runManagementFlowAsync(String, ManagementFlowOptions)}.
   *
   * @param executionId The execution ID returned when the flow was started
   * @return The flow execution output, in the same shape as {@link #runManagementFlow(String, ManagementFlowOptions)}
   * @throws DescopeException If there occurs any exception, a subtype of this exception will be thrown.
   */
  ManagementFlowResponse getManagementFlowAsyncResult(String executionId) throws DescopeException;

  /**
   * Delete flows by their IDs.
   *
   * @param flowIds The IDs of the flows to delete
   * @throws DescopeException If there occurs any exception, a subtype of this exception will be thrown.
   */
  void deleteFlows(List<String> flowIds) throws DescopeException;

  FlowResponse exportFlow(String flowID) throws DescopeException;

  FlowResponse importFlow(String flowID, Flow flow, List<Screen> screens) throws DescopeException;

  /**
   * Export a flow and its screens by the flow ID, as raw JSON data that can be passed to
   * {@link #importFlowV2(String, Map)}.
   *
   * @param flowId The ID of the flow to export
   * @return The exported flow (keys such as flowId, metadata, contents, screens and references),
   *     or null if the response has none
   * @throws DescopeException If there occurs any exception, a subtype of this exception will be thrown.
   */
  Map<String, Object> exportFlowV2(String flowId) throws DescopeException;

  /**
   * Import a flow and its screens, overriding the existing flow with the same ID. This action is irreversible.
   *
   * @param flowId The ID of the flow to import, it overrides any flowId set in the flow data
   * @param flow The flow data, in the format returned by {@link #exportFlowV2(String)}
   * @throws DescopeException If there occurs any exception, a subtype of this exception will be thrown.
   */
  void importFlowV2(String flowId, Map<String, Object> flow) throws DescopeException;

  /**
   * Import a flow and its screens, overriding the existing flow with the same ID. This action is irreversible.
   *
   * @param flowId The ID of the flow to import, it overrides any flowId set in the flow data
   * @param flow The flow data, in the format returned by {@link #exportFlowV2(String)}
   * @param changelog Optional, a description of the change
   * @throws DescopeException If there occurs any exception, a subtype of this exception will be thrown.
   */
  void importFlowV2(String flowId, Map<String, Object> flow, String changelog) throws DescopeException;

  Theme exportTheme() throws DescopeException;

  Theme importTheme(Theme theme) throws DescopeException;

  /**
   * Export the project theme, including its styles and the project entities they reference.
   *
   * @return {@link ExportedTheme} the project theme
   * @throws DescopeException If there occurs any exception, a subtype of this exception will be thrown.
   */
  ExportedTheme exportProjectTheme() throws DescopeException;

  /**
   * Import a theme to the project, usually one returned by {@link #exportProjectTheme()}. The styles in the
   * given theme are created or overwritten, and every other style in the project is left as it is.
   *
   * @param theme The theme to import, its styles are required
   * @throws DescopeException If there occurs any exception, a subtype of this exception will be thrown.
   */
  void importProjectTheme(ExportedTheme theme) throws DescopeException;

  /**
   * Get the styles a tenant overrides the project theme with. The logo is returned as a base64 data URI, so the
   * result can be passed to {@link #setTenantTheme(String, TenantTheme)} unchanged.
   *
   * @param tenantId The tenant ID
   * @return The tenant's theme
   * @throws DescopeException If there occurs any exception, a subtype of this exception will be thrown. A not found
   *     error is thrown when the tenant has no theme of its own.
   */
  TenantTheme getTenantTheme(String tenantId) throws DescopeException;

  /**
   * Create or replace the styles a tenant overrides the project theme with. The given styles replace the tenant's
   * stored ones whole. A logo must be given as a base64 data URI.
   *
   * @param tenantId The tenant ID
   * @param theme The tenant's theme, with at least one style flavor
   * @return The stored tenant theme
   * @throws DescopeException If there occurs any exception, a subtype of this exception will be thrown.
   */
  TenantTheme setTenantTheme(String tenantId, TenantTheme theme) throws DescopeException;

  /**
   * Delete a tenant's theme, so flows for that tenant render with the project theme again.
   *
   * @param tenantId The tenant ID
   * @throws DescopeException If there occurs any exception, a subtype of this exception will be thrown. A not found
   *     error is thrown when the tenant has no theme of its own.
   */
  void deleteTenantTheme(String tenantId) throws DescopeException;
}
