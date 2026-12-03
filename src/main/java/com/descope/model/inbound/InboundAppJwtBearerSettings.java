package com.descope.model.inbound;

import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InboundAppJwtBearerSettings {
  private Map<String, InboundAppIssuerSettings> issuers;
  private String jwtBearerGrantTypeAudienceToUse;
  private String jwtBearerGrantTypeScopeToUse;
  private String jwtBearerGrantTypeCustomClaimsToUse;
}
