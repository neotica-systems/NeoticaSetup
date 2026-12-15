package id.neotica.setup.auth;

public interface ApiCallback {
    void onSuccess(String response);
    void onError(String errorMessage);
}
