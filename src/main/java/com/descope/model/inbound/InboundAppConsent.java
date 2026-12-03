package com.descope.model.inbound;

import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InboundAppConsent {
  private String id;
  private String appId;
  private String userId;
  private String []scopes;
  private String grantedBy;
  private long createdTime;
  private String tenantId;
  // Epoch seconds, 0 means never
  @JsonAlias("ExpireTime")
  private Long expireTime;
  private Long modifiedTime;
  // "idJag" for a Cross-App Access identity
  private String authMethod;
  private Boolean blocked;

  public InboundAppConsent(String id, String appId, String userId, String[] scopes, String grantedBy,
      long createdTime, String tenantId) {
    this.id = id;
    this.appId = appId;
    this.userId = userId;
    this.scopes = scopes;
    this.grantedBy = grantedBy;
    this.createdTime = createdTime;
    this.tenantId = tenantId;
  }
}

