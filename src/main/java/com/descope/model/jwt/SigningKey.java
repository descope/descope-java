package com.descope.model.jwt;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@SuppressWarnings("checkstyle:MemberName")
public class SigningKey {
  private String alg;
  private String e;
  private String kid;
  private String kty;
  private String n;
  private String use;
  private String crv;
  private String x;
  private String y;
  private String pub;

  // Keeps the pre-pub all-args constructor available to callers that use it positionally.
  public SigningKey(String alg, String e, String kid, String kty, String n, String use, String crv, String x,
      String y) {
    this(alg, e, kid, kty, n, use, crv, x, y, null);
  }
}
