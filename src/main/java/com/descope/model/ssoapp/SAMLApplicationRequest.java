package com.descope.model.ssoapp;

import com.descope.enums.SAMLSignatureAlgorithm;
import com.descope.enums.SAMLSingleLogoutBinding;
import com.descope.enums.SAMLSingleLogoutScope;
import com.descope.enums.SSOAppLogoutPropagation;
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
public class SAMLApplicationRequest {
  /**
   * Optional sso application ID. Will be auto-generated if not given. Must be unique per project.
   */
  private String id;
  /**
   * The sso application's name. Must be unique per project.
   */
  private String name;
  /**
   * Optional sso application description.
   */
  private String description;
  /**
   * Optional set the sso application as enabled or disabled.
   */
  private Boolean enabled;
  /**
   * Optional sso application logo.
   */
  private String logo;
  /**
   * The URL where login page is hosted.
   */
  private String loginPageUrl;
  /**
   * Optional determine if SP info should be automatically fetched from metadata_url
   * or by specified it by the entity_id, acs_url, certificate parameters.
   */
  private Boolean useMetadataInfo;
  /**
   * Optional (must be set if UseMetadataInfo is True) SP metadata url which include all the SP SAML info.
   */
  private String metadataUrl;
  /**
   * Optional (must be set if UseMetadataInfo is False) SP entity id.
   */
  private String entityId;
  /**
   * Optional (must be set if UseMetadataInfo is False) SP ACS (saml callback) url.
   */
  private String acsUrl;
  /**
   * Optional (must be set if UseMetadataInfo is False)SP certificate, relevant only when SAML request must be signed.
   */
  private String certificate;
  /**
   * Optional list of Descope (IdP) attributes to SP mapping.
   */
  private List<SAMLIDPAttributeMappingInfo> attributeMapping;
  /**
   * Optional list of Descope (IdP) roles that will be mapped to SP groups.
   */
  private List<SAMLIDPGroupsMappingInfo> groupsMapping;
  /**
   * Optional list of urls wildcards strings represents the allowed ACS urls that will be accepted while arriving on the
   * SAML request as SP callback urls.
   */
  private List<String> acsAllowedCallbacks;
  /**
   * Optional define the SAML Assertion subject name type, leave empty for using Descope user-id or set to
   * "email"/"phone".
   */
  private String subjectNameIdType;
  /**
   * Optional define the SAML Assertion subject name format, leave empty for using
   * "urn:oasis:names:tc:SAML:1.1:nameid-format:unspecified".
   */
  private String subjectNameIdFormat;
  /**
   * Optional default relay state value that will be used in the SAML request.
   */
  private String defaultRelayState;
  /**
   * Optional determine if the IdP should force the user to re-authenticate.
   */
  private Boolean forceAuthentication;
  /**
   * Optional Target URL to which the user will be redirected upon logout completion.
   */
  private String logoutRedirectURL;
  private String darkLogo;
  private String errorRedirectUrl;
  /**
   * Optional signature algorithm for IdP-initiated flows: sha256, or empty for the default SHA-1.
   */
  private SAMLSignatureAlgorithm defaultSignatureAlgorithm;
  /**
   * This app's custom attribute values, keyed by attribute name.
   */
  private Map<String, Object> customAttributes;
  /**
   * Project-level roles that grant access to this application, in addition to its directly assigned users and
   * tenants. Tenant scoped roles are rejected.
   */
  private List<String> assignedRoleIds;
  /**
   * SAML Single Logout: the SP can log the user out with a signed LogoutRequest, and the app is sent one when a
   * logout reaches the user's apps. An update without it turns it off.
   */
  private Boolean singleLogoutEnabled;
  /**
   * The SP's SingleLogoutService URL. Required when single logout is on and the app is configured manually;
   * empty takes it from the SP metadata.
   */
  private String spSingleLogoutUrl;
  /**
   * The binding of spSingleLogoutUrl. soap needs an https URL. Empty for the default.
   */
  private SAMLSingleLogoutBinding spSingleLogoutBinding;
  /**
   * What a logout the SP starts reaches: none (default) or allApps.
   */
  private SSOAppLogoutPropagation singleLogoutPropagation;
  /**
   * Which sessions a logout the SP starts ends: session (default) or allSessions.
   */
  private SAMLSingleLogoutScope singleLogoutScope;
  /**
   * Whether a force logout of the user sends the app a LogoutRequest. Needs single logout with the soap binding.
   * An update without it turns it off.
   */
  private Boolean notifyOnForceLogout;

  public SAMLApplicationRequest(String id, String name, String description, Boolean enabled, String logo,
      String loginPageUrl, Boolean useMetadataInfo, String metadataUrl, String entityId, String acsUrl,
      String certificate, List<SAMLIDPAttributeMappingInfo> attributeMapping,
      List<SAMLIDPGroupsMappingInfo> groupsMapping, List<String> acsAllowedCallbacks, String subjectNameIdType,
      String subjectNameIdFormat, String defaultRelayState, Boolean forceAuthentication, String logoutRedirectURL) {
    this(id, name, description, enabled, logo, loginPageUrl, useMetadataInfo, metadataUrl, entityId, acsUrl,
        certificate, attributeMapping, groupsMapping, acsAllowedCallbacks, subjectNameIdType, subjectNameIdFormat,
        defaultRelayState, forceAuthentication, logoutRedirectURL, null, null, null, null, null, null, null, null,
        null, null, null);
  }
}
