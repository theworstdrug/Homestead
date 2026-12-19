package com.homestead.launcher;

import android.net.nsd.NsdManager;
import android.net.nsd.NsdServiceInfo;
import android.os.Handler;
import android.os.Looper;
import java.net.Inet4Address;
import java.nio.charset.StandardCharsets;
import java.util.*;

final class Nearby implements NsdManager.DiscoveryListener {
    interface Listener {
        void found(String name, String id, String address);
        void lost(String name);
        void unavailable();
    }

    private final NsdManager manager;
    private final Listener listener;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Set<String> present = new HashSet<>();
    private final Queue<NsdServiceInfo> queue = new ArrayDeque<>();
    private boolean resolving, closed;

    Nearby(NsdManager manager, Listener listener) {
        this.manager = manager;
        this.listener = listener;
    }

    void start() {
        try {
            manager.discoverServices("_homestead._tcp.", NsdManager.PROTOCOL_DNS_SD, this);
        } catch (RuntimeException e) { listener.unavailable(); }
    }

    void stop() {
        closed = true;
        try { manager.stopServiceDiscovery(this); } catch (RuntimeException ignored) {}
    }

    public void onDiscoveryStarted(String type) {}
    public void onDiscoveryStopped(String type) {}
    public void onStopDiscoveryFailed(String type, int code) {}
    public void onStartDiscoveryFailed(String type, int code) {
        main.post(() -> { if (!closed) listener.unavailable(); });
    }
    public void onServiceFound(NsdServiceInfo info) {
        main.post(() -> {
            if (closed || !present.add(info.getServiceName())) return;
            queue.add(info);
            next();
        });
    }
    public void onServiceLost(NsdServiceInfo info) {
        main.post(() -> {
            if (closed) return;
            present.remove(info.getServiceName());
            listener.lost(info.getServiceName());
        });
    }

    // Android versions before API 34 permit one outstanding resolve per manager.
    private void next() {
        if (closed || resolving || queue.isEmpty()) return;
        NsdServiceInfo service = queue.remove();
        resolving = true;
        try {
            manager.resolveService(service, new NsdManager.ResolveListener() {
                public void onResolveFailed(NsdServiceInfo info, int code) {
                    main.post(() -> { resolving = false; next(); });
                }
                public void onServiceResolved(NsdServiceInfo info) {
                    main.post(() -> {
                        if (closed) return;
                        String name = service.getServiceName();
                        byte[] id = info.getAttributes().get("id");
                        if (present.contains(name) && id != null && id.length == 36
                                && info.getPort() == AdbConnection.PORT
                                && info.getHost() instanceof Inet4Address
                                && info.getHost().isSiteLocalAddress()) {
                            listener.found(name, new String(id, StandardCharsets.UTF_8),
                                    info.getHost().getHostAddress());
                        }
                        resolving = false;
                        next();
                    });
                }
            });
        } catch (RuntimeException e) {
            resolving = false;
            main.post(this::next);
        }
    }
}
