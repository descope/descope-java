package com.descope.model.ssoapp;

import com.descope.enums.SSOAppLogoutPropagation;
import com.descope.enums.SSOAppSignatureAlgorithm;
import com.descope.enums.SSOAppSingleLogoutBinding;
import com.descope.enums.SSOAppSingleLogoutScope;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SSOApplicationSAMLSettings {
  private String loginPageUrl;
  private String idpCert;
  private Boolean useMetadataInfo;
  private String metadataUrl;
  private String entityId;
  private String acsUrl;
  private String certificate;
  private List<SAMLIDPAttributeMappingInfo> attributeMapping;
  private List<SAMLIDPGroupsMappingInfo> groupsMapping;
  private String idpMetadataUrl;
  private String idpEntityId;
  private String idpSsoUrl;
  private List<String> acsAllowedCallbacks;
  private String subjectNameIdType;
  private String subjectNameIdFormat;
  private String defaultRelayState;
  private Boolean forceAuthentication;
  private String idpLogoutUrl;
  private String logoutRedirectURL;
  private String idpInitiatedUrl;
  private String errorRedirectUrl;
  /** Signature algorithm of IdP-initiated SAML responses: sha256, or empty for the default SHA-1. */
  private SSOAppSignatureAlgorithm defaultSignatureAlgorithm;
  private Boolean singleLogoutEnabled;
  private String spSingleLogoutUrl;
  private SSOAppSingleLogoutBinding spSingleLogoutBinding;
  private SSOAppLogoutPropagation singleLogoutPropagation;
  private SSOAppSingleLogoutScope singleLogoutScope;
  private Boolean notifyOnForceLogout;

  public SSOApplicationSAMLSettings(String loginPageUrl, String idpCert, Boolean useMetadataInfo, String metadataUrl,
      String entityId, String acsUrl, String certificate, List<SAMLIDPAttributeMappingInfo> attributeMapping,
      List<SAMLIDPGroupsMappingInfo> groupsMapping, String idpMetadataUrl, String idpEntityId, String idpSsoUrl,
      List<String> acsAllowedCallbacks, String subjectNameIdType, String subjectNameIdFormat, String defaultRelayState,
      Boolean forceAuthentication, String idpLogoutUrl, String logoutRedirectURL) {
    this(loginPageUrl, idpCert, useMetadataInfo, metadataUrl, entityId, acsUrl, certificate, attributeMapping,
        groupsMapping, idpMetadataUrl, idpEntityId, idpSsoUrl, acsAllowedCallbacks, subjectNameIdType,
        subjectNameIdFormat, defaultRelayState, forceAuthentication, idpLogoutUrl, logoutRedirectURL, null, null, null,
        null, null, null, null, null, null);
  }
}
