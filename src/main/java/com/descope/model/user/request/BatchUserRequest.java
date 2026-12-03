package com.descope.model.user.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class BatchUserRequest extends UserRequest {
  String loginId;
  String password;
  BatchUserPasswordHashed hashedPassword;
  String seed;
  /** When the user was created, in unix seconds. */
  Integer createdTime;
  BatchUserRecoveryCodes recoveryCodes;

  // Keeps the constructor callers used before seed, createdTime and recoveryCodes
  public BatchUserRequest(String loginId, String password, BatchUserPasswordHashed hashedPassword) {
    this.loginId = loginId;
    this.password = password;
    this.hashedPassword = hashedPassword;
  }
}
