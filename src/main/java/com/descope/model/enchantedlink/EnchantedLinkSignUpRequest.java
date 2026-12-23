package com.descope.model.enchantedlink;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EnchantedLinkSignUpRequest {
  private String email;
  private String phone;
  private String loginId;
  private EnchantedLinkSignUpUser user;
  private String redirectUrl;
  private String providerId;
  private String templateId;
  private EnchantedLinkSignUpLoginOptions loginOptions;
}
