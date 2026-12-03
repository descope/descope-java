package com.descope.model.user.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TrustedDevice {
  String id;
  String name;
  String deviceType;
  String userId;
  /** When the device last signed in, in unix seconds. */
  Long lastLoginTime;
  /** When the device stops being trusted, in unix seconds. */
  Long expirationTime;
  String lastLocation;
}
