package com.descope.model.enchantedlink;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EnchantedLinkSignUpUser {
  // Used only when the loginId parameter is blank
  private String loginId;
  private String name;
  private String email;
  private String phone;
  private String givenName;
  private String middleName;
  private String familyName;
  private String recoveryEmail;
  private String recoveryPhone;
}
