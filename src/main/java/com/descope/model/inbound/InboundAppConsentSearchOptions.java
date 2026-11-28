package com.descope.model.inbound;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InboundAppConsentSearchOptions {
  private String appId;
  private String userId;
  private String consentId;
  // int32 in the API; the server also parses digit strings
  private String page;
  private String tenantId;
}
