package com.descope.model.magiclink.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class VerifyRequest {
  private String token;
  private String pkceVerifier;

  public VerifyRequest(String token) {
    this.token = token;
  }
}
