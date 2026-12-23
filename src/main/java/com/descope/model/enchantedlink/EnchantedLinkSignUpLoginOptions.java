package com.descope.model.enchantedlink;

import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EnchantedLinkSignUpLoginOptions {
  private Map<String, Object> customClaims;
  private Map<String, String> templateOptions;
  private String locale;
  // Base64-encoded SHA-256 digest of the verifier's 32 raw bytes, not of its encoded string
  private String pkceChallenge;
  private String templateId;
  private String tenantId;
}
