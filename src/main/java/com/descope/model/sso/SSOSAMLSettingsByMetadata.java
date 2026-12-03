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
public class SSOSAMLSettingsByMetadata {
  private String idpMetadataUrl;
  private AttributeMapping attributeMapping;
  private List<RoleMapping> roleMappings;
  private String spEncryptionKey;
  private String spSignKey;
  private String subjectNameIdFormat;
  /**
   * Audience values a SAML assertion may carry in place of the tenant's SP entity ID, for an IdP that sends a
   * different audience and can't be changed. Values match exactly, ignoring surrounding whitespace, and an empty
   * string accepts an empty audience. Up to 20 values of up to 1000 characters each.
   *
   * <p>{@code null} (the default) keeps the stored values. Any non-null list replaces them, so an empty list
   * clears them.
   */
  private List<String> acceptedAudiences;
  // NOTICE - the following fields should be overridden only in case of SSO migration,
  //          otherwise, do not modify these fields
  private String spACSUrl;
  private String spEntityId;
  /**
   * Roles given to every user who logs in through this SSO configuration. {@code null} keeps the stored roles; an
   * empty list clears them.
   */
  private List<String> defaultSSORoles;
  /** FGA relations granted per IdP group, keyed by group name. */
  private Map<String, FGAGroupsMapping> fgaMappings;
  @JsonProperty("configFGATenantIDResourcePrefix")
  private String configFGATenantIDResourcePrefix;
  @JsonProperty("configFGATenantIDResourceSuffix")
  private String configFGATenantIDResourceSuffix;
  /** Group names in priority order, the first being the highest. */
  private List<String> groupsPriority;
  /**
   * Optional IdP entity ID, stored with the metadata URL so IdP-initiated login can find the tenant by the SAML
   * response issuer. Normally taken from the metadata.
   */
  private String entityId;
  /** When true, the SAML AuthnRequest is sent to the IdP unsigned. Defaults to false (signed). */
  private Boolean disableSignRequest;
  /**
   * Verify identity only: a login through this SSO configuration creates, updates and signs in no user. Applies to
   * the whole configuration. {@code null} keeps the stored value.
   */
  private Boolean authenticationOnly;
  /**
   * JIT provisioning off: a login through this SSO configuration signs in only users who already exist.
   * {@code null} keeps the stored value.
   */
  private Boolean jitDisabled;
  /**
   * FGA relations granted to every user who logs in through this SSO configuration, used when fgaMappings is empty.
   * {@code null} keeps the stored relations; an empty list clears them.
   */
  private List<FGAGroupsMappingRelation> defaultFgaRelations;
  /** SAML Single Logout through the IdP. {@code null} keeps the stored value. */
  private Boolean singleLogoutEnabled;
  /**
   * The IdP's SingleLogoutService URL (HTTP-Redirect binding). {@code null} keeps the stored value; empty takes it
   * from the IdP metadata.
   */
  private String idpSingleLogoutUrl;

  public SSOSAMLSettingsByMetadata(String idpMetadataUrl, AttributeMapping attributeMapping,
      List<RoleMapping> roleMappings, String spEncryptionKey, String spSignKey, String subjectNameIdFormat,
      String spACSUrl, String spEntityId) {
    this(idpMetadataUrl, attributeMapping, roleMappings, spEncryptionKey, spSignKey, subjectNameIdFormat, null,
        spACSUrl, spEntityId);
  }

  public SSOSAMLSettingsByMetadata(String idpMetadataUrl, AttributeMapping attributeMapping,
      List<RoleMapping> roleMappings, String spEncryptionKey, String spSignKey, String subjectNameIdFormat,
      List<String> acceptedAudiences, String spACSUrl, String spEntityId) {
    this(idpMetadataUrl, attributeMapping, roleMappings, spEncryptionKey, spSignKey, subjectNameIdFormat,
        acceptedAudiences, spACSUrl, spEntityId, null, null, null, null, null, null, null, null, null, null, null,
        null);
  }

  // Tells the server that an empty defaultSSORoles clears the stored roles.
  @JsonProperty(value = "replaceDefaultSSORoles", access = JsonProperty.Access.READ_ONLY)
  private Boolean replaceDefaultSSORoles() {
    return defaultSSORoles != null && defaultSSORoles.isEmpty() ? Boolean.TRUE : null;
  }

  // Tells the server that an empty defaultFgaRelations clears the stored relations.
  @JsonProperty(value = "replaceDefaultFgaRelations", access = JsonProperty.Access.READ_ONLY)
  private Boolean replaceDefaultFgaRelations() {
    return defaultFgaRelations != null && defaultFgaRelations.isEmpty() ? Boolean.TRUE : null;
  }

  // Tells the server that a non-null acceptedAudiences, empty included, replaces the stored values.
  @JsonProperty(value = "replaceAcceptedAudiences", access = JsonProperty.Access.READ_ONLY)
  private Boolean replaceAcceptedAudiences() {
    return acceptedAudiences != null ? Boolean.TRUE : null;
  }
}
