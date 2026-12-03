package com.descope.model.outbound;

import com.descope.utils.EpochSecondsToInstantDeserializer;
import com.descope.utils.InstantToEpochSecondsSerializer;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import java.time.Instant;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OutboundAppToken {
  private String id;
  private String appId;
  private String userId;
  private String tokenSub;
  private String accessToken;
  private String accessTokenType;
  @JsonSerialize(using = InstantToEpochSecondsSerializer.class)
  @JsonDeserialize(using = EpochSecondsToInstantDeserializer.class)
  private Instant accessTokenExpiry;
  private boolean hasRefreshToken;
  private String refreshToken;
  @JsonSerialize(using = InstantToEpochSecondsSerializer.class)
  @JsonDeserialize(using = EpochSecondsToInstantDeserializer.class)
  private Instant lastRefreshTime;
  private String lastRefreshError;
  private List<String> scopes;
  private String tenantId;
  private String grantedBy;
  private String externalIdentifier;
  @JsonSerialize(using = ToStringSerializer.class)
  private Long refreshTokenExpiry;

  // Keeps the pre-tenantId all-args constructor available to callers that use it positionally.
  public OutboundAppToken(String id, String appId, String userId, String tokenSub, String accessToken,
      String accessTokenType, Instant accessTokenExpiry, boolean hasRefreshToken, String refreshToken,
      Instant lastRefreshTime, String lastRefreshError, List<String> scopes) {
    this(id, appId, userId, tokenSub, accessToken, accessTokenType, accessTokenExpiry, hasRefreshToken,
        refreshToken, lastRefreshTime, lastRefreshError, scopes, null, null, null, null);
  }
}