package com.descope.model.outbound;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FetchOutboundAppUserTokenRequest {
  private String appId;
  private String userId;
  private List<String> scopes;
  private FetchOutboundAppTokenOptions options;
  private String tenantId;
  private String externalIdentifier;

  // Keeps the pre-tenantId all-args constructor available to callers that use it positionally.
  public FetchOutboundAppUserTokenRequest(String appId, String userId, List<String> scopes,
      FetchOutboundAppTokenOptions options) {
    this(appId, userId, scopes, options, null, null);
  }
}
