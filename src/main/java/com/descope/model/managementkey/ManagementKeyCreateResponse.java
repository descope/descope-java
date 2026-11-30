package com.descope.model.managementkey;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ManagementKeyCreateResponse {
  // The key's secret, returned only on creation
  @ToString.Exclude
  private String cleartext;
  private ManagementKey key;
}
