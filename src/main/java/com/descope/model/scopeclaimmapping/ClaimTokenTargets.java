package com.descope.model.scopeclaimmapping;

import com.descope.enums.ClaimTokenTarget;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClaimTokenTargets {
  // Empty means every token
  private List<ClaimTokenTarget> tokens;
}
