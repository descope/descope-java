package com.descope.sdk.mgmt.impl;

import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_LIST_ADD_IPS_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_LIST_ADD_TEXTS_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_LIST_CHECK_IP_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_LIST_CHECK_TEXT_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_LIST_CLEAR_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_LIST_CREATE_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_LIST_DELETE_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_LIST_IMPORT_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_LIST_LOAD_ALL_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_LIST_LOAD_BY_NAME_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_LIST_LOAD_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_LIST_REMOVE_IPS_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_LIST_REMOVE_TEXTS_LINK;
import static com.descope.literals.Routes.ManagementEndPoints.MANAGEMENT_LIST_UPDATE_LINK;
import static com.descope.utils.CollectionUtils.addIfNotNull;
import static com.descope.utils.CollectionUtils.mapOf;

import com.descope.enums.ListType;
import com.descope.exception.DescopeException;
import com.descope.exception.ServerCommonException;
import com.descope.model.client.Client;
import com.descope.model.list.DescopeList;
import com.descope.model.list.DescopeListResponse;
import com.descope.model.list.DescopeListsResponse;
import com.descope.model.list.ListCheckResponse;
import com.descope.proxy.ApiProxy;
import com.descope.sdk.mgmt.ListService;
import java.net.URLEncoder;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.SneakyThrows;
import org.apache.commons.lang3.StringUtils;

public class ListServiceImpl extends ManagementsBase implements ListService {

  ListServiceImpl(Client client) {
    super(client);
  }

  @Override
  public DescopeList createList(String name, String description, ListType type, Object data)
      throws DescopeException {
    if (StringUtils.isBlank(name)) {
      throw ServerCommonException.invalidArgument("name");
    }
    Map<String, Object> request = new HashMap<>();
    request.put("name", name);
    addIfNotNull(request, "description", description);
    addIfNotNull(request, "type", type);
    addIfNotNull(request, "data", data);
    ApiProxy apiProxy = getApiProxy();
    return toList(apiProxy.post(getUri(MANAGEMENT_LIST_CREATE_LINK), request, DescopeListResponse.class));
  }

