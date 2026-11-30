package com.descope.model.managementkey;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ManagementKeyCreateOptions {
  private String description;
  // Seconds until the key expires
  private Long expiresIn;
  private Long expireTime;
  // IPs or CIDR ranges allowed to use the key
  private List<String> permittedIps;
  private WIFTrustedIssuer trustedIssuer;
}
