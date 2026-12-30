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
public class DescoperCustomTagRole {
  // Custom role name; responses return it normalized
  private String role;
  // 1 to 1000 tag names
  private List<String> tags;
}
