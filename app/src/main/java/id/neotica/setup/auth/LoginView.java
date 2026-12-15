package id.neotica.setup.auth;

public interface LoginView {
    void showLoading(boolean loading);
    void clearError();
    void showUsernameRequiredError();
    void showPasswordRequiredError();
    void showUnconfiguredError();
    void showLoginError(String message);
    void onLoginSucceeded(String displayUsername);
}
