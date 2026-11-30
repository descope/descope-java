package com.descope.sdk.mgmt.impl;

import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_ANALYTICS_SEARCH_LINK;

import com.descope.enums.AnalyticsGroupByCreated;
import com.descope.exception.DescopeException;
import com.descope.model.analytics.AnalyticRecord;
import com.descope.model.analytics.AnalyticsSearchRequest;
import com.descope.model.analytics.AnalyticsSearchResponse;
import com.descope.model.client.Client;
import com.descope.proxy.ApiProxy;
import com.descope.sdk.mgmt.AnalyticsService;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

class AnalyticsServiceImpl extends ManagementsBase implements AnalyticsService {

  AnalyticsServiceImpl(Client client) {
    super(client);
  }

  @Override
  public AnalyticsSearchResponse search(AnalyticsSearchRequest request) throws DescopeException {
    if (request == null) {
      request = new AnalyticsSearchRequest();
    }
    ActualAnalyticsSearchRequest actualReq = new ActualAnalyticsSearchRequest(
        toEpochMilli(request.getFrom()),
        toEpochMilli(request.getTo()),
        request.getActions(),
        request.getExcludedActions(),
        request.getDevices(),
        request.getMethods(),
        request.getGeos(),
        request.getTenants(),
        request.getGroupByAction(),
        request.getGroupByDevice(),
        request.getGroupByMethod(),
        request.getGroupByGeo(),
        request.getGroupByTenant(),
        request.getGroupByReferrer(),
        request.getGroupByCreated());
    ApiProxy apiProxy = getApiProxy();
    ActualAnalyticsSearchResponse resp = apiProxy.post(
        getUri(MANAGEMENT_ANALYTICS_SEARCH_LINK), actualReq, ActualAnalyticsSearchResponse.class);
    List<AnalyticRecord> res = new ArrayList<>();
    if (resp != null && resp.getAnalytics() != null) {
      for (ActualAnalyticRecord r : resp.getAnalytics()) {
        if (r == null) {
          continue;
        }
        res.add(new AnalyticRecord(
            r.projectId,
            r.action,
            r.created != null ? Instant.ofEpochMilli(r.created) : null,
            r.device,
            r.method,
            r.geo,
            r.tenant,
            r.referrer,
            r.cnt));
      }
    }
    return new AnalyticsSearchResponse(res);
  }

  // int64 travels as a quoted string
  private static String toEpochMilli(Instant instant) {
    return instant != null ? String.valueOf(instant.toEpochMilli()) : null;
  }

  @Data
  @AllArgsConstructor
  static class ActualAnalyticsSearchRequest {
    String from;
    String to;
    List<String> actions;
    List<String> excludedActions;
    List<String> devices;
    List<String> methods;
    List<String> geos;
    List<String> tenants;
    Boolean groupByAction;
    Boolean groupByDevice;
    Boolean groupByMethod;
    Boolean groupByGeo;
    Boolean groupByTenant;
    Boolean groupByReferrer;
    AnalyticsGroupByCreated groupByCreated;
  }

  @Data
  @NoArgsConstructor
  @AllArgsConstructor
  static class ActualAnalyticRecord {
    String projectId;
    String action;
    Long created;
    String device;
    String method;
    String geo;
    String tenant;
    String referrer;
    Long cnt;
  }

  @Data
  @NoArgsConstructor
  @AllArgsConstructor
  static class ActualAnalyticsSearchResponse {
    List<ActualAnalyticRecord> analytics;
  }
}
