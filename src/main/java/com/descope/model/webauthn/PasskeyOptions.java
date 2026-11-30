package com.descope.model.webauthn;

import com.descope.enums.PasskeyAttestation;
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
public class PasskeyOptions {
  // Used on sign up (attestation) only
  private PasskeyAuthenticatorSelection authenticatorSelection;
  private PasskeyAttestation attestation;
  // Used on sign in (assertion) only
  private PasskeyUserVerification userVerification;
  @JsonProperty("extensionsJSON")
  private String extensionsJSON;
}
