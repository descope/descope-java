package com.descope.model.password;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthenticationPasswordReplaceRequestBody {
  private String loginId;
  private String oldPassword;
  private String newPassword;
  private Boolean revokeOtherSessions;
  private List<String> revokeOtherSessionsTypes;

  public AuthenticationPasswordReplaceRequestBody(String loginId, String oldPassword, String newPassword) {
    this(loginId, oldPassword, newPassword, null, null);
  }
}
