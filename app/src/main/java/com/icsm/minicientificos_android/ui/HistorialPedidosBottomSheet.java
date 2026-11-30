package com.icsm.minicientificos_android.ui;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.icsm.minicientificos_android.adapters.PedidoHistorialAdapter;
import com.icsm.minicientificos_android.cart.CartManager;
import com.icsm.minicientificos_android.data.local.AppDatabase;
import com.icsm.minicientificos_android.data.local.entity.CartItemEntity;
import com.icsm.minicientificos_android.data.local.entity.PedidoHistorialEntity;
import com.icsm.minicientificos_android.databinding.BottomSheetHistorialPedidosBinding;
import com.icsm.minicientificos_android.models.Producto;
import com.icsm.minicientificos_android.utils.OrdenCompraPdfGenerator;
import com.icsm.minicientificos_android.utils.WhatsAppHelper;

import java.util.List;

public class HistorialPedidosBottomSheet extends BottomSheetDialogFragment
        implements PedidoHistorialAdapter.OnPedidoActionListener {

    private BottomSheetHistorialPedidosBinding binding;
    private PedidoHistorialAdapter adapter;

    public HistorialPedidosBottomSheet() {
        // Required empty constructor
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        BottomSheetDialog dialog = (BottomSheetDialog) super.onCreateDialog(savedInstanceState);
        dialog.setOnShowListener(dialogInterface -> {
            BottomSheetDialog bsd = (BottomSheetDialog) dialogInterface;
            FrameLayout bottomSheet = bsd.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bottomSheet != null) {
                BottomSheetBehavior<FrameLayout> behavior = BottomSheetBehavior.from(bottomSheet);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
                behavior.setSkipCollapsed(true);
            }
        });
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = BottomSheetHistorialPedidosBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        setupRecyclerView();
        setupListeners();
        observarPedidosSqlite();
    }

    private void setupRecyclerView() {
        adapter = new PedidoHistorialAdapter(this);
        binding.rvHistorialPedidos.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvHistorialPedidos.setAdapter(adapter);
    }

    private void setupListeners() {
        binding.btnCerrarHistorial.setOnClickListener(v -> dismiss());
        binding.btnExplorarTiendaDesdeHistorial.setOnClickListener(v -> dismiss());

        binding.btnHistorialEstadoCloud.setOnClickListener(v -> {
            dismiss();
            if (getParentFragmentManager() != null) {
                CloudSyncStatusBottomSheet syncSheet = new CloudSyncStatusBottomSheet();
                syncSheet.show(getParentFragmentManager(), "CloudSyncStatusBottomSheet");
            }
        });
    }

    private void observarPedidosSqlite() {
        AppDatabase.getInstance(requireContext())
                .pedidoDao()
                .observarHistorialPedidos()
                .observe(getViewLifecycleOwner(), pedidos -> {
                    if (binding == null) return;
                    int total = pedidos != null ? pedidos.size() : 0;
                    binding.tvHistorialContadorOrdenes.setText(
                            total + (total == 1 ? " orden guardada en SQLite" : " órdenes guardadas en SQLite")
                    );

                    if (total == 0) {
                        binding.llHistorialEmptyState.setVisibility(View.VISIBLE);
                        binding.rvHistorialPedidos.setVisibility(View.GONE);
                    } else {
                        binding.llHistorialEmptyState.setVisibility(View.GONE);
                        binding.rvHistorialPedidos.setVisibility(View.VISIBLE);
                        adapter.updateList(pedidos);
                    }
                });
    }

    @Override
    public void onReordenar(PedidoHistorialEntity pedido) {
        if (getContext() == null || pedido == null) return;
        List<CartItemEntity> itemsGuardados = OrdenCompraPdfGenerator.parsearItemsDesdeJson(pedido.resumenItemsJson);
        if (itemsGuardados.isEmpty()) {
            Toast.makeText(requireContext(), "No se encontraron productos reconstruibles en esta orden.", Toast.LENGTH_SHORT).show();
            return;
        }

        CartManager cartManager = CartManager.getInstance();
        for (CartItemEntity entity : itemsGuardados) {
            Producto producto = CartManager.reconstruirProducto(requireContext(), entity);
            cartManager.agregarProductoConCantidad(producto, Math.max(1, entity.cantidad));
        }

        if (pedido.cuponAplicado != null && !pedido.cuponAplicado.trim().isEmpty()) {
            cartManager.aplicarCupon(pedido.cuponAplicado);
        }

        if (getActivity() != null) {
            CustomTopSnackbar.showMessage(requireActivity(), "✨ ¡Productos cargados nuevamente en tu carrito!");
        }

        dismiss();
        if (getParentFragmentManager() != null) {
            CartBottomSheetDialog cartSheet = new CartBottomSheetDialog();
            cartSheet.show(getParentFragmentManager(), "CartBottomSheet");
        }
    }

    @Override
    public void onDescargarPdf(PedidoHistorialEntity pedido) {
        if (getContext() == null || pedido == null) return;
        OrdenCompraPdfGenerator.generarYCompartirPdf(requireContext(), pedido);
    }

    @Override
    public void onReenviarWhatsapp(PedidoHistorialEntity pedido) {
        if (getContext() == null || pedido == null) return;
        List<CartItemEntity> items = OrdenCompraPdfGenerator.parsearItemsDesdeJson(pedido.resumenItemsJson);
        WhatsAppHelper.reenviarPedidoHistorial(requireContext(), pedido, items);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
