package com.descope.sdk.auth.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.descope.client.Config;
import com.descope.client.DescopeClient;
import com.descope.exception.ClientFunctionalException;
import com.descope.exception.DescopeException;
import com.descope.exception.ServerCommonException;
import com.descope.model.client.Client;
import com.descope.model.jwt.SigningKey;
import com.descope.model.jwt.response.SigningKeysResponse;
import com.descope.proxy.ApiProxy;
import com.descope.proxy.impl.ApiProxyBuilder;
import com.descope.sdk.auth.AuthenticationService;
import com.descope.utils.JwtUtils;
import com.descope.utils.MlDsa44;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.InvalidKeyException;
import io.jsonwebtoken.security.Keys;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.security.interfaces.ECPublicKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;
import org.bouncycastle.jcajce.interfaces.MLDSAPublicKey;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

class KeyProviderTest {
  private static KeyPair rsaPair;
  private static KeyPair p256Pair;
  private static KeyPair p384Pair;
  private static final BouncyCastleProvider BC = new BouncyCastleProvider();
  private static KeyPair mlDsaPair;

  @BeforeAll
  static void generateKeys() throws Exception {
    KeyPairGenerator rsa = KeyPairGenerator.getInstance("RSA");
    rsa.initialize(2048);
    rsaPair = rsa.generateKeyPair();
    p256Pair = generateEcPair("secp256r1");
    p384Pair = generateEcPair("secp384r1");
    mlDsaPair = KeyPairGenerator.getInstance(MlDsa44.ALGORITHM, BC).generateKeyPair();
  }

  private static KeyPair generateEcPair(String curveName) throws Exception {
    KeyPairGenerator ec = KeyPairGenerator.getInstance("EC");
    ec.initialize(new ECGenParameterSpec(curveName));
    return ec.generateKeyPair();
  }

  private static String encodeFixedLength(BigInteger value, int length) {
    byte[] raw = value.toByteArray();
    byte[] padded = new byte[length];
    int copied = Math.min(raw.length, length);
    System.arraycopy(raw, raw.length - copied, padded, length - copied, copied);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(padded);
  }

