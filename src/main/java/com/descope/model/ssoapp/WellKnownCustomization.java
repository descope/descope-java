package com.descope.model.ssoapp;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WellKnownCustomization {
  private String id;
  @JsonSerialize(using = ToStringSerializer.class)
  private Long version;
  private List<String> hiddenFields;
  private Map<String, WellKnownValueList> removedValues;
  private WellKnownValueDelta scopesSupported;
  private WellKnownValueDelta claimsSupported;
  /**
   * Applies the customization to the served documents. Off by default.
   */
  private Boolean enabled;
}
