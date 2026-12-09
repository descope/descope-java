package com.descope.model.license;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LicenseResponse {
  private String rateLimitTier;
  private String fgaLicenseType;

  // Keeps the pre-fgaLicenseType all-args constructor available to callers that use it positionally.
  public LicenseResponse(String rateLimitTier) {
    this.rateLimitTier = rateLimitTier;
  }
}
