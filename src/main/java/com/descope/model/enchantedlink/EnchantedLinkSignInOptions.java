package com.descope.model.enchantedlink;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Sign-in request fields sent next to the login options. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EnchantedLinkSignInOptions {
  private String providerId;
  private String ssoAppId;
  private Boolean useRecovery;
}
