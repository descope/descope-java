package com.descope.model.user.response;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProviderTokenResponse {
  String provider;
  String providerUserId;
  String accessToken;
  Long expiration;
  List<String> scopes;
  /** Set only when the token was requested with its refresh token. */
  String refreshToken;

  // Keeps the constructor callers used before refreshToken
  public ProviderTokenResponse(String provider, String providerUserId, String accessToken, Long expiration,
      List<String> scopes) {
    this.provider = provider;
    this.providerUserId = providerUserId;
    this.accessToken = accessToken;
    this.expiration = expiration;
    this.scopes = scopes;
  }
}
