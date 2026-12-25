package org.thunderdog.challegram;

/** A locally validated pair. Only Telegram can confirm that it is registered. */
public final class ApiCredentials {
  public final int id;
  public final String hash;

  private ApiCredentials(int id, String hash) {
    this.id = id;
    this.hash = hash;
  }

  public static ApiCredentials parse(String id, String hash) {
    if (id == null || hash == null) return null;
    id = id.trim();
    hash = hash.trim();
    if (!id.matches("[1-9][0-9]{0,9}") || !hash.matches("[0-9a-fA-F]{32}") ||
        hash.matches("0{32}")) return null;
    long value = Long.parseLong(id);
    if (value > Integer.MAX_VALUE) return null;
    return new ApiCredentials((int) value, hash.toLowerCase(java.util.Locale.ROOT));
  }

  public static boolean rejected(int code, String message) {
    return code == 400 && message != null &&
      (message.equals("API_ID_INVALID") || message.equals("API_HASH_INVALID") ||
       message.startsWith("Valid api_id must be provided") ||
       message.startsWith("Valid api_hash must be provided"));
  }
}
