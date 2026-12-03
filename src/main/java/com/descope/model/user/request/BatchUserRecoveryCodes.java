package com.descope.model.user.request;

import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Pre-hashed recovery codes to import with a user, stored as given. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BatchUserRecoveryCodes {
  byte[] salt;
  Map<String, Boolean> codes;
}
