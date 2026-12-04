package com.descope.model.agentic;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RevokeAgenticIdentitiesRequest {
  private String userId;
  private String clientId;
  private String resourceId;
  private String consentId;
}
