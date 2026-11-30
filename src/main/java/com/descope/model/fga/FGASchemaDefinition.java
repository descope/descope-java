package com.descope.model.fga;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FGASchemaDefinition {
  private String name;
  private List<FGANamespace> namespaces;
  private List<FGACondition> conditions;
}
