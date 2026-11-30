package com.descope.model.managementkey;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ManagementKeyCreateResponse {
  // The key's secret, returned only on creation
  private String cleartext;
  private ManagementKey key;
}
