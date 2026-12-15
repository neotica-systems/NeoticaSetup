package id.neotica.setup.auth;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

import id.neotica.setup.account.AccountSessionStore;

/**
 * Coordinates Neotica Account sign-in using the same Neotica Auth API contract
 * used by HoloMarket:
 *   1. GET <AUTH_BASE_URL>/auth/login         (headers: username, password)
 *   2. GET <AUTH_BASE_URL>/auth/user/username (header: Authorization: Bearer <token>)
 */
public class AuthPresenter {

    private final AccountSessionStore sessionStore;
    private final String authBaseUrl;
    private LoginView view;

    public AuthPresenter(AccountSessionStore sessionStore, String authBaseUrl) {
        this.sessionStore = sessionStore;
        this.authBaseUrl = normalizeBaseUrl(authBaseUrl);
    }

    public void attach(LoginView view) {
        this.view = view;
    }

    public void detach() {
        this.view = null;
    }

    public void login(final String rawUsername, final String password) {
        if (view != null) {
            view.clearError();
        }
        final String username = rawUsername != null ? rawUsername.trim() : "";
        if (username.length() == 0) {
            if (view != null) {
                view.showUsernameRequiredError();
            }
            return;
        }
        if (password == null || password.length() == 0) {
            if (view != null) {
                view.showPasswordRequiredError();
            }
            return;
        }
        if (!isAuthConfigured()) {
            if (view != null) {
                view.showUnconfiguredError();
            }
            return;
        }

        if (view != null) {
            view.showLoading(true);
        }

        requestLogin(username, password, new ApiCallback() {
            @Override
            public void onSuccess(String response) {
                LoginResult result;
                try {
                    result = LoginResult.fromJson(new JSONObject(response));
                } catch (Exception e) {
                    if (view != null) {
                        view.showLoading(false);
                        view.showLoginError("Could not parse server response.");
                    }
                    return;
                }

                if (result == null || result.token == null || result.token.length() == 0) {
                    if (view != null) {
                        view.showLoading(false);
                        view.showLoginError("Sign-in failed: missing session token.");
                    }
                    return;
                }

                sessionStore.saveSession(result.token, result.refreshToken, result.expirationTime);
                fetchCanonicalUsername(username);
            }

            @Override
            public void onError(String errorMessage) {
                if (view != null) {
                    view.showLoading(false);
                    view.showLoginError(formatUserError(errorMessage));
                }
            }
        });
    }

    private void fetchCanonicalUsername(final String fallbackUsername) {
        requestUsername(new ApiCallback() {
            @Override
            public void onSuccess(String response) {
                String resolved = (response != null && response.trim().length() > 0)
                        ? response.trim()
                        : resolveFallback(fallbackUsername);
                sessionStore.saveUsername(resolved);
                if (view != null) {
                    view.showLoading(false);
                    view.onLoginSucceeded(resolved);
                }
            }

            @Override
            public void onError(String errorMessage) {
                String resolved = resolveFallback(fallbackUsername);
                sessionStore.saveUsername(resolved);
                if (view != null) {
                    view.showLoading(false);
                    view.onLoginSucceeded(resolved);
                }
            }
        });
    }

    private String resolveFallback(String typedUsername) {
        String fromJwt = AccountSessionStore.extractUsernameFromJwt(sessionStore.getToken());
        if (fromJwt != null && fromJwt.length() > 0) {
            return fromJwt;
        }
        return typedUsername;
    }

    public boolean isAuthConfigured() {
        return authBaseUrl != null
                && authBaseUrl.length() > 0
                && !authBaseUrl.contains("fallback.url");
    }

    static String formatUserError(String raw) {
        if (raw == null || raw.length() == 0) {
            return "Sign-in failed. Please try again.";
        }
        if (raw.startsWith("HTTP_ERROR_401") || raw.startsWith("HTTP_ERROR_403")) {
            return "Invalid username or password.";
        }
        if (raw.startsWith("HTTP_ERROR_")) {
            int sep = raw.indexOf('|');
            String code = (sep > 0) ? raw.substring("HTTP_ERROR_".length(), sep) : raw.substring("HTTP_ERROR_".length());
            return "Sign-in failed (HTTP " + code + ").";
        }
        if (raw.startsWith("NETWORK_ERROR_")) {
            return "Unable to reach Neotica Auth. Check your connection or tap Skip.";
        }
        return raw;
    }

    private static String normalizeBaseUrl(String url) {
        if (url == null) {
            return "";
        }
        String trimmed = url.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    // --- I/O seams: overridden in JVM unit tests ---

    void requestLogin(String username, String password, ApiCallback callback) {
        Map<String, String> headers = new HashMap<String, String>();
        headers.put("username", username);
        headers.put("password", password);
        new HttpApiTask("GET", authBaseUrl + "/auth/login", headers, callback).execute();
    }

    void requestUsername(ApiCallback callback) {
        new HttpApiTask("GET", authBaseUrl + "/auth/user/username", sessionStore.getAuthHeaders(), callback).execute();
    }
}
