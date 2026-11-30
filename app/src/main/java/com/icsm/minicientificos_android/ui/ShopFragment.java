package com.icsm.minicientificos_android.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.ScaleAnimation;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.button.MaterialButton;
import com.icsm.minicientificos_android.R;
import com.icsm.minicientificos_android.adapters.ProductoAdapter;
import com.icsm.minicientificos_android.adapters.VistosRecientementeAdapter;
import com.icsm.minicientificos_android.cart.CartManager;
import com.icsm.minicientificos_android.data.local.entity.BusquedaRecienteEntity;
import com.icsm.minicientificos_android.data.local.entity.ProductoEntity;
import com.icsm.minicientificos_android.databinding.FragmentShopBinding;
import com.icsm.minicientificos_android.models.Producto;
import com.icsm.minicientificos_android.ui.viewmodel.ShopViewModel;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class ShopFragment extends Fragment implements
        ProductoAdapter.OnProductClickListener,
        VistosRecientementeAdapter.OnVistoClickListener,
        CartManager.OnCartChangeListener {

    private FragmentShopBinding binding;
    private ShopViewModel shopViewModel;
    private ProductoAdapter adapter;
    private VistosRecientementeAdapter vistosAdapter;
    private List<ProductoEntity> masterList = new ArrayList<>();
    private CartManager cartManager;
    private AppBarLayout.OnOffsetChangedListener appBarOffsetListener;

    private String currentQuery = "";
    private String currentCategory = "Todos";
    private int currentSortMode = 0;

    public ShopFragment() {
        // Constructor vacío requerido
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentShopBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        shopViewModel = new ViewModelProvider(requireActivity()).get(ShopViewModel.class);
        cartManager = CartManager.getInstance();
        cartManager.addListener(this);

        setupRecyclerViews();
        setupSwipeRefresh();
        setupFilters();
        setupSearch();
        setupSorting();
        setupCartButton();
        observeViewModel();

        updateCartBadge(false);
    }

    private void setupRecyclerViews() {
        adapter = new ProductoAdapter(this);
        binding.rvProductos.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        binding.rvProductos.setAdapter(adapter);

        vistosAdapter = new VistosRecientementeAdapter(this);
        binding.rvVistosRecientemente.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        );
        binding.rvVistosRecientemente.setAdapter(vistosAdapter);
    }

    private void setupSwipeRefresh() {
        binding.swipeRefreshShop.setColorSchemeColors(
                Color.parseColor("#00A8E8"),
                Color.parseColor("#FDC500"),
                Color.parseColor("#16A34A")
        );

        appBarOffsetListener = (appBarLayout, verticalOffset) -> {
            if (binding != null) {
                binding.swipeRefreshShop.setEnabled(verticalOffset == 0);
            }
        };
        binding.appBarShop.addOnOffsetChangedListener(appBarOffsetListener);

        binding.swipeRefreshShop.setOnRefreshListener(() ->
                shopViewModel.sincronizarConServidor((isRemoteSuccess, mensaje) -> {
                    if (!isAdded() || binding == null) return;
                    binding.swipeRefreshShop.setRefreshing(false);
                    if (getActivity() != null && mensaje != null) {
                        CustomTopSnackbar.showMessage(requireActivity(), mensaje);
                    }
                })
        );
    }

    private void observeViewModel() {
        shopViewModel.getTodosLosProductos().observe(getViewLifecycleOwner(), productos -> {
            masterList = productos != null ? productos : new ArrayList<>();
            applyFilters();
        });

        shopViewModel.getVistosRecientemente().observe(getViewLifecycleOwner(), vistos -> {
            if (binding == null) return;
            if (vistos != null && !vistos.isEmpty()) {
                binding.layoutVistosRecientemente.setVisibility(View.VISIBLE);
                binding.tvVistosCount.setText(String.valueOf(vistos.size()));
                vistosAdapter.updateList(vistos);
            } else {
                binding.layoutVistosRecientemente.setVisibility(View.GONE);
            }
        });

        shopViewModel.getBusquedasRecientes().observe(getViewLifecycleOwner(), this::renderizarChipsBusquedasRecientes);

        shopViewModel.getIsSyncing().observe(getViewLifecycleOwner(), syncing -> {
            if (binding != null && Boolean.FALSE.equals(syncing)) {
                binding.swipeRefreshShop.setRefreshing(false);
            }
        });
    }

    private void renderizarChipsBusquedasRecientes(List<BusquedaRecienteEntity> busquedas) {
        if (binding == null || getContext() == null) return;

        binding.containerChipsBusquedas.removeAllViews();
        if (busquedas == null || busquedas.isEmpty()) {
            binding.layoutBusquedasRecientes.setVisibility(View.GONE);
            return;
        }

        binding.layoutBusquedasRecientes.setVisibility(View.VISIBLE);
        Typeface chipTypeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD);

        int marginEndPx = dpToPx(8);
        int padHPx = dpToPx(10);
        int padVPx = dpToPx(5);
        int closePadPx = dpToPx(6);

        for (BusquedaRecienteEntity item : busquedas) {
            final String termino = item.terminoBusqueda;

            LinearLayout chipLayout = new LinearLayout(requireContext());
            chipLayout.setOrientation(LinearLayout.HORIZONTAL);
            chipLayout.setGravity(Gravity.CENTER_VERTICAL);
            chipLayout.setBackgroundResource(R.drawable.bg_badge_rounded);
            chipLayout.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#EAF6FF")));
            chipLayout.setPadding(padHPx, padVPx, padHPx, padVPx);

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            params.setMarginEnd(marginEndPx);
            chipLayout.setLayoutParams(params);

            TextView tvTermino = new TextView(requireContext());
            tvTermino.setText("🕒 " + termino);
            tvTermino.setTextColor(Color.parseColor("#0B2C5E"));
            tvTermino.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            tvTermino.setTypeface(chipTypeface);
            tvTermino.setOnClickListener(v -> {
                if (binding == null) return;
                binding.etSearchShop.setText(termino);
                binding.etSearchShop.setSelection(termino.length());
                currentQuery = normalizarTexto(termino);
                applyFilters();
                ocultarTeclado();
            });

            TextView tvEliminar = new TextView(requireContext());
            tvEliminar.setText("✕");
            tvEliminar.setTextColor(Color.parseColor("#64748B"));
            tvEliminar.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            tvEliminar.setTypeface(chipTypeface);
            tvEliminar.setPadding(closePadPx, 0, 0, 0);
            tvEliminar.setOnClickListener(v -> shopViewModel.eliminarBusqueda(termino));

            chipLayout.addView(tvTermino);
            chipLayout.addView(tvEliminar);
            binding.containerChipsBusquedas.addView(chipLayout);
        }
    }

    private void setupSearch() {
        binding.etSearchShop.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentQuery = normalizarTexto(s != null ? s.toString() : "");
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        binding.etSearchShop.setOnEditorActionListener((v, actionId, event) -> {
            boolean isEnterKey = event != null
                    && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                    && event.getAction() == KeyEvent.ACTION_DOWN;
            if (actionId == EditorInfo.IME_ACTION_SEARCH
                    || actionId == EditorInfo.IME_ACTION_DONE
                    || isEnterKey) {
                ejecutarBusquedaYGuardar();
                return true;
            }
            return false;
        });

        binding.btnShopBuscarAccion.setOnClickListener(v -> ejecutarBusquedaYGuardar());

        binding.tvLimpiarBusquedas.setOnClickListener(v -> {
            shopViewModel.limpiarHistorialBusquedas();
            if (getActivity() != null) {
                CustomTopSnackbar.showMessage(requireActivity(), "🧹 Historial de búsquedas limpiado");
            }
        });
    }

    private void ejecutarBusquedaYGuardar() {
        if (binding == null) return;
        String textoOriginal = binding.etSearchShop.getText() != null
                ? binding.etSearchShop.getText().toString().trim()
                : "";
        currentQuery = normalizarTexto(textoOriginal);
        if (!textoOriginal.isEmpty()) {
            shopViewModel.guardarBusqueda(textoOriginal);
        }
        applyFilters();
        ocultarTeclado();
    }

    private String normalizarTexto(String texto) {
        if (texto == null) return "";
        String trimmed = texto.trim().toLowerCase(Locale.ROOT);
        if (trimmed.isEmpty()) return "";
        String normalized = Normalizer.normalize(trimmed, Normalizer.Form.NFD);
        return normalized.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
    }

    private void ocultarTeclado() {
        if (binding == null || getContext() == null) return;
        InputMethodManager imm = (InputMethodManager) requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(binding.etSearchShop.getWindowToken(), 0);
        }
    }

    private void setupFilters() {
        binding.chipTodos.setChecked(true);

        binding.cgShopFilters.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                currentCategory = "Todos";
                applyFilters();
                return;
            }
            int id = checkedIds.get(0);
            if (id == R.id.chip_todos) currentCategory = "Todos";
            else if (id == R.id.chip_favoritos) currentCategory = "Favoritos";
            else if (id == R.id.chip_peluches) currentCategory = "Peluches";
            else if (id == R.id.chip_accesorios) currentCategory = "Accesorios";
            else if (id == R.id.chip_ropa) currentCategory = "Ropa";
            else if (id == R.id.chip_papeleria) currentCategory = "Papeleria";

            applyFilters();
        });
    }

    private void setupSorting() {
        binding.tvOrdenar.setOnClickListener(v -> {
            currentSortMode = (currentSortMode + 1) % 4;
            String text = "Ordenar por: Más relevantes ▾";
            if (currentSortMode == 0) text = "Ordenar por: Más relevantes ▾";
            else if (currentSortMode == 1) text = "Nombre (A-Z) ▾";
            else if (currentSortMode == 2) text = "Menor precio ▾";
            else if (currentSortMode == 3) text = "Mayor precio ▾";

            binding.tvOrdenar.setText(text);
            applyFilters();
        });
    }

    private void setupCartButton() {
        binding.layoutMascotCartButton.setOnClickListener(v -> {
            CartBottomSheetDialog dialog = new CartBottomSheetDialog();
            dialog.show(getChildFragmentManager(), "CartBottomSheetDialog");
        });

        binding.btnShopMisPedidos.setOnClickListener(v -> {
            HistorialPedidosBottomSheet historialSheet = new HistorialPedidosBottomSheet();
            historialSheet.show(getChildFragmentManager(), "HistorialPedidosBottomSheet");
        });

        binding.btnShopEstadoCloud.setOnClickListener(v -> {
            CloudSyncStatusBottomSheet syncSheet = new CloudSyncStatusBottomSheet();
            syncSheet.show(getChildFragmentManager(), "CloudSyncStatusBottomSheet");
        });
    }

    private void updateCartBadge(boolean animate) {
        if (binding == null) return;
        int count = cartManager.obtenerConteoTotal();
        binding.tvShopCartBadgeCount.setText(String.valueOf(count));

        if (animate && count > 0) {
            ScaleAnimation anim = new ScaleAnimation(
                    1.0f, 1.4f, 1.0f, 1.4f,
                    ScaleAnimation.RELATIVE_TO_SELF, 0.5f,
                    ScaleAnimation.RELATIVE_TO_SELF, 0.5f
            );
            anim.setDuration(250);
            anim.setRepeatCount(1);
            anim.setRepeatMode(ScaleAnimation.REVERSE);
            binding.tvShopCartBadgeCount.startAnimation(anim);
        }
    }

    private void applyFilters() {
        if (binding == null) return;

        List<ProductoEntity> filteredList = new ArrayList<>();

        for (ProductoEntity p : masterList) {
            boolean matchesCategory;
            if ("Todos".equals(currentCategory)) {
                matchesCategory = true;
            } else if ("Favoritos".equals(currentCategory)) {
                matchesCategory = p.isFavorite;
            } else {
                matchesCategory = p.category != null && p.category.equalsIgnoreCase(currentCategory);
            }

            String nombreLower = normalizarTexto(p.name);
            String descLower = normalizarTexto(p.description);
            String catLower = normalizarTexto(p.category);
            boolean matchesQuery = currentQuery.isEmpty()
                    || nombreLower.contains(currentQuery)
                    || descLower.contains(currentQuery)
                    || catLower.contains(currentQuery);

            if (matchesCategory && matchesQuery) {
                filteredList.add(p);
            }
        }

        if (currentSortMode == 1) {
            Collections.sort(filteredList, (p1, p2) -> {
                String n1 = p1.name != null ? p1.name : "";
                String n2 = p2.name != null ? p2.name : "";
                return n1.compareToIgnoreCase(n2);
            });
        } else if (currentSortMode == 2) {
            Collections.sort(filteredList, Comparator.comparingDouble(p -> p.price));
        } else if (currentSortMode == 3) {
            Collections.sort(filteredList, (p1, p2) -> Double.compare(p2.price, p1.price));
        }

        adapter.updateList(filteredList);

        if ("Favoritos".equals(currentCategory)) {
            binding.tvResultadosCount.setText("❤️ " + filteredList.size() + " favoritos guardados");
        } else {
            binding.tvResultadosCount.setText(filteredList.size() + " productos encontrados");
        }

        if (filteredList.isEmpty()) {
            binding.rvProductos.setVisibility(View.GONE);
            binding.layoutEmptyStateContainer.setVisibility(View.VISIBLE);
            binding.layoutEmptyState.getRoot().setVisibility(View.VISIBLE);
            if ("Favoritos".equals(currentCategory) && currentQuery.isEmpty()) {
                binding.layoutEmptyState.tvEmptyMessage.setText(
                        "Aún no tienes productos en ❤️ Favoritos.\n¡Toca el corazón en cualquier producto para guardarlo!"
                );
            } else {
                binding.layoutEmptyState.tvEmptyMessage.setText(
                        "No encontramos productos científicos con ese filtro"
                );
            }
        } else {
            binding.rvProductos.setVisibility(View.VISIBLE);
            binding.layoutEmptyStateContainer.setVisibility(View.GONE);
            binding.layoutEmptyState.getRoot().setVisibility(View.GONE);
        }
    }

    private void abrirDetalleProducto(ProductoEntity productoEntity) {
        if (productoEntity == null || getContext() == null) return;
        shopViewModel.marcarProductoComoVisto(productoEntity.id);
        Producto modelo = productoEntity.toProductoModel(requireContext());
        ProductoDetalleBottomSheet bottomSheet = ProductoDetalleBottomSheet.newInstance(
                modelo, productoEntity.isFavorite
        );
        bottomSheet.show(getChildFragmentManager(), "ProductoDetalleBottomSheet");
    }

    @Override
    public void onCartChanged() {
        if (isAdded() && getActivity() != null) {
            getActivity().runOnUiThread(() -> updateCartBadge(true));
        }
    }

    @Override
    public void onProductClick(ProductoEntity productoEntity) {
        abrirDetalleProducto(productoEntity);
    }

    @Override
    public void onVistoClick(ProductoEntity productoEntity) {
        abrirDetalleProducto(productoEntity);
    }

    @Override
    public void onToggleFavorito(ProductoEntity productoEntity, View heartView) {
        if (productoEntity == null) return;
        boolean nuevoEstado = !productoEntity.isFavorite;
        shopViewModel.toggleFavorito(productoEntity.id, productoEntity.isFavorite);

        if (getActivity() != null) {
            String msg = nuevoEstado
                    ? "❤️ ¡" + productoEntity.name + " guardado en tus Favoritos!"
                    : "🤍 Removido de Favoritos";
            CustomTopSnackbar.showMessage(requireActivity(), msg);
        }
    }

    @Override
    public void onOpenQr(ProductoEntity productoEntity) {
        if (productoEntity == null || getContext() == null) return;
        Producto modelo = productoEntity.toProductoModel(requireContext());
        QrProductoDialog qrDialog = QrProductoDialog.newInstance(modelo);
        qrDialog.show(getChildFragmentManager(), "QrProductoDialog");
    }

    @Override
    public void onAddToCart(ProductoEntity productoEntity, MaterialButton btn) {
        if (productoEntity == null || getContext() == null) return;
        Producto producto = productoEntity.toProductoModel(requireContext());
        String originalText = btn.getText().toString();
        ColorStateList originalColor = btn.getBackgroundTintList();

        btn.setText("¡Listo! ✓");
        btn.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#25D366")));

        cartManager.agregarProducto(producto);
        if (getActivity() != null) {
            CustomTopSnackbar.show(requireActivity(), producto.getNombre());
        }

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (isAdded() && btn != null) {
                btn.setText(originalText);
                btn.setBackgroundTintList(originalColor);
            }
        }, 1200);
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (binding != null && appBarOffsetListener != null) {
            binding.appBarShop.removeOnOffsetChangedListener(appBarOffsetListener);
        }
        cartManager.removeListener(this);
        binding = null;
    }
}
