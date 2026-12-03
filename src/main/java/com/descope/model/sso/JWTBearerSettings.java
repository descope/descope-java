package com.descope.model.sso;

import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Trusted JWT issuers and the JWT bearer grant configuration.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JWTBearerSettings {
  /** Trusted issuers, keyed by issuer URL. */
  private Map<String, JWTBearerIssuerSettings> issuers;
  private String jwtBearerGrantTypeAudienceToUse;
  private String jwtBearerGrantTypeScopeToUse;
  private String jwtBearerGrantTypeCustomClaimsToUse;
}
