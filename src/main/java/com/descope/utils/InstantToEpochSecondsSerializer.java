package com.descope.utils;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.std.StdSerializer;
import java.io.IOException;
import java.time.Instant;

// Writes epoch seconds as a JSON string, the form the server sends uint64 times in
public class InstantToEpochSecondsSerializer extends StdSerializer<Instant> {

  public InstantToEpochSecondsSerializer() {
    super(Instant.class);
  }

  @Override
  public void serialize(Instant value, JsonGenerator gen, SerializerProvider provider) throws IOException {
    gen.writeString(Long.toString(value.getEpochSecond()));
  }
}
