package com.descope.model.agentic;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgenticIdentity {
  private AgenticIdentityConsent consent;
  private String agentName;
  private String resourceId;
  private String clientId;
  private String createdBy;
  // Resources the user consented to, set for clients registered through a project-issuer Resource
  private List<String> resourceIds;

  // Kept so that adding resourceIds does not change the existing all-fields constructor
  public AgenticIdentity(AgenticIdentityConsent consent, String agentName, String resourceId, String clientId,
      String createdBy) {
    this(consent, agentName, resourceId, clientId, createdBy, null);
  }
}
