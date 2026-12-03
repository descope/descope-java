package com.descope.model.authaccess;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthAccessCondition {
  // One of request.ip, request.country, request.asn, user.email, user.emailDomain, user.loginId and user.phone
  private String key;
  // One of equal, notEqual, in, notIn, inCidr and notInCidr
  private String operator;
  // In canonical form; equal, notEqual, inCidr and notInCidr take exactly one
  private List<String> values;
}