  private static String encodeMinimal(BigInteger value) {
    return Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray());
  }

  private static SigningKey rsaJwk(String keyId) {
    RSAPublicKey publicKey = (RSAPublicKey) rsaPair.getPublic();
    return SigningKey.builder().kid(keyId).kty("RSA").alg("RS256")
        .n(encodeMinimal(publicKey.getModulus()))
        .e(encodeMinimal(publicKey.getPublicExponent()))
        .build();
  }

  private static SigningKey ecJwk(String keyId, KeyPair pair, String curve, int coordinateLength) {
    ECPublicKey publicKey = (ECPublicKey) pair.getPublic();
    return SigningKey.builder().kid(keyId).kty("EC").crv(curve)
        .x(encodeFixedLength(publicKey.getW().getAffineX(), coordinateLength))
        .y(encodeFixedLength(publicKey.getW().getAffineY(), coordinateLength))
        .build();
  }

  private static <T> T withJwks(Supplier<T> call, SigningKey... jwks) {
    ApiProxy proxy = mock(ApiProxy.class);
    when(proxy.get(any(), eq(SigningKeysResponse.class)))
        .thenReturn(new SigningKeysResponse(Arrays.asList(jwks)));
    try (MockedStatic<ApiProxyBuilder> builder = mockStatic(ApiProxyBuilder.class)) {
      builder.when(() -> ApiProxyBuilder.buildProxy(any(), any())).thenReturn(proxy);
      return call.get();
    }
  }

  private static Map<String, Key> loadKeysFromJwks(SigningKey... jwks) {
    return withJwks(() -> KeyProvider.getKeys("P123", "https://api.descope.com", mock(Client.class)), jwks);
  }

  private static Jws<Claims> parseThroughSdk(String jwt, SigningKey... jwks) {
    Client client = Client.builder().projectId("P123").uri("https://api.descope.com").build();
    return withJwks(() -> JwtUtils.getClaimsJws(jwt, client), jwks);
  }

  private static String signedToken(String keyId, KeyPair signer) {
    return Jwts.builder().subject("user").header().keyId(keyId).and().signWith(signer.getPrivate()).compact();
  }

  @Test
  void rsaKeyPublishedForPs256ValidatesPs256() {
    String jwt = Jwts.builder().subject("user").header().keyId("rsa").and()
        .signWith(rsaPair.getPrivate(), Jwts.SIG.PS256).compact();
    SigningKey jwk = rsaJwk("rsa");
    jwk.setAlg("PS256");
    assertEquals("user", parseThroughSdk(jwt, jwk).getPayload().getSubject());
  }

  @Test
  void tokenAlgOtherThanTheJwkAlgIsRejected() {
    String ps256 = Jwts.builder().subject("user").header().keyId("rsa").and()
        .signWith(rsaPair.getPrivate(), Jwts.SIG.PS256).compact();
    String rs384 = Jwts.builder().subject("user").header().keyId("rsa").and()
        .signWith(rsaPair.getPrivate(), Jwts.SIG.RS384).compact();
    assertThrows(ClientFunctionalException.class, () -> parseThroughSdk(ps256, rsaJwk("rsa")));
    assertThrows(ClientFunctionalException.class, () -> parseThroughSdk(rs384, rsaJwk("rsa")));
  }

  @Test
  void unsignedTokenIsRejected() {
    String jwt = Jwts.builder().subject("user").header().keyId("rsa").and().compact();
    assertThrows(ClientFunctionalException.class, () -> parseThroughSdk(jwt, rsaJwk("rsa")));
  }

  @Test
  void hs256KeyedWithTheRsaPublicKeyIsRejected() {
    String jwt = Jwts.builder().subject("user").header().keyId("rsa").and()
        .signWith(Keys.hmacShaKeyFor(rsaPair.getPublic().getEncoded()), Jwts.SIG.HS256).compact();
    assertThrows(ClientFunctionalException.class, () -> parseThroughSdk(jwt, rsaJwk("rsa")));
  }

  @Test
  void mlDsa44TokenValidates() {
    Jws<Claims> claims = parseThroughSdk(mlDsaToken("mldsa", futureExp()), rsaJwk("rsa"), mlDsaJwk("mldsa"));
    assertEquals(MlDsa44.ALGORITHM, claims.getHeader().getAlgorithm());
    assertEquals("user", claims.getPayload().getSubject());
  }

  @Test
  void mlDsa44TokenWithBadSignatureOrExpiredIsRejected() {
    String jwt = mlDsaToken("mldsa", futureExp());
    int dot = jwt.lastIndexOf('.');
    byte[] signature = Base64.getUrlDecoder().decode(jwt.substring(dot + 1));
    signature[0] ^= 1;
    String tampered = jwt.substring(0, dot + 1) + Base64.getUrlEncoder().withoutPadding().encodeToString(signature);
    assertThrows(ClientFunctionalException.class, () -> parseThroughSdk(tampered, mlDsaJwk("mldsa")));
    String expired = mlDsaToken("mldsa", System.currentTimeMillis() / 1000 - 60);
    assertThrows(ClientFunctionalException.class, () -> parseThroughSdk(expired, mlDsaJwk("mldsa")));
  }

  @Test
  void mlDsa44AndRs256TokensWithEachOthersKidAreRejected() {
    String mlDsaWithRsaKid = mlDsaToken("rsa", futureExp());
    String rsaWithMlDsaKid = signedToken("mldsa", rsaPair);
    assertThrows(ClientFunctionalException.class,
        () -> parseThroughSdk(mlDsaWithRsaKid, rsaJwk("rsa"), mlDsaJwk("mldsa")));
    assertThrows(ClientFunctionalException.class,
        () -> parseThroughSdk(rsaWithMlDsaKid, rsaJwk("rsa"), mlDsaJwk("mldsa")));
  }

  @Test
  void keysWithoutAJwkAlgOnlyVerifyTheirOwnKeyType() {
    SigningKey algLessRsa = rsaJwk("rsa");
    algLessRsa.setAlg(null);
    String mlDsaWithRsaKid = mlDsaToken("rsa", futureExp());
    ClientFunctionalException e = assertThrows(ClientFunctionalException.class,
        () -> parseThroughSdk(mlDsaWithRsaKid, algLessRsa));
    Throwable cause = e;
    while (cause != null && !(cause instanceof InvalidKeyException)) {
      cause = cause.getCause();
    }
    assertNotNull(cause, "an ML-DSA-44 token must be refused by the ML-DSA-44 key type check");

    Client pinnedMlDsa = Client.builder().projectId("P123").providedKey(mlDsaPair.getPublic()).build();
    String rs256 = signedToken("mldsa", rsaPair);
    assertThrows(ClientFunctionalException.class, () -> JwtUtils.getClaimsJws(rs256, pinnedMlDsa));
    assertEquals("user", JwtUtils.getClaimsJws(mlDsaToken("mldsa", futureExp()), pinnedMlDsa)
        .getPayload().getSubject());
  }

  @Test
  void mlDsaKeysAreSkippedWhenBouncyCastleLacksMlDsa() {
    try (MockedStatic<MlDsa44> mlDsa = mockStatic(MlDsa44.class, CALLS_REAL_METHODS)) {
      mlDsa.when(() -> MlDsa44.publicKey(any())).thenThrow(new NoSuchFieldError("id_ml_dsa_44"));
      assertEquals(Collections.singleton("rsa"), loadKeysFromJwks(mlDsaJwk("mldsa"), rsaJwk("rsa")).keySet());
    }
  }

  @Test
  void configuredMlDsa44PublicKeyValidatesSessionTokens() throws IOException {
    String publicKey = new ObjectMapper().writeValueAsString(mlDsaJwk("mldsa"));
    AuthenticationService auth = new DescopeClient(Config.builder()
        .projectId("P123456789012345678901234567").publicKey(publicKey).build())
        .getAuthenticationServices().getAuthService();
    assertEquals("user", auth.validateSessionWithToken(mlDsaToken("mldsa", futureExp())).getId());
    String rs256 = Jwts.builder().subject("user").claim("drn", "DS").header().keyId("mldsa").and()
        .signWith(rsaPair.getPrivate()).compact();
    assertThrows(ClientFunctionalException.class, () -> auth.validateSessionWithToken(rs256));
  }

  @Test
  void configuredMlDsa44PublicKeyNeedsBouncyCastleWithMlDsa() throws IOException {
    Config config = Config.builder().projectId("P123456789012345678901234567")
        .publicKey(new ObjectMapper().writeValueAsString(mlDsaJwk("mldsa"))).build();
    try (MockedStatic<MlDsa44> mlDsa = mockStatic(MlDsa44.class, CALLS_REAL_METHODS)) {
      mlDsa.when(() -> MlDsa44.publicKey(any())).thenThrow(new NoSuchFieldError("id_ml_dsa_44"));
      ServerCommonException e = assertThrows(ServerCommonException.class, () -> new DescopeClient(config));
      assertTrue(e.getMessage().contains("BouncyCastle 1.79"));
    }
  }

  @Test
  void akpKeysForOtherAlgsOrOfTheWrongSizeAreSkipped() {
    SigningKey otherAlg = mlDsaJwk("other");
    otherAlg.setAlg("ML-DSA-65");
    SigningKey wrongSize = mlDsaJwk("short");
    wrongSize.setPub(wrongSize.getPub().substring(8));
    Map<String, Key> keys = loadKeysFromJwks(otherAlg, wrongSize, mlDsaJwk("mldsa"));
    assertEquals(Collections.singleton("mldsa"), keys.keySet());
  }

  @Test
  void v3NotFoundFallsBackToV2() throws IOException {
    try (KeysServer server = new KeysServer(404, "<html><body>404 Not Found</body></html>", keySet(rsaJwk("rsa")))) {
      assertEquals("user", JwtUtils.getClaimsJws(signedToken("rsa", rsaPair), server.client())
          .getPayload().getSubject());
      assertEquals(Arrays.asList("/v3/keys/P123", "/v2/keys/P123"), server.paths);
    }
  }

  @Test
  void v3HtmlPageFallsBackToV2() throws IOException {
    try (KeysServer server = new KeysServer(200, "<!doctype html><html></html>", keySet(rsaJwk("rsa")))) {
      assertEquals("user", JwtUtils.getClaimsJws(signedToken("rsa", rsaPair), server.client())
          .getPayload().getSubject());
      assertEquals(Arrays.asList("/v3/keys/P123", "/v2/keys/P123"), server.paths);
    }
  }

  @Test
  void v3ServerErrorOrEmptyKeySetDoesNotFallBack() throws IOException {
    try (KeysServer server = new KeysServer(500, "{\"errorCode\":\"E000000\"}", keySet(rsaJwk("rsa")))) {
      assertThrows(DescopeException.class, () -> server.client().getKey("rsa"));
      assertEquals(Collections.singletonList("/v3/keys/P123"), server.paths);
    }
    try (KeysServer server = new KeysServer(200, "{\"keys\":[]}", keySet(rsaJwk("rsa")))) {
      assertThrows(DescopeException.class, () -> server.client().getKey("rsa"));
      assertEquals(Collections.singletonList("/v3/keys/P123"), server.paths);
    }
  }

  @Test
  void protocolVersionIsSentOnlyWhileAnMlDsaKeyIsCached() throws IOException {
    try (KeysServer server = new KeysServer(200, keySet(rsaJwk("rsa"), mlDsaJwk("mldsa")), "")) {
      Client client = server.client();
      assertFalse(client.holdsMlDsaKey());
      assertEquals("user", JwtUtils.getClaimsJws(mlDsaToken("mldsa", futureExp()), client)
          .getPayload().getSubject());
      assertTrue(client.holdsMlDsaKey());
      KeyProvider.getKeys("P123", client.getUri(), client);
      assertEquals(Arrays.asList(null, "2"), server.protocolVersions);

      client.setProvidedKey(rsaPair.getPublic());
      KeyProvider.getKeys("P123", client.getUri(), client);
      assertEquals(Arrays.asList(null, "2", null), server.protocolVersions, "never sent with a configured public key");
    }
    try (KeysServer server = new KeysServer(200, keySet(rsaJwk("rsa")), "")) {
      Client client = server.client();
      assertTrue(client.getKey("rsa") != null && !client.holdsMlDsaKey());
      KeyProvider.getKeys("P123", client.getUri(), client);
      assertEquals(Arrays.asList(null, null), server.protocolVersions);
    }
  }

  private static SigningKey mlDsaJwk(String keyId) {
    byte[] pub = ((MLDSAPublicKey) mlDsaPair.getPublic()).getPublicData();
    return SigningKey.builder().kid(keyId).kty("AKP").alg(MlDsa44.ALGORITHM).use("sig")
        .pub(Base64.getUrlEncoder().withoutPadding().encodeToString(pub))
        .build();
  }

  private static long futureExp() {
    return System.currentTimeMillis() / 1000 + 600;
  }

  private static String mlDsaToken(String keyId, long exp) {
    try {
      Base64.Encoder b64 = Base64.getUrlEncoder().withoutPadding();
      String signingInput = b64.encodeToString(("{\"alg\":\"ML-DSA-44\",\"typ\":\"JWT\",\"kid\":\"" + keyId + "\"}")
          .getBytes(StandardCharsets.UTF_8)) + "."
          + b64.encodeToString(("{\"sub\":\"user\",\"drn\":\"DS\",\"exp\":" + exp + "}")
              .getBytes(StandardCharsets.UTF_8));
      Signature signer = Signature.getInstance(MlDsa44.ALGORITHM, BC);
      signer.initSign(mlDsaPair.getPrivate());
      signer.update(signingInput.getBytes(StandardCharsets.US_ASCII));
      return signingInput + "." + b64.encodeToString(signer.sign());
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  private static String keySet(SigningKey... jwks) throws IOException {
    return new ObjectMapper().writeValueAsString(new SigningKeysResponse(Arrays.asList(jwks)));
  }

  // Serves /v3/keys/P123 with the given status and body and /v2/keys/P123 with the given body, recording each request.
  private static final class KeysServer implements AutoCloseable {
    private final HttpServer server;
    private final List<String> paths = new CopyOnWriteArrayList<>();
    private final List<String> protocolVersions = new CopyOnWriteArrayList<>();

    private KeysServer(int v3Status, String v3Body, String v2Body) throws IOException {
      server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
      server.createContext("/", exchange -> {
        String path = exchange.getRequestURI().getPath();
        paths.add(path);
        protocolVersions.add(exchange.getRequestHeaders().getFirst("x-descope-protocol-version"));
        boolean v3 = path.startsWith("/v3/");
        byte[] bytes = (v3 ? v3Body : v2Body).getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(v3 ? v3Status : 200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
          os.write(bytes);
        }
      });
      server.start();
    }

    private Client client() {
      return Client.builder().uri("http://127.0.0.1:" + server.getAddress().getPort()).projectId("P123").build();
    }

    @Override
    public void close() {
      server.stop(0);
    }
  }

  @Test
  void rsaAndEcKeysTogetherValidateRs256() {
    SigningKey[] jwks = {rsaJwk("rsa"), ecJwk("ec256", p256Pair, "P-256", 32)};
    assertEquals(2, loadKeysFromJwks(jwks).size());
    assertEquals("user", parseThroughSdk(signedToken("rsa", rsaPair), jwks).getPayload().getSubject());
  }

  @Test
  void ecKeysValidateEs256AndEs384() {
    SigningKey[] jwks = {ecJwk("ec256", p256Pair, "P-256", 32), ecJwk("ec384", p384Pair, "P-384", 48)};
    assertEquals("user", parseThroughSdk(signedToken("ec256", p256Pair), jwks).getPayload().getSubject());
    assertEquals("user", parseThroughSdk(signedToken("ec384", p384Pair), jwks).getPayload().getSubject());
  }

  @Test
  void unknownOrBrokenKeysAreSkippedAndRs256StillValidates() {
    SigningKey unknownType = SigningKey.builder().kid("okp").kty("OKP").crv("Ed25519").x("AAAA").build();
    SigningKey unknownCurve = SigningKey.builder().kid("broken").kty("EC").crv("P-999").build();
    Map<String, Key> keys = loadKeysFromJwks(unknownType, unknownCurve, rsaJwk("rsa"));
    assertEquals(1, keys.size());
    assertTrue(keys.containsKey("rsa"));
    assertEquals("user", parseThroughSdk(signedToken("rsa", rsaPair), unknownType, unknownCurve, rsaJwk("rsa"))
        .getPayload().getSubject());
  }

  @Test
  void ecKeyWithPointOffCurveIsSkippedAndRs256StillValidates() {
    SigningKey validP256 = ecJwk("offcurve", p256Pair, "P-256", 32);
    SigningKey offCurve = SigningKey.builder().kid("offcurve").kty("EC").crv("P-256")
        .x(validP256.getX()).y(validP256.getX()).build();
    Map<String, Key> keys = loadKeysFromJwks(offCurve, rsaJwk("rsa"));
    assertEquals(1, keys.size());
    assertTrue(keys.containsKey("rsa"));
    String offCurveToken = signedToken("offcurve", p256Pair);
    assertThrows(ClientFunctionalException.class, () -> parseThroughSdk(offCurveToken, offCurve, rsaJwk("rsa")));
    assertEquals("user", parseThroughSdk(signedToken("rsa", rsaPair), offCurve, rsaJwk("rsa"))
        .getPayload().getSubject());
  }

  @Test
  void jwksWithOnlyUnparseableKeysThrows() {
    SigningKey unknownType = SigningKey.builder().kid("okp").kty("OKP").build();
    SigningKey unknownCurve = SigningKey.builder().kid("broken").kty("EC").crv("P-999").build();
    assertThrows(ServerCommonException.class, () -> loadKeysFromJwks(unknownType, unknownCurve));
    String jwt = signedToken("okp", rsaPair);
    assertThrows(ClientFunctionalException.class, () -> parseThroughSdk(jwt, unknownType, unknownCurve));
  }

  @Test
  void es256SessionTokenValidatesThroughSdk() {
    Jws<Claims> claims = parseThroughSdk(signedToken("ec256", p256Pair),
        rsaJwk("rsa"), ecJwk("ec256", p256Pair, "P-256", 32));
    assertEquals("ES256", claims.getHeader().getAlgorithm());
    assertEquals("user", claims.getPayload().getSubject());
  }

  @Test
  void es256TokenWithKidOfRsaKeyIsRejectedThroughSdk() {
    String jwt = signedToken("rsa", p256Pair);
    assertThrows(ClientFunctionalException.class,
        () -> parseThroughSdk(jwt, rsaJwk("rsa"), ecJwk("ec256", p256Pair, "P-256", 32)));
  }

  @Test
  void es384TokenWithKidOfP256KeyIsRejectedThroughSdk() {
    String jwt = signedToken("ec256", p384Pair);
    assertThrows(ClientFunctionalException.class,
        () -> parseThroughSdk(jwt, ecJwk("ec256", p256Pair, "P-256", 32), ecJwk("ec384", p384Pair, "P-384", 48)));
  }
}
