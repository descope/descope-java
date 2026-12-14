package com.descope.model.auth;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateOptions {
  private boolean addToLoginIds;
  private boolean onMergeUseExisting;
  private String locale;
  private boolean failOnConflict;

  public UpdateOptions(boolean addToLoginIds, boolean onMergeUseExisting) {
    this(addToLoginIds, onMergeUseExisting, null, false);
  }
}