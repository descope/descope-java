package com.descope.model.notp;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Optional NOTP update user phone settings. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NOTPUpdateOptions {
  private String locale;
  private Boolean failOnConflict;
}
