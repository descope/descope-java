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
public class ManagementKeyTagRole {
  // Up to 1000 tags
  private List<String> tags;
  // Up to 100 roles
  private List<String> roles;
}
