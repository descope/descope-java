package com.descope.model.sso;

import com.descope.enums.JWTBearerSignAlgorithm;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * The settings of a trusted JWT issuer.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JWTBearerIssuerSettings {
  /** The issuer's JWKS URL. Must not resolve to an internal or private address. */
  private String jwksUri;
  private JWTBearerSignAlgorithm signAlgorithm;
  /** The issuer's user info URL. Must not resolve to an internal or private address. */
  private String userInfoUri;
  private String externalIdFieldName;
  /** Cross-App Access only: sign in only users who already exist, without creating them. */
  private Boolean jitDisabled;
  /** Cross-App Access only: maps the assertion's claims to user fields. */
  private AttributeMapping attributeMapping;
}
