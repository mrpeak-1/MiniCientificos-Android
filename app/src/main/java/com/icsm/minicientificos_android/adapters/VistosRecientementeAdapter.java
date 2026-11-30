package com.icsm.minicientificos_android.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.icsm.minicientificos_android.data.local.entity.ProductoEntity;
import com.icsm.minicientificos_android.databinding.ItemProductoVistoMiniBinding;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class VistosRecientementeAdapter extends RecyclerView.Adapter<VistosRecientementeAdapter.VistoViewHolder> {

    public interface OnVistoClickListener {
        void onVistoClick(ProductoEntity productoEntity);
    }

    private List<ProductoEntity> items = new ArrayList<>();
    private final OnVistoClickListener listener;

    public VistosRecientementeAdapter(OnVistoClickListener listener) {
        this.listener = listener;
    }

    public void updateList(List<ProductoEntity> newItems) {
        this.items = newItems != null ? new ArrayList<>(newItems) : new ArrayList<>();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VistoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemProductoVistoMiniBinding binding = ItemProductoVistoMiniBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new VistoViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull VistoViewHolder holder, int position) {
        holder.bind(items.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return items != null ? items.size() : 0;
    }

    static class VistoViewHolder extends RecyclerView.ViewHolder {
        private final ItemProductoVistoMiniBinding binding;

        VistoViewHolder(@NonNull ItemProductoVistoMiniBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(ProductoEntity item, OnVistoClickListener listener) {
            binding.ivMiniProducto.setImageResource(
                    item.resolveDrawableResId(binding.getRoot().getContext())
            );
            binding.tvMiniNombre.setText(item.name != null ? item.name : "Producto");
            binding.tvMiniPrecio.setText(String.format(Locale.US, "S/ %.2f", item.price));
            binding.tvMiniFavBadge.setVisibility(item.isFavorite ? View.VISIBLE : View.GONE);

            binding.getRoot().setOnClickListener(v -> {
                if (listener != null) {
                    listener.onVistoClick(item);
                }
            });
        }
    }
}
