package com.descope.model.webauthn;

import com.descope.enums.PasskeyAuthenticatorAttachment;
import com.descope.enums.PasskeyRequireResidentKey;
import com.descope.enums.PasskeyResidentKey;
import com.descope.enums.PasskeyUserVerification;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PasskeyAuthenticatorSelection {
  private PasskeyAuthenticatorAttachment authenticatorAttachment;
  private PasskeyRequireResidentKey requireResidentKey;
  private PasskeyResidentKey residentKey;
  private PasskeyUserVerification userVerification;
  @JsonProperty("extensionsJSON")
  private String extensionsJson;
}
