package com.descope.model.sso;

import com.fasterxml.jackson.annotation.JsonProperty;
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
public class SSOSAMLSettingsResponse {
  private String idpEntityId;
  private String idpSSOUrl;
  private String idpCertificate;
  private String idpMetadataUrl;
  private String spEntityId;
  private String spACSUrl;
  private String spCertificate;
  private AttributeMapping attributeMapping;
  private List<GroupsMapping> groupsMapping;
  private String redirectUrl;
  private String spSignCertificate;
  private String subjectNameIdFormat;
  private List<String> acceptedAudiences;
  private List<String> defaultSSORoles;
  private Map<String, FGAGroupsMapping> fgaMappings;
  @JsonProperty("providerID")
  private String providerID;
  @JsonProperty("scimProviderID")
  private String scimProviderID;
  @JsonProperty("configFGATenantIDResourcePrefix")
  private String configFGATenantIDResourcePrefix;
  @JsonProperty("configFGATenantIDResourceSuffix")
  private String configFGATenantIDResourceSuffix;
  private List<String> idpAdditionalCertificates;
  private List<String> groupsPriority;
  /** Epoch seconds of the last successful SSO test login. */
  private Integer lastSuccessTestTime;
  private Boolean disableSignRequest;
  private List<FGAGroupsMappingRelation> defaultFgaRelations;
  private Boolean singleLogoutEnabled;
  private String idpSingleLogoutUrl;
  /** Descope's SAML single logout URL for this configuration, to set in the IdP. */
  private String spSingleLogoutUrl;

  public SSOSAMLSettingsResponse(String idpEntityId, String idpSSOUrl, String idpCertificate, String idpMetadataUrl,
      String spEntityId, String spACSUrl, String spCertificate, AttributeMapping attributeMapping,
      List<GroupsMapping> groupsMapping, String redirectUrl, String spSignCertificate, String subjectNameIdFormat,
      List<String> acceptedAudiences) {
    this(idpEntityId, idpSSOUrl, idpCertificate, idpMetadataUrl, spEntityId, spACSUrl, spCertificate,
        attributeMapping, groupsMapping, redirectUrl, spSignCertificate, subjectNameIdFormat, acceptedAudiences, null,
        null, null, null, null, null, null, null, null, null, null, null, null, null);
  }
}
