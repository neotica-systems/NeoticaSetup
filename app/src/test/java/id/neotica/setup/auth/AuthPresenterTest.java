package id.neotica.setup.auth;

import org.junit.Before;
import org.junit.Test;
import org.mockito.Mockito;

import id.neotica.setup.account.AccountSessionStore;

import static org.mockito.Matchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class AuthPresenterTest {

    private AccountSessionStore store;
    private LoginView view;

    @Before
    public void setUp() {
        store = Mockito.mock(AccountSessionStore.class);
        view = Mockito.mock(LoginView.class);
    }

    @Test
    public void rejectsEmptyUsernameOrPassword() {
        AuthPresenter presenter = new AuthPresenter(store, "https://auth.example.com");
        presenter.attach(view);

        presenter.login("   ", "secret");
        verify(view).showUsernameRequiredError();

        presenter.login("alice", "");
        verify(view).showPasswordRequiredError();
    }

    @Test
    public void showsUnconfiguredErrorWhenAuthBaseUrlMissing() {
        AuthPresenter presenter = new AuthPresenter(store, "");
        presenter.attach(view);

        presenter.login("alice", "secret");
        verify(view).showUnconfiguredError();
        verify(view, never()).showLoading(true);
    }

    @Test
    public void savesSessionAndCanonicalUsernameOnSuccess() {
        AuthPresenter presenter = new AuthPresenter(store, "https://auth.example.com/") {
            @Override
            void requestLogin(String username, String password, ApiCallback callback) {
                callback.onSuccess("{\"token\":\"jwt.tok\",\"refreshToken\":\"ref\",\"expirationTime\":999}");
            }

            @Override
            void requestUsername(ApiCallback callback) {
                callback.onSuccess("  neotica_user \n");
            }
        };
        presenter.attach(view);

        presenter.login("neotica_user", "pw");

        verify(store).saveSession("jwt.tok", "ref", 999L);
        verify(store).saveUsername("neotica_user");
        verify(view).showLoading(true);
        verify(view).showLoading(false);
        verify(view).onLoginSucceeded("neotica_user");
    }

    @Test
    public void fallsBackToJwtUsernameWhenProfileCallFails() {
        // Header.{"username":"from_jwt"}.sig
        final String jwt = "eyJhbGciOiJub25lIn0.eyJ1c2VybmFtZSI6ImZyb21fand0In0.sig";
        when(store.getToken()).thenReturn(jwt);

        AuthPresenter presenter = new AuthPresenter(store, "https://auth.example.com") {
            @Override
            void requestLogin(String username, String password, ApiCallback callback) {
                callback.onSuccess("{\"token\":\"" + jwt + "\",\"refreshToken\":\"ref\",\"expirationTime\":10}");
            }

            @Override
            void requestUsername(ApiCallback callback) {
                callback.onError("NETWORK_ERROR_timeout");
            }
        };
        presenter.attach(view);

        presenter.login("typed_user", "pw");

        verify(store).saveUsername("from_jwt");
        verify(view).onLoginSucceeded("from_jwt");
    }

    @Test
    public void maps401ErrorToFriendlyInvalidCredentialsMessage() {
        AuthPresenter presenter = new AuthPresenter(store, "https://auth.example.com") {
            @Override
            void requestLogin(String username, String password, ApiCallback callback) {
                callback.onError("HTTP_ERROR_401|Unauthorized");
            }
        };
        presenter.attach(view);

        presenter.login("alice", "wrong");

        verify(store, never()).saveSession(anyString(), anyString(), Mockito.anyLong());
        verify(view).showLoading(false);
        verify(view).showLoginError("Invalid username or password.");
    }
}
