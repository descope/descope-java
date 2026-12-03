package com.descope.model.outbound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import org.junit.jupiter.api.Test;

public class OutboundAppTokenTest {

  // A token saved with Jackson and read back keeps its times, so a cached token's expiry stays right
  @Test
  public void testTimesRoundTripInEpochSeconds() throws JsonProcessingException {
    final ObjectMapper mapper = new ObjectMapper();
    final OutboundAppToken token = mapper.readValue(
        "{\"accessTokenExpiry\":\"1700000000\",\"lastRefreshTime\":\"1690000000\"}", OutboundAppToken.class);
    final OutboundAppToken readBack = mapper.readValue(mapper.writeValueAsString(token), OutboundAppToken.class);
    assertEquals(Instant.ofEpochSecond(1700000000L), readBack.getAccessTokenExpiry());
    assertEquals(Instant.ofEpochSecond(1690000000L), readBack.getLastRefreshTime());
  }
}
