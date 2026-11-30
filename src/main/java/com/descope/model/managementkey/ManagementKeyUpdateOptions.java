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
public class ManagementKeyUpdateOptions {
  // IPs or CIDR ranges allowed to use the key
  private List<String> permittedIps;
  // Replaces the key's roles without rotating its secret; null keeps the current roles
  private ManagementKeyReBac reBac;
  private WIFTrustedIssuer trustedIssuer;
}
