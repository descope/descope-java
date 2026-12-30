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
public class DescoperCustomRoles {
  // Up to 1000
  private List<DescoperCustomProjectRole> projects;
  // Up to 1000
  private List<DescoperCustomTagRole> tags;
}
