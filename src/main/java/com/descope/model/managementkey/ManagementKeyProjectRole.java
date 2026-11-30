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
public class ManagementKeyProjectRole {
  // Up to 10000 project IDs
  private List<String> projectIds;
  // Up to 100 roles
  private List<String> roles;
}
