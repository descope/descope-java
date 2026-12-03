package com.descope.model.descoper;

import com.descope.enums.DescoperRole;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DescoperTagRole {
  // Tag names, without the company ID prefix
  private List<String> tags;
  private DescoperRole role;
}
