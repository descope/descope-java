package com.descope.model.jwt;

import com.descope.enums.JwtTemplateAuthSchema;
import com.descope.enums.JwtTemplateEmptyClaimPolicy;
import com.descope.enums.JwtTemplateIssuerType;
import com.descope.enums.JwtTemplateType;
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
public class JwtTemplate {
  private String id;
  private String name;
  private String description;
  // Claim names to claim values
  private Map<String, Object> template;
  private String source;
  private List<String> tags;
  private JwtTemplateAuthSchema authSchema;
  private JwtTemplateType type;
  private Boolean conformanceIssuer;
  private Boolean autoDCT;
  private Boolean enforceIssuer;
  private JwtTemplateEmptyClaimPolicy emptyClaimPolicy;
  private Boolean overrideSubject;
  private JwtTemplateIssuerType issuerType;
  private Boolean omitCustomClaimsFromDSR;
  private Boolean addJti;
  private Boolean excludePermissions;
}
