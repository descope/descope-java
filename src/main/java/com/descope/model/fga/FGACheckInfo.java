package com.descope.model.fga;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FGACheckInfo {
  private boolean direct;
  private boolean conditional;
  private List<String> missingContext;
  private String conditionalErr;
  private boolean factUsed;
  private FGACheckPath path;
  private List<Integer> trueConditions;
  private List<Integer> falseConditions;
  // Copied from the check response
  @JsonIgnore
  private String schemaVersion;

  public FGACheckInfo(boolean direct, boolean conditional, List<String> missingContext, String conditionalErr,
      boolean factUsed) {
    this.direct = direct;
    this.conditional = conditional;
    this.missingContext = missingContext;
    this.conditionalErr = conditionalErr;
    this.factUsed = factUsed;
  }
}
