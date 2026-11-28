package com.descope.model.jwt.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ManagementSignInRequest {
  private String loginId;
  private boolean stepup;
  private boolean mfa;
  private boolean revokeOtherSessions;
  // Not in GenerateJWTSignInRequest; the server drops it
  @JsonIgnore
  private String[] revokeOtherSessionsTypes;
  private Map<String, Object> customClaims;
  private String jwt;
}