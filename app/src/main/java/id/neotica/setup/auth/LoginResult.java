package id.neotica.setup.auth;

import org.json.JSONObject;

/**
 * Parsed Neotica Auth login response (GET /auth/login).
 */
public class LoginResult {

    public final String token;
    public final String refreshToken;
    public final long expirationTime;

    public LoginResult(String token, String refreshToken, long expirationTime) {
        this.token = token;
        this.refreshToken = refreshToken;
        this.expirationTime = expirationTime;
    }

    public static LoginResult fromJson(JSONObject obj) {
        if (obj == null) {
            return null;
        }
        String token = obj.isNull("token") ? null : obj.optString("token", null);
        String refresh = obj.isNull("refreshToken") ? null : obj.optString("refreshToken", null);
        return new LoginResult(token, refresh, obj.optLong("expirationTime", 0L));
    }
}
