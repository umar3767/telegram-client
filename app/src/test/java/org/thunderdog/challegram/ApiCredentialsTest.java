package org.thunderdog.challegram;

import org.junit.Test;
import static org.junit.Assert.*;

public class ApiCredentialsTest {
  private static final String HASH = "abcdef01".repeat(4);

  @Test public void rejectsOldFallbackAndMissingValues() {
    assertNull(ApiCredentials.parse("0", "UNCONFIGURED"));
    assertNull(ApiCredentials.parse(null, HASH));
    assertNull(ApiCredentials.parse("1", null));
    assertNull(ApiCredentials.parse("", ""));
  }

  @Test public void checksPositiveSignedIntRangeBeforeTdlib() {
    for (String id : new String[]{"-1", "0", "1.2", "a", "+2", "2147483648", "9".repeat(30)})
      assertNull(ApiCredentials.parse(id, HASH));
    assertEquals(1, ApiCredentials.parse("1", HASH).id);
    assertEquals(Integer.MAX_VALUE, ApiCredentials.parse("2147483647", HASH).id);
  }

  @Test public void rejectsMalformedHashes() {
    for (String hash : new String[]{"", "0".repeat(32), HASH.substring(1), HASH + "0", "z".repeat(32)})
      assertNull(ApiCredentials.parse("1", hash));
  }

  @Test public void normalizesAndDoesNotStringifyCredentials() {
    ApiCredentials api = ApiCredentials.parse(" 123 ", " " + HASH.toUpperCase(java.util.Locale.ROOT) + "\n");
    assertEquals(123, api.id);
    assertEquals(HASH, api.hash);
    assertFalse(api.toString().contains(HASH));
  }

  @Test public void separatesApiRejectionFromOtherErrors() {
    assertTrue(ApiCredentials.rejected(400, "Valid api_id must be provided. Can be obtained at https://my.telegram.org"));
    assertTrue(ApiCredentials.rejected(400, "Valid api_hash must be provided."));
    assertTrue(ApiCredentials.rejected(400, "API_ID_INVALID"));
    assertFalse(ApiCredentials.rejected(400, "PHONE_NUMBER_INVALID"));
    assertFalse(ApiCredentials.rejected(500, "NETWORK_ERROR"));
    assertFalse(ApiCredentials.rejected(429, "FLOOD_WAIT_10"));
    assertFalse(ApiCredentials.rejected(400, null));
  }
}
