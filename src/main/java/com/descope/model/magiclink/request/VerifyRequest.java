package com.descope.model.magiclink.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class VerifyRequest {
  private String token;
  /** Base64-encoded PKCE verifier. */
  private String pkceVerifier;

  public VerifyRequest(String token) {
    this(token, null);
  }
}
