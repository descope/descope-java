package com.descope.model.agentic;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgenticIdentityConsent {
  private String id;
  private String appId;
  private String userId;
  private List<String> scopes;
  private String grantedBy;
  private Integer createdTime;
  private String tenantId;
  @JsonProperty("ExpireTime")
  private Integer expireTime;
  private Integer modifiedTime;
  private String authMethod;
  private Boolean blocked;
}
