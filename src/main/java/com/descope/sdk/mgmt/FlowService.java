package com.descope.sdk.mgmt;

import com.descope.exception.DescopeException;
import com.descope.model.flow.Flow;
import com.descope.model.flow.FlowResponse;
import com.descope.model.flow.FlowsResponse;
import com.descope.model.flow.Screen;
import com.descope.model.flow.Theme;
import java.util.List;
import java.util.Map;

public interface FlowService {
  
  FlowsResponse listFlows() throws DescopeException;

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
   * @param skipRender Optional, whether to skip rendering the flow's screens
   * @param changelog Optional, a description of the change
   * @throws DescopeException If there occurs any exception, a subtype of this exception will be thrown.
   */
  void importFlowV2(String flowId, Map<String, Object> flow, Boolean skipRender, String changelog)
      throws DescopeException;

  Theme exportTheme() throws DescopeException;

  Theme importTheme(Theme theme) throws DescopeException;
}
