package com.descope.model.inbound;

import com.descope.enums.InboundAppTimeUnit;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InboundAppSessionSettings {
  private Boolean enabled;
  private Integer refreshTokenExpiration;
  private InboundAppTimeUnit refreshTokenExpirationUnit;
  private Integer sessionTokenExpiration;
  private InboundAppTimeUnit sessionTokenExpirationUnit;
  private String userTemplateId;
  private String keyTemplateId;
  private Integer keySessionTokenExpiration;
  private InboundAppTimeUnit keySessionTokenExpirationUnit;
  private Boolean enableInactivity;
  private Integer inactivityTime;
  private InboundAppTimeUnit inactivityTimeUnit;
}
