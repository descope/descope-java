package com.descope.model.mgmt;

import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Tenants with their roles, built with {@code MgmtUtils.createAssociatedTenantList}. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AssociatedTenantList {
  private List<Map<String, Object>> items;
}
