package com.icsm.minicientificos_android.adapters;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.icsm.minicientificos_android.data.local.entity.PedidoHistorialEntity;
import com.icsm.minicientificos_android.databinding.ItemPedidoHistorialBinding;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PedidoHistorialAdapter extends RecyclerView.Adapter<PedidoHistorialAdapter.PedidoViewHolder> {

    public interface OnPedidoActionListener {
        void onReordenar(PedidoHistorialEntity pedido);
        void onDescargarPdf(PedidoHistorialEntity pedido);
        void onReenviarWhatsapp(PedidoHistorialEntity pedido);
    }

    private final List<PedidoHistorialEntity> pedidos = new ArrayList<>();
    private final OnPedidoActionListener listener;

    public PedidoHistorialAdapter(OnPedidoActionListener listener) {
        this.listener = listener;
    }

    public void updateList(List<PedidoHistorialEntity> nuevaLista) {
        pedidos.clear();
        if (nuevaLista != null) {
            pedidos.addAll(nuevaLista);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public PedidoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemPedidoHistorialBinding binding = ItemPedidoHistorialBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false
        );
        return new PedidoViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull PedidoViewHolder holder, int position) {
        holder.bind(pedidos.get(position));
    }

    @Override
    public int getItemCount() {
        return pedidos.size();
    }

    class PedidoViewHolder extends RecyclerView.ViewHolder {

        private final ItemPedidoHistorialBinding binding;

        public PedidoViewHolder(@NonNull ItemPedidoHistorialBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(PedidoHistorialEntity pedido) {
            binding.tvPedidoCodigo.setText(pedido.codigoOrden != null ? pedido.codigoOrden : "#MC-2026");
            binding.tvPedidoFechaHora.setText(pedido.fechaHora != null ? pedido.fechaHora : "");

            if ("SINCRONIZADO_CLOUD".equals(pedido.estadoSincronizacion)) {
                binding.tvPedidoBadgeEstado.setText("✓ SQLite + Cloud");
                binding.tvPedidoBadgeEstado.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#DCFCE7")));
                binding.tvPedidoBadgeEstado.setTextColor(Color.parseColor("#15803D"));
            } else {
                binding.tvPedidoBadgeEstado.setText("✓ Guardado en SQLite");
                binding.tvPedidoBadgeEstado.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#DCFCE7")));
                binding.tvPedidoBadgeEstado.setTextColor(Color.parseColor("#15803D"));
            }

            String cliente = (pedido.nombreCliente != null && !pedido.nombreCliente.trim().isEmpty())
                    ? pedido.nombreCliente.trim() : "Mini Científico";
            String ubicacionCorta = extraerUbicacionCorta(pedido.direccionCompleta);
            binding.tvPedidoClienteUbicacion.setText("👤 " + cliente + " · 📍 " + ubicacionCorta);

            String resumen = (pedido.resumenTextoLegible != null && !pedido.resumenTextoLegible.trim().isEmpty())
                    ? pedido.resumenTextoLegible
                    : pedido.totalUnidades + " productos científicos";
            binding.tvPedidoResumenProductos.setText(resumen);

            if (pedido.cuponAplicado != null && !pedido.cuponAplicado.trim().isEmpty() && pedido.descuento > 0) {
                binding.tvPedidoCuponInfo.setText(String.format(
                        Locale.US,
                        "🏷️ Cupón %s (-S/ %.2f)",
                        pedido.cuponAplicado, pedido.descuento
                ));
                binding.tvPedidoCuponInfo.setTextColor(Color.parseColor("#15803D"));
            } else {
                binding.tvPedidoCuponInfo.setText(String.format(
                        Locale.US,
                        "📦 %d %s",
                        pedido.totalUnidades,
                        pedido.totalUnidades == 1 ? "unidad" : "unidades"
                ));
                binding.tvPedidoCuponInfo.setTextColor(Color.parseColor("#64748B"));
            }

            binding.tvPedidoTotalFinal.setText(String.format(Locale.US, "S/ %.2f", pedido.totalFinal));

            binding.btnReordenarPedido.setOnClickListener(v -> {
                if (listener != null) listener.onReordenar(pedido);
            });

            binding.btnDescargarVoucherPdf.setOnClickListener(v -> {
                if (listener != null) listener.onDescargarPdf(pedido);
            });

            binding.btnReenviarPedidoWhatsapp.setOnClickListener(v -> {
                if (listener != null) listener.onReenviarWhatsapp(pedido);
            });
        }

        private String extraerUbicacionCorta(String direccionCompleta) {
            if (direccionCompleta == null || direccionCompleta.trim().isEmpty()) {
                return "Lima, Perú";
            }
            if (direccionCompleta.contains(" · ")) {
                String[] partes = direccionCompleta.split(" · ");
                if (partes.length > 1 && !partes[1].trim().isEmpty()) {
                    return partes[1].trim();
                }
            }
            return direccionCompleta.trim();
        }
    }
}
