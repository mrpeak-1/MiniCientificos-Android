package com.icsm.minicientificos_android;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.icsm.minicientificos_android.cart.CartManager;
import com.icsm.minicientificos_android.data.local.AppDatabase;
import com.icsm.minicientificos_android.databinding.ActivityMainBinding;
import com.icsm.minicientificos_android.ui.CartBadgeHelper;
import com.icsm.minicientificos_android.ui.CartBottomSheetDialog;
import com.icsm.minicientificos_android.ui.CloudSyncStatusBottomSheet;
import com.icsm.minicientificos_android.ui.ContactFragment;
import com.icsm.minicientificos_android.ui.GalleryFragment;
import com.icsm.minicientificos_android.ui.HomeFragment;
import com.icsm.minicientificos_android.ui.ShopFragment;
import com.icsm.minicientificos_android.ui.WorkshopsFragment;
import com.icsm.minicientificos_android.utils.NetworkConnectivityObserver;

public class MainActivity extends AppCompatActivity implements CartManager.OnCartChangeListener {

    private ActivityMainBinding binding;
    private CartBadgeHelper cartBadgeHelper;
    private FragmentManager.FragmentLifecycleCallbacks fragmentLifecycleCallbacks;

    private NetworkConnectivityObserver networkConnectivityObserver;
    private final Handler networkBannerHandler = new Handler(Looper.getMainLooper());
    private Runnable hideBannerRunnable;
    private boolean wasOffline = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Inicializar Room SQLite y restaurar carrito persistente
        AppDatabase.init(this);

        // Inicializar Gestor de Carrito
        CartManager.getInstance().addListener(this);

        // Inicializar Monitor de Conectividad y Banner Animado
        setupNetworkStatusObserver();

        // Inicializar Badge de Carrito en el FAB o BottomNav
        cartBadgeHelper = new CartBadgeHelper(binding.bottomNavigation, R.id.nav_shop);

        // Ocultar FAB del carrito por defecto (solo visible en Tienda)
        binding.fabCart.setVisibility(View.GONE);

        // Mantener sincronizada la visibilidad del FAB cuando cambian los fragmentos
        fragmentLifecycleCallbacks = new FragmentManager.FragmentLifecycleCallbacks() {
            @Override
            public void onFragmentResumed(@NonNull FragmentManager fm, @NonNull Fragment f) {
                if (f.getId() == R.id.fragment_container) {
                    actualizarVisibilidadFabCarrito(f);
                }
            }
        };
        getSupportFragmentManager().registerFragmentLifecycleCallbacks(fragmentLifecycleCallbacks, false);

        // Clic en FAB Carrito
        binding.fabCart.setOnClickListener(v -> {
            CartBottomSheetDialog bottomSheet = new CartBottomSheetDialog();
            bottomSheet.show(getSupportFragmentManager(), "CartBottomSheet");
        });

        // Fragment por defecto (HomeFragment)
        if (savedInstanceState == null) {
            loadFragment(new HomeFragment());
        } else {
            Fragment current = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
            actualizarVisibilidadFabCarrito(current);
        }

        // Listener para la navegación inferior (BottomNavigationView)
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            Fragment selectedFragment = null;

            if (itemId == R.id.nav_home) {
                selectedFragment = new HomeFragment();
            } else if (itemId == R.id.nav_workshops) {
                selectedFragment = new WorkshopsFragment();
            } else if (itemId == R.id.nav_shop) {
                selectedFragment = new ShopFragment();
            } else if (itemId == R.id.nav_gallery) {
                selectedFragment = new GalleryFragment();
            } else if (itemId == R.id.nav_contact) {
                selectedFragment = new ContactFragment();
            }

