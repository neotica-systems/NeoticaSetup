package id.neotica.setup.account;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

import id.neotica.setup.auth.Base64Url;

/**
 * Persists the signed-in NeoticaOS account session using SharedPreferences.commit()
 * for full Android 1.5/1.6 (API 3+) compatibility.
 */
public class AccountSessionStore {

    public static final String PREFS_NAME = "neotica_account_session";
    private static final String KEY_TOKEN = "token";
    private static final String KEY_REFRESH_TOKEN = "refresh_token";
    private static final String KEY_EXPIRATION_TIME = "expiration_time";
    private static final String KEY_USERNAME = "username";

    private final SharedPreferences prefs;

    public AccountSessionStore(Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public AccountSessionStore(SharedPreferences prefs) {
        this.prefs = prefs;
    }

    public void saveSession(String token, String refreshToken, long expirationTime) {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(KEY_TOKEN, token);
        editor.putString(KEY_REFRESH_TOKEN, refreshToken);
        editor.putLong(KEY_EXPIRATION_TIME, expirationTime);
        editor.commit();
    }

    public void saveUsername(String username) {
        if (username == null) {
            return;
        }
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(KEY_USERNAME, username.trim());
        editor.commit();
    }

    public String getToken() {
        return prefs.getString(KEY_TOKEN, null);
    }

    public String getRefreshToken() {
        return prefs.getString(KEY_REFRESH_TOKEN, null);
    }

    public long getExpirationTime() {
        return prefs.getLong(KEY_EXPIRATION_TIME, 0L);
    }

    public String getUsername() {
        return prefs.getString(KEY_USERNAME, null);
    }

    public boolean isSignedIn() {
        String token = getToken();
        return token != null && token.length() > 0;
    }

    public Map<String, String> getAuthHeaders() {
        String token = getToken();
        if (token == null || token.length() == 0) {
            return null;
        }
        Map<String, String> headers = new HashMap<String, String>();
        headers.put("Authorization", "Bearer " + token);
        return headers;
    }

    public String resolveDisplayUsername() {
        String stored = getUsername();
        if (stored != null && stored.length() > 0) {
            return stored;
        }
        return extractUsernameFromJwt(getToken());
    }

    public static String extractUsernameFromJwt(String token) {
        if (token == null) {
            return null;
        }
        try {
            String[] parts = token.split("\\.");
            if (parts.length < 2) {
                return null;
            }
            byte[] decoded = Base64Url.decode(parts[1]);
            if (decoded == null) {
                return null;
            }
            JSONObject payload = new JSONObject(new String(decoded, "UTF-8"));
            String[] keys = new String[]{"username", "preferred_username", "name", "sub", "email"};
            for (int i = 0; i < keys.length; i++) {
                String v = payload.optString(keys[i], "");
                if (v != null && v.length() > 0) {
                    return v;
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    public void clear() {
        SharedPreferences.Editor editor = prefs.edit();
        editor.clear();
        editor.commit();
    }
}
