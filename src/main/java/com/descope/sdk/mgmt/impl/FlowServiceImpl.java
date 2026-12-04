package com.descope.sdk.mgmt.impl;

import static com.descope.literals.Routes.ManagementEndPoints.FLOW_ASYNC_RESULT_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.FLOW_ASYNC_RUN_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.FLOW_DELETE_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.FLOW_EXPORT_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.FLOW_EXPORT_V2_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.FLOW_IMPORT_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.FLOW_IMPORT_V2_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.FLOW_LIST_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.FLOW_RUN_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.THEME_EXPORT_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.THEME_EXPORT_V2_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.THEME_IMPORT_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.THEME_IMPORT_V2_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.THEME_TENANT_LINK;
import static com.descope.utils.CollectionUtils.mapOf;

import com.descope.exception.DescopeException;
import com.descope.exception.ServerCommonException;
import com.descope.model.client.Client;
import com.descope.model.flow.ExportedFlowResponse;
import com.descope.model.flow.ExportedTheme;
import com.descope.model.flow.ExportedThemeResponse;
import com.descope.model.flow.Flow;
import com.descope.model.flow.FlowResponse;
import com.descope.model.flow.FlowsResponse;
import com.descope.model.flow.ManagementFlowAsyncResponse;
import com.descope.model.flow.ManagementFlowOptions;
import com.descope.model.flow.ManagementFlowResponse;
import com.descope.model.flow.Screen;
import com.descope.model.flow.TenantTheme;
import com.descope.model.flow.Theme;
import com.descope.model.flow.ThemeResponse;
import com.descope.proxy.ApiProxy;
import com.descope.sdk.mgmt.FlowService;
import java.net.URI;
import java.net.URLEncoder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.SneakyThrows;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;

class FlowServiceImpl extends ManagementsBase implements FlowService {

  FlowServiceImpl(Client client) {
    super(client);
  }

