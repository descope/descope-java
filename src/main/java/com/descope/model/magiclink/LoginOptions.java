package com.descope.model.magiclink;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginOptions {
  private boolean stepup;
  private boolean mfa;
  private Map<String, Object> customClaims;
  private Map<String, String> templateOptions;
  private boolean revokeOtherSessions;
  private String[] revokeOtherSessionsTypes;
  // Not a wire field: callers pass it as the bearer or a request field
  @JsonIgnore
  private String jwt;
  private String locale;
  private String templateId;

  public LoginOptions(boolean stepup, boolean mfa, Map<String, Object> customClaims,
                      Map<String, String> templateOptions) {
    this.stepup = stepup;
    this.mfa = mfa;
    this.customClaims = customClaims;
    this.templateOptions = templateOptions;
  }

  public LoginOptions(boolean stepup, boolean mfa, Map<String, Object> customClaims,
                      Map<String, String> templateOptions, boolean revokeOtherSessions,
                      String[] revokeOtherSessionsTypes, String jwt) {
    this.stepup = stepup;
    this.mfa = mfa;
    this.customClaims = customClaims;
    this.templateOptions = templateOptions;
    this.revokeOtherSessions = revokeOtherSessions;
    this.revokeOtherSessionsTypes = revokeOtherSessionsTypes;
    this.jwt = jwt;
  }

  @JsonIgnore
  public boolean isJWTRequired() {
    return this.isStepup() || this.isMfa();
  }
}
