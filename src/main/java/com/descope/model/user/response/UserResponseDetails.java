package com.descope.model.user.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserResponseDetails {
  private UserResponse user;
  /** True when the call created the user. */
  private Boolean created;

  // Keeps the constructor callers used before created
  public UserResponseDetails(UserResponse user) {
    this.user = user;
  }
}
