package com.descope.model.jwt.request;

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
public class ApplyJwtTemplateFromLibraryRequest {
  private String libraryEntryId;
  private String nameOverride;
  private String descriptionOverride;
  private List<String> tagsOverride;
  private Map<String, Object> templateOverride;
}
