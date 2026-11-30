package com.descope.model.ssoapp;

import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WSFedApplicationRequest {
  /**
   * Optional ID that if given must be unique per project. Will be generated if not given.
   */
  private String id;
  /**
   * The sso application's name. Must be unique per project.
   */
  private String name;
  private String description;
  private Boolean enabled;
  private String logo;
  private String darkLogo;
  /**
   * The URL where login page is hosted.
   */
  private String loginPageUrl;
  /**
   * The WS-Federation realm (wtrealm) of the relying party.
   */
  private String realm;
  /**
   * The relying party URL the token is posted to.
   */
  private String replyUrl;
  /**
   * Optional list of URL wildcards accepted as reply URLs.
   */
  private List<String> replyAllowedCallbacks;
  /**
   * Optional list of Descope (IdP) attributes to relying party mapping.
   */
  private List<SAMLIDPAttributeMappingInfo> attributeMapping;
  /**
   * Optional list of Descope (IdP) roles that will be mapped to relying party groups.
   */
  private List<SAMLIDPGroupsMappingInfo> groupsMapping;
  private Boolean forceAuthentication;
  private String logoutRedirectUrl;
  private String errorRedirectUrl;
  /**
   * This app's custom attribute values, keyed by attribute name.
   */
  private Map<String, Object> customAttributes;
  /**
   * Project-level roles that grant access to this application, in addition to its directly assigned users and
   * tenants. Tenant scoped roles are rejected.
   */
  private List<String> assignedRoleIds;
}
