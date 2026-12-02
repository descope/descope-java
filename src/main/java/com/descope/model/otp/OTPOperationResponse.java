package com.descope.model.otp;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OTPOperationResponse {
  // Set for email; maskedPhone for the other methods
  private String maskedEmail;
  private String maskedPhone;
  private Integer verificationAttempts;
}
