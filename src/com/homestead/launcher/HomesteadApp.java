package com.homestead.launcher;

import android.app.Application;
import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;
import java.util.UUID;

/** Advertise the existing ADB endpoint while Homestead is running. */
public final class HomesteadApp extends Application {
    private final NsdManager.RegistrationListener registration = new NsdManager.RegistrationListener() {
        public void onServiceRegistered(NsdServiceInfo info) {}
        public void onServiceUnregistered(NsdServiceInfo info) {}
        public void onRegistrationFailed(NsdServiceInfo info, int code) {
            registered = false;
            Log.w("Homestead", "Discovery registration failed: " + code);
        }
        public void onUnregistrationFailed(NsdServiceInfo info, int code) {}
    };

    private volatile boolean registered;

    void refreshDiscovery() {
        try {
            boolean enabled = Settings.Global.getInt(getContentResolver(), Settings.Global.ADB_ENABLED, 0) != 0;
            if (enabled == registered) return;
            NsdManager manager = (NsdManager) getSystemService(NSD_SERVICE);
            if (!enabled) {
                registered = false;
                manager.unregisterService(registration);
                return;
            }
            android.content.SharedPreferences prefs = getSharedPreferences("relay", MODE_PRIVATE);
            String id = prefs.getString("id", null);
            if (id == null) {
                id = UUID.randomUUID().toString();
                prefs.edit().putString("id", id).apply();
            }
            NsdServiceInfo info = new NsdServiceInfo();
            info.setServiceType("_homestead._tcp.");
            info.setServiceName("Fire TV " + Build.MODEL + " • " + id.substring(0, 5));
            info.setAttribute("id", id);
            info.setPort(AdbConnection.PORT);
            registered = true;
            manager.registerService(info, NsdManager.PROTOCOL_DNS_SD, registration);
        } catch (RuntimeException e) {
            registered = false;
            Log.w("Homestead", "Local discovery unavailable", e);
        }
    }
}
