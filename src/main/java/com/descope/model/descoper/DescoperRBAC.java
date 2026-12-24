package com.descope.model.descoper;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DescoperRBAC {
  private Boolean isCompanyAdmin;
  private List<DescoperTagRole> tags;
  private List<DescoperProjectRole> projects;
  // On update, null keeps these (unlike the fields above, which are cleared) and an empty object removes them all
  private DescoperCustomRoles customRoles;

  // Kept so that adding customRoles does not change the existing all-fields constructor
  public DescoperRBAC(Boolean isCompanyAdmin, List<DescoperTagRole> tags, List<DescoperProjectRole> projects) {
    this(isCompanyAdmin, tags, projects, null);
  }
}
