package com.descope.utils;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import java.io.IOException;
import java.time.Instant;
import org.apache.commons.lang3.StringUtils;

// Reads uint64 epoch seconds, sent as a JSON string or number
public class EpochSecondsToInstantDeserializer extends StdDeserializer<Instant> {

  public EpochSecondsToInstantDeserializer() {
    super(Instant.class);
  }

  @Override
  public Instant deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
    if (!p.currentToken().isScalarValue()) {
      return (Instant) ctxt.handleUnexpectedToken(Instant.class, p);
    }
    final String value = p.getValueAsString();
    if (StringUtils.isBlank(value)) {
      return null;
    }
    try {
      return Instant.ofEpochSecond(Long.parseLong(value.trim()));
    } catch (NumberFormatException e) {
      return (Instant) ctxt.handleWeirdStringValue(Instant.class, value, "expected epoch seconds");
    }
  }
}
