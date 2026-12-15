package id.neotica.setup.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.ViewFlipper;

import id.neotica.setup.BuildConfig;
import id.neotica.setup.R;
import id.neotica.setup.account.AccountSessionStore;
import id.neotica.setup.auth.AuthPresenter;
import id.neotica.setup.auth.LoginView;
import id.neotica.setup.system.DeviceProvisioner;
import id.neotica.setup.system.SystemInfo;

/**
 * First-boot NeoticaOS Setup Wizard:
 *   Step 0: Welcome (NeoticaOS emblem, wordmark, version, Neotica Systems credit)
 *   Step 1: Sign in with Neotica account (with Skip option)
 *   Step 2: All Set (provisions device, disables wizard HOME component, enters Launcher)
 */
public class SetupWizardActivity extends Activity implements LoginView {

    private static final int STEP_WELCOME = 0;
    private static final int STEP_LOGIN = 1;
    private static final int STEP_FINISH = 2;

    private ViewFlipper flipper;
    private View[] stepPills;

    // Login screen views
    private TextView loginErrorText;
    private EditText inputUsername;
    private EditText inputPassword;
    private Button btnTogglePassword;
    private Button btnLoginSubmit;
    private Button btnLoginBack;
    private Button btnLoginSkip;

    // Finish screen views
    private TextView finishTitle;
    private TextView finishSubtitle;

    private boolean passwordVisible = false;
    private boolean loginInProgress = false;
    private String signedInUsername = null;

