package com.icsm.minicientificos_android.utils;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class NetworkConnectivityObserver {

    private final ConnectivityManager connectivityManager;
    private final MutableLiveData<Boolean> connectivityLiveData = new MutableLiveData<>();
    private final Set<Network> availableNetworks = Collections.synchronizedSet(new HashSet<>());
    private final ConnectivityManager.NetworkCallback networkCallback;
    private boolean registered = false;

    public NetworkConnectivityObserver(Context context) {
        this.connectivityManager = (ConnectivityManager) context.getApplicationContext()
                .getSystemService(Context.CONNECTIVITY_SERVICE);

        this.connectivityLiveData.setValue(isCurrentlyConnected());

        this.networkCallback = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(@NonNull Network network) {
                availableNetworks.add(network);
                connectivityLiveData.postValue(true);
            }

            @Override
            public void onCapabilitiesChanged(@NonNull Network network, @NonNull NetworkCapabilities networkCapabilities) {
                boolean hasInternet = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
                if (hasInternet) {
                    availableNetworks.add(network);
                    connectivityLiveData.postValue(true);
                } else {
                    availableNetworks.remove(network);
                    connectivityLiveData.postValue(!availableNetworks.isEmpty() || isCurrentlyConnected());
                }
            }

            @Override
            public void onLost(@NonNull Network network) {
                availableNetworks.remove(network);
                connectivityLiveData.postValue(!availableNetworks.isEmpty() || isCurrentlyConnected());
            }

            @Override
            public void onUnavailable() {
                availableNetworks.clear();
                connectivityLiveData.postValue(false);
            }
        };

        register();
    }

    private void register() {
        if (connectivityManager == null || registered) return;
        try {
            NetworkRequest request = new NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build();
            connectivityManager.registerNetworkCallback(request, networkCallback);
            registered = true;
        } catch (Exception e) {
            connectivityLiveData.postValue(isCurrentlyConnected());
        }
    }

    public void unregister() {
        if (connectivityManager != null && registered) {
            try {
                connectivityManager.unregisterNetworkCallback(networkCallback);
            } catch (Exception ignored) {
            }
            registered = false;
        }
    }

    public LiveData<Boolean> observeConnectivity() {
        return connectivityLiveData;
    }

    public boolean isCurrentlyConnected() {
        if (connectivityManager == null) return false;
        Network activeNetwork = connectivityManager.getActiveNetwork();
        if (activeNetwork == null) return false;
        NetworkCapabilities caps = connectivityManager.getNetworkCapabilities(activeNetwork);
        return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }

    public String getConnectionTypeLabel() {
        if (connectivityManager == null || !isCurrentlyConnected()) {
            return "🟠 Modo Offline SQLite";
        }
        Network activeNetwork = connectivityManager.getActiveNetwork();
        if (activeNetwork == null) return "🟠 Modo Offline SQLite";
        NetworkCapabilities caps = connectivityManager.getNetworkCapabilities(activeNetwork);
        if (caps == null) return "🟠 Modo Offline SQLite";

        if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            return "🟢 Online (Wi-Fi)";
        } else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
            return "🟢 Online (Datos Móviles 4G/5G)";
        } else if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
            return "🟢 Online (Ethernet)";
        } else {
            return "🟢 Online (Wi-Fi / 4G)";
        }
    }
}
