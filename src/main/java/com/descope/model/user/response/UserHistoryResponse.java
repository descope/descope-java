package com.descope.model.user.response;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserHistoryResponse {
  String userId;
  Integer loginTime;
  String city;
  String country;
  String ip;
  /** ID of the tenant selected in this login, empty when none. */
  String selectedTenant;

  // Keeps the previous all-fields constructor
  public UserHistoryResponse(String userId, Integer loginTime, String city, String country, String ip) {
    this(userId, loginTime, city, country, ip, null);
  }

  public Instant getLoginTimeInstant() {
    return Instant.ofEpochSecond(loginTime);
  }
}
