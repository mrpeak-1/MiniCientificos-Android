package com.icsm.minicientificos_android.ui;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.icsm.minicientificos_android.R;
import com.icsm.minicientificos_android.adapters.ProductoAdapter;
import com.icsm.minicientificos_android.cart.CartManager;
import com.icsm.minicientificos_android.data.local.entity.ProductoEntity;
import com.icsm.minicientificos_android.databinding.DialogDetalleProductoBinding;
import com.icsm.minicientificos_android.models.Producto;
import com.icsm.minicientificos_android.ui.viewmodel.ShopViewModel;

import java.util.Locale;

public class ProductoDetalleBottomSheet extends BottomSheetDialogFragment {

    private static final String ARG_ID = "arg_id";
    private static final String ARG_NOMBRE = "arg_nombre";
    private static final String ARG_DESCRIPCION = "arg_descripcion";
    private static final String ARG_PRECIO = "arg_precio";
    private static final String ARG_CATEGORIA = "arg_categoria";
    private static final String ARG_STOCK = "arg_stock";
    private static final String ARG_DRAWABLE = "arg_drawable";
    private static final String ARG_TOP_TAG = "arg_top_tag";
    private static final String ARG_BADGE_CHIP = "arg_badge_chip";
    private static final String ARG_FAVORITE = "arg_favorite";

    private DialogDetalleProductoBinding binding;
    private ShopViewModel shopViewModel;
    private Producto producto;
    private boolean isFavoriteActual = false;
    private int cantidadActual = 1;

    public ProductoDetalleBottomSheet() {
        // Constructor vacío requerido por FragmentManager
    }

    public ProductoDetalleBottomSheet(Producto producto) {
        this.producto = producto;
    }

    public static ProductoDetalleBottomSheet newInstance(@NonNull Producto producto, boolean isFavoriteInicial) {
        ProductoDetalleBottomSheet sheet = new ProductoDetalleBottomSheet();
        Bundle args = new Bundle();
        args.putString(ARG_ID, producto.getId());
        args.putString(ARG_NOMBRE, producto.getNombre());
        args.putString(ARG_DESCRIPCION, producto.getDescripcion());
        args.putDouble(ARG_PRECIO, producto.getPrecio());
        args.putString(ARG_CATEGORIA, producto.getCategoria());
        args.putInt(ARG_STOCK, producto.getStock());
        args.putInt(ARG_DRAWABLE, producto.getDrawableResId());
        args.putString(ARG_TOP_TAG, producto.getTopTag());
        args.putString(ARG_BADGE_CHIP, producto.getBadgeChip());
        args.putBoolean(ARG_FAVORITE, isFavoriteInicial);
        sheet.setArguments(args);
        return sheet;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Bundle args = getArguments();
        if (producto == null && args != null) {
            producto = new Producto(
                    args.getString(ARG_ID, "P001"),
                    args.getString(ARG_NOMBRE, "Producto Científico"),
                    args.getString(ARG_DESCRIPCION, ""),
                    args.getDouble(ARG_PRECIO, 0.0),
                    args.getString(ARG_CATEGORIA, "Accesorios"),
                    args.getInt(ARG_STOCK, 20),
                    args.getInt(ARG_DRAWABLE, R.drawable.ic_flask),
                    args.getString(ARG_TOP_TAG, null),
                    args.getString(ARG_BADGE_CHIP, null)
            );
            isFavoriteActual = args.getBoolean(ARG_FAVORITE, false);
        } else if (args != null) {
            isFavoriteActual = args.getBoolean(ARG_FAVORITE, false);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = DialogDetalleProductoBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (producto == null) {
            dismiss();
            return;
        }

        shopViewModel = new ViewModelProvider(requireActivity()).get(ShopViewModel.class);

        setupData();
        observarEstadoFavoritoLive();
        setupListeners();
    }

    private void setupData() {
        binding.ivProductoDetalle.setImageResource(producto.getDrawableResId());
        binding.tvNombreProducto.setText(producto.getNombre());
        binding.tvDescripcionProducto.setText(producto.getDescripcion());
        binding.tvPrecioProducto.setText(String.format(Locale.US, "S/ %.2f", producto.getPrecio()));
        binding.tvCategoria.setText(producto.getCategoria());

        if (producto.getBadgeChip() != null && !producto.getBadgeChip().isEmpty()) {
            binding.tvBadge.setVisibility(View.VISIBLE);
            binding.tvBadge.setText(producto.getBadgeChip());
        } else {
            binding.tvBadge.setVisibility(View.GONE);
        }

        binding.tvCantidad.setText(String.valueOf(cantidadActual));
        actualizarVisualCorazon();
    }

    private void observarEstadoFavoritoLive() {
        shopViewModel.getTodosLosProductos().observe(getViewLifecycleOwner(), lista -> {
            if (lista == null || producto == null || binding == null) return;
            for (ProductoEntity entity : lista) {
                if (entity.id.equals(producto.getId())) {
                    isFavoriteActual = entity.isFavorite;
                    actualizarVisualCorazon();
                    break;
                }
            }
        });
    }

    private void actualizarVisualCorazon() {
        if (binding == null) return;
        if (isFavoriteActual) {
            binding.btnFavoritoDetalle.setText("❤️");
            binding.btnFavoritoDetalle.setTextColor(Color.parseColor("#E11D48"));
        } else {
            binding.btnFavoritoDetalle.setText("🤍");
            binding.btnFavoritoDetalle.setTextColor(Color.parseColor("#94A3B8"));
        }
    }

    private void setupListeners() {
        binding.btnFavoritoDetalle.setOnClickListener(v -> {
            ProductoAdapter.animarLatidoCorazon(binding.btnFavoritoDetalle);
            boolean nuevoEstado = !isFavoriteActual;
            shopViewModel.toggleFavorito(producto.getId(), isFavoriteActual);
            isFavoriteActual = nuevoEstado;
            actualizarVisualCorazon();

            if (getActivity() != null) {
                String mensaje = nuevoEstado
                        ? "❤️ ¡" + producto.getNombre() + " guardado en tus Favoritos!"
                        : "🤍 Removido de Favoritos";
                CustomTopSnackbar.showMessage(requireActivity(), mensaje);
            }
        });

        binding.btnVerQrDetalle.setOnClickListener(v -> {
            QrProductoDialog qrDialog = QrProductoDialog.newInstance(producto);
            qrDialog.show(getParentFragmentManager(), "QrProductoDialog");
        });

        binding.btnMinus.setOnClickListener(v -> {
            if (cantidadActual > 1) {
                cantidadActual--;
                binding.tvCantidad.setText(String.valueOf(cantidadActual));
            }
        });

        binding.btnPlus.setOnClickListener(v -> {
            if (cantidadActual < producto.getStock()) {
                cantidadActual++;
                binding.tvCantidad.setText(String.valueOf(cantidadActual));
            } else {
                Toast.makeText(requireContext(), "Stock máximo alcanzado", Toast.LENGTH_SHORT).show();
            }
        });

        binding.btnAgregarCarritoModal.setOnClickListener(v -> {
            CartManager manager = CartManager.getInstance();
            manager.agregarProductoConCantidad(producto, cantidadActual);
            if (getActivity() != null) {
                CustomTopSnackbar.show(requireActivity(), producto.getNombre());
            }
            dismiss();
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
