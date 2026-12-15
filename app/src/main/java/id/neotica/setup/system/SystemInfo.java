package id.neotica.setup.system;

import android.os.Build;

import java.lang.reflect.Method;

/**
 * Reads NeoticaOS system properties (e.g. ro.neotica.version) with safe fallbacks
 * for unbranded or development emulators.
 */
public final class SystemInfo {

    private SystemInfo() {
    }

    public static String getNeoticaVersion() {
        String prop = getSystemProperty("ro.neotica.version");
        if (prop != null && prop.length() > 0) {
            return prop;
        }
        return "NeoticaOS " + Build.VERSION.RELEASE;
    }

    public static String getSystemProperty(String key) {
        try {
            Class<?> sp = Class.forName("android.os.SystemProperties");
            Method get = sp.getMethod("get", String.class, String.class);
            Object val = get.invoke(null, key, "");
            return val != null ? val.toString().trim() : "";
        } catch (Throwable ignored) {
            return "";
        }
    }
}
