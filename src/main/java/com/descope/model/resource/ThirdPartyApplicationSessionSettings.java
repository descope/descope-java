package com.descope.model.resource;

import com.descope.enums.SessionTimeUnit;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ThirdPartyApplicationSessionSettings {
  private Boolean enabled;
  private Integer refreshTokenExpiration;
  private SessionTimeUnit refreshTokenExpirationUnit;
  private Integer sessionTokenExpiration;
  private SessionTimeUnit sessionTokenExpirationUnit;
  private String userTemplateId;
  private String keyTemplateId;
  private Integer keySessionTokenExpiration;
  private SessionTimeUnit keySessionTokenExpirationUnit;
  // Custom mode only (enabled=true)
  private Boolean enableInactivity;
  private Integer inactivityTime;
  private SessionTimeUnit inactivityTimeUnit;
}
