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
public class DescoperCustomProjectRole {
  // Custom role name; responses return it normalized
  private String role;
  // 1 to 1000 project IDs
  private List<String> projectIds;
}