  @Override
  public FlowsResponse listFlows() throws DescopeException {
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(FLOW_LIST_LINK), null, FlowsResponse.class);
  }

  @Override
  public FlowsResponse listFlows(List<String> ids) throws DescopeException {
    Map<String, Object> request = new HashMap<>();
    if (ids != null) {
      request.put("ids", ids);
    }
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(FLOW_LIST_LINK), request, FlowsResponse.class);
  }

  @Override
  public ManagementFlowResponse runManagementFlow(String flowId, ManagementFlowOptions options)
      throws DescopeException {
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(FLOW_RUN_LINK), runFlowRequest(flowId, options), ManagementFlowResponse.class);
  }

  @Override
  public String runManagementFlowAsync(String flowId, ManagementFlowOptions options) throws DescopeException {
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(FLOW_ASYNC_RUN_LINK), runFlowRequest(flowId, options),
        ManagementFlowAsyncResponse.class).getExecutionId();
  }

  @Override
  public ManagementFlowResponse getManagementFlowAsyncResult(String executionId) throws DescopeException {
    if (StringUtils.isBlank(executionId)) {
      throw ServerCommonException.invalidArgument("ExecutionID");
    }
    Map<String, Object> request = mapOf("executionId", executionId);
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(FLOW_ASYNC_RESULT_LINK), request, ManagementFlowResponse.class);
  }

  private static Map<String, Object> runFlowRequest(String flowId, ManagementFlowOptions options) {
    if (StringUtils.isBlank(flowId)) {
      throw ServerCommonException.invalidArgument("FlowID");
    }
    Map<String, Object> request = mapOf("flowId", flowId);
    if (options != null) {
      request.put("options", options);
    }
    return request;
  }

  @Override
  public void deleteFlows(List<String> flowIds) throws DescopeException {
    if (CollectionUtils.isEmpty(flowIds)) {
      throw ServerCommonException.invalidArgument("flowIds");
    }
    Map<String, Object> request = mapOf("ids", flowIds);
    ApiProxy apiProxy = getApiProxy();
    apiProxy.post(getUri(FLOW_DELETE_LINK), request, Void.class);
  }

  @Override
  public FlowResponse exportFlow(String flowID) throws DescopeException {
    if (StringUtils.isBlank(flowID)) {
      throw ServerCommonException.invalidArgument("FlowID");
    }
    Map<String, String> request = mapOf("flowId", flowID);
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(FLOW_EXPORT_LINK), request, FlowResponse.class);
  }

  @Override
  public FlowResponse importFlow(String flowID, Flow flow, List<Screen> screens)
      throws DescopeException {
    if (StringUtils.isBlank(flowID)) {
      throw ServerCommonException.invalidArgument("FlowID");
    }
    Map<String, Object> request = mapOf("flowId", flowID, "flow", flow, "screens", screens);
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(FLOW_IMPORT_LINK), request, FlowResponse.class);
  }

  @Override
  public Map<String, Object> exportFlowV2(String flowId) throws DescopeException {
    if (StringUtils.isBlank(flowId)) {
      throw ServerCommonException.invalidArgument("FlowID");
    }
    Map<String, String> request = mapOf("flowId", flowId);
    ApiProxy apiProxy = getApiProxy();
    ExportedFlowResponse resp = apiProxy.post(getUri(FLOW_EXPORT_V2_LINK), request, ExportedFlowResponse.class);
    return resp == null ? null : resp.getFlow();
  }

  @Override
  public void importFlowV2(String flowId, Map<String, Object> flow) throws DescopeException {
    importFlowV2(flowId, flow, null);
  }

  @Override
  public void importFlowV2(String flowId, Map<String, Object> flow, String changelog) throws DescopeException {
    if (StringUtils.isBlank(flowId)) {
      throw ServerCommonException.invalidArgument("FlowID");
    }
    if (flow == null) {
      throw ServerCommonException.invalidArgument("Flow");
    }
    // Copy so the caller's map isn't modified
    Map<String, Object> flowData = new HashMap<>(flow);
    flowData.put("flowId", flowId);
    Map<String, Object> request = mapOf("flow", flowData);
    if (changelog != null) {
      request.put("changelog", changelog);
    }
    ApiProxy apiProxy = getApiProxy();
    apiProxy.post(getUri(FLOW_IMPORT_V2_LINK), request, Void.class);
  }

  @Override
  public Theme exportTheme() throws DescopeException {
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(THEME_EXPORT_LINK), null, ThemeResponse.class).getTheme();
  }

  @Override
  public Theme importTheme(Theme theme) throws DescopeException {
    if (theme == null) {
      throw ServerCommonException.invalidArgument("Theme");
    }
    Map<String, Object> request = mapOf("theme", theme);
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(getUri(THEME_IMPORT_LINK), request, ThemeResponse.class).getTheme();
  }

  @Override
  public ExportedTheme exportProjectTheme() throws DescopeException {
    ApiProxy apiProxy = getApiProxy();
    ExportedThemeResponse response = apiProxy.post(getUri(THEME_EXPORT_V2_LINK), null, ExportedThemeResponse.class);
    return response == null ? null : response.getTheme();
  }

  @Override
  public void importProjectTheme(ExportedTheme theme) throws DescopeException {
    if (theme == null) {
      throw ServerCommonException.invalidArgument("Theme");
    }
    if (theme.getStyles() == null) {
      throw ServerCommonException.invalidArgument("Styles");
    }
    Map<String, Object> request = mapOf("theme", theme);
    ApiProxy apiProxy = getApiProxy();
    apiProxy.post(getUri(THEME_IMPORT_V2_LINK), request, Void.class);
  }

  @Override
  public TenantTheme getTenantTheme(String tenantId) throws DescopeException {
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.get(getTenantThemeUri(tenantId), TenantTheme.class);
  }

  @Override
  public TenantTheme setTenantTheme(String tenantId, TenantTheme theme) throws DescopeException {
    URI uri = getTenantThemeUri(tenantId);
    if (theme == null || MapUtils.isEmpty(theme.getStyles())) {
      throw ServerCommonException.invalidArgument("Styles");
    }
    ApiProxy apiProxy = getApiProxy();
    return apiProxy.post(uri, theme, TenantTheme.class);
  }

  @Override
  public void deleteTenantTheme(String tenantId) throws DescopeException {
    ApiProxy apiProxy = getApiProxy();
    apiProxy.delete(getTenantThemeUri(tenantId), null, Void.class);
  }

  @SneakyThrows
  private URI getTenantThemeUri(String tenantId) {
    if (StringUtils.isBlank(tenantId)) {
      throw ServerCommonException.invalidArgument("TenantID");
    }
    // Encode as a single path segment
    return getUri(THEME_TENANT_LINK + URLEncoder.encode(tenantId, "UTF-8").replace("+", "%20"));
  }
}
