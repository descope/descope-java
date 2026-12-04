package com.descope.model.agentic;

import com.descope.enums.GovernanceGrantType;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateGovernanceAccessRequestRequest {
  private String requestorUserId;
  private String clientName;
  private String clientType;
  private List<GovernanceGrantType> grantTypes;
  private List<GovernanceAccessRequestTarget> targets;
  private List<String> scopes;
  private String justification;
}