  @Override
  public DescopeList updateList(String id, String name, String description, ListType type, Object data)
      throws DescopeException {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }
    Map<String, Object> request = new HashMap<>();
    request.put("id", id);
    addIfNotNull(request, "name", name);
    addIfNotNull(request, "description", description);
    addIfNotNull(request, "type", type);
    addIfNotNull(request, "data", data);
    ApiProxy apiProxy = getApiProxy();
    return toList(apiProxy.post(getUri(MANAGEMENT_LIST_UPDATE_LINK), request, DescopeListResponse.class));
  }

  @Override
  public void deleteList(String id) throws DescopeException {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }
    ApiProxy apiProxy = getApiProxy();
    apiProxy.post(getUri(MANAGEMENT_LIST_DELETE_LINK), mapOf("id", id), Void.class);
  }

  @Override
  public DescopeList loadList(String id) throws DescopeException {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }
    ApiProxy apiProxy = getApiProxy();
    return toList(apiProxy.get(getUri(MANAGEMENT_LIST_LOAD_LINK + encodePath(id)), DescopeListResponse.class));
  }

  @Override
  public DescopeList loadListByName(String name) throws DescopeException {
    if (StringUtils.isBlank(name)) {
      throw ServerCommonException.invalidArgument("name");
    }
    ApiProxy apiProxy = getApiProxy();
    return toList(
        apiProxy.get(getUri(MANAGEMENT_LIST_LOAD_BY_NAME_LINK + encodePath(name)), DescopeListResponse.class));
  }

  @Override
  public List<DescopeList> loadAllLists() throws DescopeException {
    ApiProxy apiProxy = getApiProxy();
    DescopeListsResponse res = apiProxy.get(getUri(MANAGEMENT_LIST_LOAD_ALL_LINK), DescopeListsResponse.class);
    return res == null || res.getLists() == null ? Collections.emptyList() : res.getLists();
  }

  @Override
  public void importLists(List<DescopeList> lists) throws DescopeException {
    Map<String, Object> request = new HashMap<>();
    if (lists != null) {
      for (DescopeList list : lists) {
        if (list == null) {
          throw ServerCommonException.invalidArgument("lists");
        }
        if (StringUtils.isBlank(list.getName())) {
          throw ServerCommonException.invalidArgument("name");
        }
      }
      request.put("lists", lists);
    }
    ApiProxy apiProxy = getApiProxy();
    apiProxy.post(getUri(MANAGEMENT_LIST_IMPORT_LINK), request, Void.class);
  }

  @Override
  public void addIps(String id, List<String> ips) throws DescopeException {
    updateItems(MANAGEMENT_LIST_ADD_IPS_LINK, id, "ips", ips);
  }

  @Override
  public void removeIps(String id, List<String> ips) throws DescopeException {
    updateItems(MANAGEMENT_LIST_REMOVE_IPS_LINK, id, "ips", ips);
  }

  @Override
  public boolean checkIp(String id, String ip) throws DescopeException {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }
    if (StringUtils.isBlank(ip)) {
      throw ServerCommonException.invalidArgument("ip");
    }
    ApiProxy apiProxy = getApiProxy();
    return exists(apiProxy.post(getUri(MANAGEMENT_LIST_CHECK_IP_LINK), mapOf("id", id, "ip", ip),
        ListCheckResponse.class));
  }

  @Override
  public void addTexts(String id, List<String> texts) throws DescopeException {
    updateItems(MANAGEMENT_LIST_ADD_TEXTS_LINK, id, "texts", texts);
  }

  @Override
  public void removeTexts(String id, List<String> texts) throws DescopeException {
    updateItems(MANAGEMENT_LIST_REMOVE_TEXTS_LINK, id, "texts", texts);
  }

  @Override
  public boolean checkText(String id, String text) throws DescopeException {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }
    Map<String, Object> request = new HashMap<>();
    request.put("id", id);
    addIfNotNull(request, "text", text);
    ApiProxy apiProxy = getApiProxy();
    return exists(apiProxy.post(getUri(MANAGEMENT_LIST_CHECK_TEXT_LINK), request, ListCheckResponse.class));
  }

  @Override
  public boolean checkTexts(String id, List<String> texts, Boolean matchAll) throws DescopeException {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }
    Map<String, Object> request = new HashMap<>();
    request.put("id", id);
    addIfNotNull(request, "texts", texts);
    addIfNotNull(request, "matchAll", matchAll);
    ApiProxy apiProxy = getApiProxy();
    return exists(apiProxy.post(getUri(MANAGEMENT_LIST_CHECK_TEXT_LINK), request, ListCheckResponse.class));
  }

  @Override
  public void clearList(String id) throws DescopeException {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }
    ApiProxy apiProxy = getApiProxy();
    apiProxy.post(getUri(MANAGEMENT_LIST_CLEAR_LINK), mapOf("id", id), Void.class);
  }

  private void updateItems(String path, String id, String key, List<String> items) {
    if (StringUtils.isBlank(id)) {
      throw ServerCommonException.invalidArgument("id");
    }
    if (items == null || items.isEmpty()) {
      throw ServerCommonException.invalidArgument(key);
    }
    ApiProxy apiProxy = getApiProxy();
    apiProxy.post(getUri(path), mapOf("id", (Object) id, key, items), Void.class);
  }

  @SneakyThrows
  private static String encodePath(String segment) {
    return URLEncoder.encode(segment, "UTF-8").replace("+", "%20");
  }

  private static DescopeList toList(DescopeListResponse res) {
    return res == null ? null : res.getList();
  }

  private static boolean exists(ListCheckResponse res) {
    return res != null && Boolean.TRUE.equals(res.getExists());
  }
}
