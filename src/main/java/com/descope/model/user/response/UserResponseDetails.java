package com.descope.model.user.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserResponseDetails {
  private UserResponse user;
  /** Set by create when the user was newly created. */
  private Boolean created;

  // Keeps the old all-args constructor
  public UserResponseDetails(UserResponse user) {
    this(user, null);
  }
}
