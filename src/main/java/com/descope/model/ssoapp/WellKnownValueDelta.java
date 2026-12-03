package com.descope.model.ssoapp;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Values advertised in addition to, or removed from, the base list.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WellKnownValueDelta {
  /** Up to 100 values. */
  private List<String> extra;
  /** Up to 100 values. */
  private List<String> excluded;
}
