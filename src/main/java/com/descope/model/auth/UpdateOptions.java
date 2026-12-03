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
  // Sent by enchanted link and magic link updates only
  private String providerId;
  private String templateId;
  private String locale;
  private Boolean failOnConflict;

  public UpdateOptions(boolean addToLoginIds, boolean onMergeUseExisting) {
    this.addToLoginIds = addToLoginIds;
    this.onMergeUseExisting = onMergeUseExisting;
  }
}