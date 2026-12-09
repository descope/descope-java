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
}
