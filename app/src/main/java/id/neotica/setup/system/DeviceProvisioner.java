package id.neotica.setup.system;

import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.provider.Settings;
import android.util.Log;

import id.neotica.setup.ui.SetupWizardActivity;

/**
 * Marks the Android device as provisioned, enables non-Market app installs for
 * HoloMarket, and disables the high-priority HOME setup activity so subsequent
 * boots go straight to Launcher.
 */
public class DeviceProvisioner {

    private static final String TAG = "NeoticaSetup";
    public static final String SECURE_KEY_NEOTICA_USER = "neotica_account_username";

    public interface SettingsWriter {
        void putSecureInt(String key, int value);
        void putSecureString(String key, String value);
    }

    public interface ComponentDisabler {
        void disableSetupWizard();
    }

    private final SettingsWriter settingsWriter;
    private final ComponentDisabler componentDisabler;

    public DeviceProvisioner(final Context context) {
        final ContentResolver resolver = context.getContentResolver();
        this.settingsWriter = new SettingsWriter() {
            @Override
            public void putSecureInt(String key, int value) {
                Settings.Secure.putInt(resolver, key, value);
            }

            @Override
            public void putSecureString(String key, String value) {
                Settings.Secure.putString(resolver, key, value);
            }
        };
        this.componentDisabler = new ComponentDisabler() {
            @Override
            public void disableSetupWizard() {
                PackageManager pm = context.getPackageManager();
                ComponentName wizard = new ComponentName(context, SetupWizardActivity.class);
                pm.setComponentEnabledSetting(
                        wizard,
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                );
            }
        };
    }

    public DeviceProvisioner(SettingsWriter settingsWriter, ComponentDisabler componentDisabler) {
        this.settingsWriter = settingsWriter;
        this.componentDisabler = componentDisabler;
    }

    /**
     * Completes first-boot provisioning. Gracefully tolerates SecurityException
     * when sideloaded as a non-system app during local development testing.
     *
     * @return true if secure provisioning settings were written, false if running unprivileged.
     */
    public boolean completeProvisioning(String signedInUsername) {
        boolean provisionedSecure = false;
        try {
            settingsWriter.putSecureInt(Settings.Secure.DEVICE_PROVISIONED, 1);
            settingsWriter.putSecureInt(Settings.Secure.INSTALL_NON_MARKET_APPS, 1);
            settingsWriter.putSecureString(
                    Settings.Secure.LOCATION_PROVIDERS_ALLOWED,
                    LocationManager.GPS_PROVIDER
            );
            if (signedInUsername != null && signedInUsername.trim().length() > 0) {
                settingsWriter.putSecureString(SECURE_KEY_NEOTICA_USER, signedInUsername.trim());
            }
            provisionedSecure = true;
        } catch (SecurityException se) {
            Log.w(TAG, "Skipping WRITE_SECURE_SETTINGS (not installed in /system/app): " + se.getMessage());
        } catch (Throwable t) {
            Log.w(TAG, "Unexpected error writing secure settings: " + t.getMessage());
        }

        try {
            componentDisabler.disableSetupWizard();
        } catch (Throwable t) {
            Log.w(TAG, "Could not disable setup wizard component: " + t.getMessage());
        }

        return provisionedSecure;
    }
}
