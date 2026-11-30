package com.descope.model.fga;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FGACheckOptions {
  // Fills FGACheckInfo.path for allowed checks
  private boolean computePaths;
  // Fills FGACheckInfo true/false conditions
  private boolean listConditions;
}
