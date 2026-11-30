package com.descope.model.ssoapp;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SSOApplicationAddSecretResponse {
  private SSOApplicationSecret meta;
  /**
   * The new secret in cleartext, returned only once.
   */
  @ToString.Exclude
  private String cleartext;
}
