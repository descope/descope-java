package com.descope.model.notp;

import com.descope.model.auth.UpdateOptions;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

/** {@link UpdateOptions} with the fields only the NOTP phone update accepts. */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class NOTPUpdateOptions extends UpdateOptions {
  private String locale;
  private boolean failOnConflict;

  public NOTPUpdateOptions(boolean addToLoginIds, boolean onMergeUseExisting, String locale,
      boolean failOnConflict) {
    super(addToLoginIds, onMergeUseExisting);
    this.locale = locale;
    this.failOnConflict = failOnConflict;
  }
}
