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
public class ManagementKeyReBac {
  // Only one kind is granted: company roles, otherwise project roles, otherwise tag roles. Up to 100 entries each.
  private List<String> companyRoles;
  private List<ManagementKeyProjectRole> projectRoles;
  private List<ManagementKeyTagRole> tagRoles;
}