            if (selectedFragment != null) {
                loadFragment(selectedFragment);
                return true;
            }
            return false;
        });
    }

    private void setupNetworkStatusObserver() {
        binding.layoutNetworkStatusBanner.setOnClickListener(v -> {
            CloudSyncStatusBottomSheet syncSheet = new CloudSyncStatusBottomSheet();
            syncSheet.show(getSupportFragmentManager(), "CloudSyncStatusBottomSheet");
        });

        networkConnectivityObserver = new NetworkConnectivityObserver(this);
        networkConnectivityObserver.observeConnectivity().observe(this, isConnected -> {
            if (binding == null) return;
            boolean online = Boolean.TRUE.equals(isConnected);

            if (!online) {
                wasOffline = true;
                cancelarOcultadoBanner();
                mostrarBannerOffline();
            } else if (wasOffline) {
                wasOffline = false;
                mostrarBannerOnlineTemporal();
            }
        });
    }

    private void mostrarBannerOffline() {
        if (binding == null) return;
        View banner = binding.layoutNetworkStatusBanner;
        banner.setBackgroundColor(Color.parseColor("#D97706"));
        binding.tvNetworkBannerIcon.setText("📡");
        binding.tvNetworkBannerText.setText("Modo Laboratorio Offline · Tus datos están seguros en SQLite");
        binding.tvNetworkBannerChip.setVisibility(View.VISIBLE);

        if (banner.getVisibility() != View.VISIBLE) {
            banner.setVisibility(View.VISIBLE);
            banner.post(() -> {
                if (binding == null) return;
                banner.setTranslationY(-Math.max(banner.getHeight(), 140));
                banner.animate()
                        .translationY(0f)
                        .setDuration(320)
                        .setInterpolator(new DecelerateInterpolator())
                        .setListener(null)
                        .start();
            });
        }
    }

    private void mostrarBannerOnlineTemporal() {
        if (binding == null) return;
        cancelarOcultadoBanner();

        View banner = binding.layoutNetworkStatusBanner;
        banner.setBackgroundColor(Color.parseColor("#16A34A"));
        binding.tvNetworkBannerIcon.setText("⚡");
        binding.tvNetworkBannerText.setText("¡Conexión restablecida! Base de datos SQLite sincronizada");
        binding.tvNetworkBannerChip.setVisibility(View.VISIBLE);

        if (banner.getVisibility() != View.VISIBLE) {
            banner.setVisibility(View.VISIBLE);
            banner.post(() -> {
                if (binding == null) return;
                banner.setTranslationY(-Math.max(banner.getHeight(), 140));
                banner.animate()
                        .translationY(0f)
                        .setDuration(300)
                        .setInterpolator(new DecelerateInterpolator())
                        .setListener(null)
                        .start();
            });
        }

        hideBannerRunnable = () -> {
            if (binding == null) return;
            View b = binding.layoutNetworkStatusBanner;
            b.animate()
                    .translationY(-Math.max(b.getHeight(), 140))
                    .setDuration(320)
                    .setInterpolator(new DecelerateInterpolator())
                    .setListener(new AnimatorListenerAdapter() {
                        @Override
                        public void onAnimationEnd(Animator animation) {
                            if (binding != null && !wasOffline) {
                                b.setVisibility(View.GONE);
                                b.setTranslationY(0f);
                            }
                        }
                    })
                    .start();
        };
        networkBannerHandler.postDelayed(hideBannerRunnable, 3000);
    }

    private void cancelarOcultadoBanner() {
        if (hideBannerRunnable != null) {
            networkBannerHandler.removeCallbacks(hideBannerRunnable);
            hideBannerRunnable = null;
        }
    }

    private void loadFragment(Fragment fragment) {
        actualizarVisibilidadFabCarrito(fragment);
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }

    private void actualizarVisibilidadFabCarrito(Fragment fragment) {
        if (binding == null) return;
        binding.fabCart.setVisibility(fragment instanceof ShopFragment ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (cartBadgeHelper != null) {
            cartBadgeHelper.updateBadge();
        }
    }

    @Override
    public void onCartChanged() {
        runOnUiThread(() -> {
            if (cartBadgeHelper != null) {
                cartBadgeHelper.updateBadge();
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        cancelarOcultadoBanner();
        if (networkConnectivityObserver != null) {
            networkConnectivityObserver.unregister();
        }
        if (fragmentLifecycleCallbacks != null) {
            getSupportFragmentManager().unregisterFragmentLifecycleCallbacks(fragmentLifecycleCallbacks);
        }
        CartManager.getInstance().removeListener(this);
    }
}
