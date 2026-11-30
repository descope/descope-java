package com.descope.model.sso;

import com.descope.enums.JWTBearerSignAlgorithm;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JWTBearerIssuerSettings {
  private String jwksUri;
  private JWTBearerSignAlgorithm signAlgorithm;
  private String userInfoUri;
  private String externalIdFieldName;
  /**
   * Cross-App Access only: sign in only users who already exist, without creating them.
   */
  private Boolean jitDisabled;
  /**
   * Cross-App Access only: maps assertion claims to user fields.
   */
  private AttributeMapping attributeMapping;
}
