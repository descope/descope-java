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
  /** Optional ID that if given must be unique per project. Will be generated if not given. */
  private String id;
  /** The sso application's name. Must be unique per project. */
  private String name;
  /** Optional sso application description. */
  private String description;
  /** Optional set the sso application as enabled or disabled. */
  private Boolean enabled;
  /** Optional sso application logo. */
  private String logo;
  /** The URL where login page is hosted. */
  private String loginPageUrl;
  /** The WS-Federation realm (the relying party's identifier). */
  private String realm;
  /** The relying party URL the token is sent to. */
  private String replyUrl;
  /** Optional list of Descope (IdP) attributes to relying party mapping. */
  private List<SAMLIDPAttributeMappingInfo> attributeMapping;
  /** Optional list of Descope (IdP) roles that will be mapped to relying party groups. */
  private List<SAMLIDPGroupsMappingInfo> groupsMapping;
  /** Optional determine if the IdP should force the user to re-authenticate. */
  private Boolean forceAuthentication;
  /** Optional target URL to which the user will be redirected upon logout. */
  private String logoutRedirectUrl;
  /** Optional URL to which the user will be redirected on an error. */
  private String errorRedirectUrl;
  /** Optional list of allowed reply URL wildcards. */
  private List<String> replyAllowedCallbacks;
  /** Optional per-app custom attribute values, keyed by attribute name. */
  private Map<String, Object> customAttributes;
  /** Optional sso application logo for dark mode. */
  private String darkLogo;
  /** Optional project-level roles whose holders can access this application. */
  private List<String> assignedRoleIds;
}
