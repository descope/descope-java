package com.descope.model.sso;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * The FGA relations granted to the users of an IdP group.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FGAGroupsMapping {
  private List<FGAGroupsMappingRelation> relations;
}
