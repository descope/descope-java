package com.descope.model.managementkey;

import com.descope.enums.TrustedIssuerExpireTimeUnit;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WIFTrustedIssuer {
  private String name;
  private String issuer;
  private Long expireTime;
  private String audience;
  private Map<String, Object> claimFilters;
  private TrustedIssuerExpireTimeUnit expireTimeUnit;
}