    private AccountSessionStore sessionStore;
    private AuthPresenter authPresenter;
    private DeviceProvisioner provisioner;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_setup_wizard);

        sessionStore = new AccountSessionStore(this);
        authPresenter = new AuthPresenter(sessionStore, BuildConfig.AUTH_BASE_URL);
        authPresenter.attach(this);
        provisioner = new DeviceProvisioner(this);

        flipper = (ViewFlipper) findViewById(R.id.wizard_flipper);
        stepPills = new View[]{
                findViewById(R.id.step_pill_0),
                findViewById(R.id.step_pill_1),
                findViewById(R.id.step_pill_2)
        };

        bindWelcomeStep();
        bindLoginStep();
        bindFinishStep();

        showStep(STEP_WELCOME);
    }

    @Override
    protected void onDestroy() {
        if (authPresenter != null) {
            authPresenter.detach();
        }
        super.onDestroy();
    }

    private void bindWelcomeStep() {
        TextView versionBadge = (TextView) findViewById(R.id.welcome_version_badge);
        versionBadge.setText(SystemInfo.getNeoticaVersion());

        Button btnStart = (Button) findViewById(R.id.btn_welcome_start);
        btnStart.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showStep(STEP_LOGIN);
            }
        });
    }

    private void bindLoginStep() {
        loginErrorText = (TextView) findViewById(R.id.login_error_text);
        inputUsername = (EditText) findViewById(R.id.input_username);
        inputPassword = (EditText) findViewById(R.id.input_password);
        btnTogglePassword = (Button) findViewById(R.id.btn_toggle_password);
        btnLoginSubmit = (Button) findViewById(R.id.btn_login_submit);
        btnLoginBack = (Button) findViewById(R.id.btn_login_back);
        btnLoginSkip = (Button) findViewById(R.id.btn_login_skip);

        btnTogglePassword.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                togglePasswordVisibility();
            }
        });

        inputPassword.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_DONE) {
                    submitLogin();
                    return true;
                }
                return false;
            }
        });

        btnLoginSubmit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                submitLogin();
            }
        });

        btnLoginBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!loginInProgress) {
                    hideKeyboard();
                    showStep(STEP_WELCOME);
                }
            }
        });

        btnLoginSkip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!loginInProgress) {
                    hideKeyboard();
                    signedInUsername = null;
                    updateFinishSummary();
                    showStep(STEP_FINISH);
                }
            }
        });
    }

    private void bindFinishStep() {
        finishTitle = (TextView) findViewById(R.id.finish_title);
        finishSubtitle = (TextView) findViewById(R.id.finish_subtitle);

        Button btnEnter = (Button) findViewById(R.id.btn_finish_enter);
        btnEnter.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                completeAndLaunchHome();
            }
        });
    }

    private void togglePasswordVisibility() {
        int selection = inputPassword.getSelectionEnd();
        passwordVisible = !passwordVisible;
        if (passwordVisible) {
            inputPassword.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
            btnTogglePassword.setText(R.string.login_hide_password);
        } else {
            inputPassword.setTransformationMethod(PasswordTransformationMethod.getInstance());
            btnTogglePassword.setText(R.string.login_show_password);
        }
        if (selection >= 0) {
            inputPassword.setSelection(selection);
        }
    }

    private void submitLogin() {
        if (loginInProgress) {
            return;
        }
        hideKeyboard();
        String user = inputUsername.getText() != null ? inputUsername.getText().toString() : "";
        String pass = inputPassword.getText() != null ? inputPassword.getText().toString() : "";
        authPresenter.login(user, pass);
    }

    private void showStep(int step) {
        flipper.setDisplayedChild(step);
        for (int i = 0; i < stepPills.length; i++) {
            stepPills[i].setBackgroundResource(i <= step ? R.drawable.pill_active : R.drawable.pill_inactive);
        }
    }

    private void updateFinishSummary() {
        if (signedInUsername != null && signedInUsername.length() > 0) {
            finishTitle.setText(getString(R.string.finish_title_signed_in, signedInUsername));
            finishSubtitle.setText(R.string.finish_subtitle_signed_in);
        } else {
            finishTitle.setText(R.string.finish_title_guest);
            finishSubtitle.setText(R.string.finish_subtitle_guest);
        }
    }

    private void completeAndLaunchHome() {
        provisioner.completeProvisioning(signedInUsername);

        Intent homeIntent = new Intent(Intent.ACTION_MAIN);
        homeIntent.addCategory(Intent.CATEGORY_HOME);
        homeIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(homeIntent);
        } catch (Throwable ignored) {
        }
        finish();
    }

    private void hideKeyboard() {
        try {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null && getCurrentFocus() != null) {
                imm.hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0);
            }
        } catch (Throwable ignored) {
        }
    }

    // --- API-1-compatible Back button handling ---

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (loginInProgress) {
                return true;
            }
            int current = flipper.getDisplayedChild();
            if (current == STEP_LOGIN) {
                hideKeyboard();
                showStep(STEP_WELCOME);
                return true;
            }
            if (current == STEP_FINISH) {
                showStep(STEP_LOGIN);
                return true;
            }
            // Swallow Back on the initial Welcome screen during first-boot setup
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    // --- LoginView implementation ---

    @Override
    public void showLoading(boolean loading) {
        loginInProgress = loading;
        inputUsername.setEnabled(!loading);
        inputPassword.setEnabled(!loading);
        btnTogglePassword.setEnabled(!loading);
        btnLoginSubmit.setEnabled(!loading);
        btnLoginBack.setEnabled(!loading);
        btnLoginSkip.setEnabled(!loading);
        btnLoginSubmit.setText(loading ? R.string.login_signing_in : R.string.login_submit);
    }

    @Override
    public void clearError() {
        loginErrorText.setText("");
        loginErrorText.setVisibility(View.GONE);
    }

    @Override
    public void showUsernameRequiredError() {
        showLoginError(getString(R.string.login_error_username));
    }

    @Override
    public void showPasswordRequiredError() {
        showLoginError(getString(R.string.login_error_password));
    }

    @Override
    public void showUnconfiguredError() {
        showLoginError(getString(R.string.login_error_unconfigured));
    }

    @Override
    public void showLoginError(String message) {
        loginErrorText.setText(message);
        loginErrorText.setVisibility(View.VISIBLE);
    }

    @Override
    public void onLoginSucceeded(String displayUsername) {
        signedInUsername = displayUsername;
        updateFinishSummary();
        showStep(STEP_FINISH);
    }
}
