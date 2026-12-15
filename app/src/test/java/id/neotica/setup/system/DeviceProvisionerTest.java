package id.neotica.setup.system;

import android.location.LocationManager;
import android.provider.Settings;

import org.junit.Test;
import org.mockito.Mockito;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Matchers.anyInt;
import static org.mockito.Matchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

public class DeviceProvisionerTest {

    @Test
    public void writesSecureSettingsAndDisablesWizard() {
        DeviceProvisioner.SettingsWriter writer = Mockito.mock(DeviceProvisioner.SettingsWriter.class);
        DeviceProvisioner.ComponentDisabler disabler = Mockito.mock(DeviceProvisioner.ComponentDisabler.class);

        DeviceProvisioner provisioner = new DeviceProvisioner(writer, disabler);
        boolean ok = provisioner.completeProvisioning("ryo");

        assertTrue(ok);
        verify(writer).putSecureInt(Settings.Secure.DEVICE_PROVISIONED, 1);
        verify(writer).putSecureInt(Settings.Secure.INSTALL_NON_MARKET_APPS, 1);
        verify(writer).putSecureString(Settings.Secure.LOCATION_PROVIDERS_ALLOWED, LocationManager.GPS_PROVIDER);
        verify(writer).putSecureString(DeviceProvisioner.SECURE_KEY_NEOTICA_USER, "ryo");
        verify(disabler).disableSetupWizard();
    }

    @Test
    public void toleratesSecurityExceptionWhenNotSystemApp() {
        DeviceProvisioner.SettingsWriter writer = Mockito.mock(DeviceProvisioner.SettingsWriter.class);
        DeviceProvisioner.ComponentDisabler disabler = Mockito.mock(DeviceProvisioner.ComponentDisabler.class);
        doThrow(new SecurityException("WRITE_SECURE_SETTINGS denied"))
                .when(writer).putSecureInt(anyString(), anyInt());

        DeviceProvisioner provisioner = new DeviceProvisioner(writer, disabler);
        boolean ok = provisioner.completeProvisioning(null);

        assertFalse(ok);
        verify(disabler).disableSetupWizard();
    }
}
