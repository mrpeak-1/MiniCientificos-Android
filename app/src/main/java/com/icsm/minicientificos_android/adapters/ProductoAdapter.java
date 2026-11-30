package com.icsm.minicientificos_android.adapters;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.OvershootInterpolator;
import android.view.animation.ScaleAnimation;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.icsm.minicientificos_android.R;
import com.icsm.minicientificos_android.data.local.entity.ProductoEntity;
import com.icsm.minicientificos_android.databinding.ItemProductoBinding;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class ProductoAdapter extends RecyclerView.Adapter<ProductoAdapter.ProductoViewHolder> {

    private static final String PAYLOAD_FAVORITE = "PAYLOAD_FAVORITE";

    public interface OnProductClickListener {
        void onProductClick(ProductoEntity productoEntity);
        void onAddToCart(ProductoEntity productoEntity, MaterialButton btn);
        void onToggleFavorito(ProductoEntity productoEntity, View heartView);
        void onOpenQr(ProductoEntity productoEntity);
    }

    private List<ProductoEntity> items = new ArrayList<>();
    private final OnProductClickListener listener;

    public ProductoAdapter(OnProductClickListener listener) {
        this.listener = listener;
    }

    public void updateList(List<ProductoEntity> newItems) {
        final List<ProductoEntity> oldList = this.items;
        final List<ProductoEntity> updatedList = newItems != null ? new ArrayList<>(newItems) : new ArrayList<>();

        DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override
            public int getOldListSize() {
                return oldList.size();
            }

            @Override
            public int getNewListSize() {
                return updatedList.size();
            }

            @Override
            public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
                return Objects.equals(oldList.get(oldItemPosition).id, updatedList.get(newItemPosition).id);
            }

            @Override
            public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
                ProductoEntity o = oldList.get(oldItemPosition);
                ProductoEntity n = updatedList.get(newItemPosition);
                return o.isFavorite == n.isFavorite
                        && Double.compare(o.price, n.price) == 0
                        && o.stock == n.stock
                        && Objects.equals(o.name, n.name)
                        && Objects.equals(o.description, n.description)
                        && Objects.equals(o.category, n.category)
                        && Objects.equals(o.drawableName, n.drawableName)
                        && Objects.equals(o.topTagText, n.topTagText)
                        && Objects.equals(o.badgeChipText, n.badgeChipText);
            }

            @Nullable
            @Override
            public Object getChangePayload(int oldItemPosition, int newItemPosition) {
                ProductoEntity o = oldList.get(oldItemPosition);
                ProductoEntity n = updatedList.get(newItemPosition);
                if (o.isFavorite != n.isFavorite && Objects.equals(o.name, n.name)) {
                    return PAYLOAD_FAVORITE;
                }
                return super.getChangePayload(oldItemPosition, newItemPosition);
            }
        });

        this.items = updatedList;
        diffResult.dispatchUpdatesTo(this);
    }

    /**
     * Animación elástica de latido (0.7f -> 1.25f -> 1.0f) con OvershootInterpolator.
     */
    public static void animarLatidoCorazon(View view) {
        if (view == null) return;
        view.clearAnimation();

        ScaleAnimation pulseUp = new ScaleAnimation(
                0.7f, 1.25f,
                0.7f, 1.25f,
                Animation.RELATIVE_TO_SELF, 0.5f,
                Animation.RELATIVE_TO_SELF, 0.5f
        );
        pulseUp.setDuration(220);
        pulseUp.setInterpolator(new OvershootInterpolator(2.2f));
        pulseUp.setFillAfter(false);

        pulseUp.setAnimationListener(new Animation.AnimationListener() {
            @Override
            public void onAnimationStart(Animation animation) {
            }

            @Override
            public void onAnimationEnd(Animation animation) {
                ScaleAnimation settle = new ScaleAnimation(
                        1.25f, 1.0f,
                        1.25f, 1.0f,
                        Animation.RELATIVE_TO_SELF, 0.5f,
                        Animation.RELATIVE_TO_SELF, 0.5f
                );
                settle.setDuration(150);
                settle.setInterpolator(new OvershootInterpolator(1.2f));
                view.startAnimation(settle);
            }

            @Override
            public void onAnimationRepeat(Animation animation) {
            }
        });

        view.startAnimation(pulseUp);
    }

    @NonNull
    @Override
    public ProductoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemProductoBinding binding = ItemProductoBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ProductoViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductoViewHolder holder, int position) {
        holder.bind(items.get(position), listener);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductoViewHolder holder, int position, @NonNull List<Object> payloads) {
        if (!payloads.isEmpty() && payloads.contains(PAYLOAD_FAVORITE)) {
            holder.bindFavoriteOnly(items.get(position), listener);
        } else {
            super.onBindViewHolder(holder, position, payloads);
        }
    }

    @Override
    public int getItemCount() {
        return items != null ? items.size() : 0;
    }

    static class ProductoViewHolder extends RecyclerView.ViewHolder {
        private final ItemProductoBinding binding;

        ProductoViewHolder(@NonNull ItemProductoBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bindFavoriteOnly(ProductoEntity item, OnProductClickListener listener) {
            actualizarVisualCorazon(item.isFavorite);
            binding.btnFavoritoCard.setOnClickListener(v -> {
                animarLatidoCorazon(binding.btnFavoritoCard);
                if (listener != null) {
                    listener.onToggleFavorito(item, binding.btnFavoritoCard);
                }
            });
            binding.getRoot().setOnClickListener(v -> {
                if (listener != null) {
                    listener.onProductClick(item);
                }
            });
        }

        private void actualizarVisualCorazon(boolean isFavorite) {
            if (isFavorite) {
                binding.btnFavoritoCard.setText("❤️");
                binding.btnFavoritoCard.setTextColor(Color.parseColor("#E11D48"));
            } else {
                binding.btnFavoritoCard.setText("🤍");
                binding.btnFavoritoCard.setTextColor(Color.parseColor("#94A3B8"));
            }
        }

        void bind(ProductoEntity item, OnProductClickListener listener) {
            binding.tvNombre.setText(item.name != null ? item.name : "Producto");
            binding.tvDescripcion.setText(item.description != null ? item.description : "");
            binding.tvPrecio.setText(String.format(Locale.US, "S/ %.2f", item.price));
            binding.ivProducto.setImageResource(
                    item.resolveDrawableResId(binding.getRoot().getContext())
            );

            // Top Tag (Eco, Hecho a mano, Nuevo)
            if (item.topTagText != null && !item.topTagText.isEmpty()) {
                binding.tvTopTag.setVisibility(View.VISIBLE);
                binding.tvTopTag.setText(item.topTagText);
                binding.tvTopTag.setBackgroundResource(R.drawable.bg_badge_rounded);
                switch (item.topTagText.toLowerCase(Locale.ROOT)) {
                    case "eco":
                        binding.tvTopTag.setTextColor(Color.WHITE);
                        binding.tvTopTag.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#2E7D32")));
                        break;
                    case "hecho a mano":
                        binding.tvTopTag.setTextColor(Color.WHITE);
                        binding.tvTopTag.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#E65100")));
                        break;
                    case "nuevo":
                        binding.tvTopTag.setTextColor(Color.WHITE);
                        binding.tvTopTag.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#00838F")));
                        break;
                    default:
                        binding.tvTopTag.setBackgroundTintList(null);
                        binding.tvTopTag.setBackgroundResource(R.drawable.bg_washi_tape);
                }
            } else {
                binding.tvTopTag.setVisibility(View.GONE);
            }

            // Badge Chip Inferior
            if (item.badgeChipText != null && !item.badgeChipText.isEmpty()) {
                binding.tvBadgeChip.setVisibility(View.VISIBLE);
                binding.tvBadgeChip.setText(item.badgeChipText);
            } else {
                binding.tvBadgeChip.setVisibility(View.GONE);
            }

            // Botón Favorito ❤️ / 🤍
            actualizarVisualCorazon(item.isFavorite);

            binding.btnFavoritoCard.setOnClickListener(v -> {
                animarLatidoCorazon(binding.btnFavoritoCard);
                if (listener != null) {
                    listener.onToggleFavorito(item, binding.btnFavoritoCard);
                }
            });

            // Botón Tarjeta QR Científica 🏁
            binding.btnQrCard.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onOpenQr(item);
                }
            });

            // Clic en tarjeta -> Detalle
            binding.getRoot().setOnClickListener(v -> {
                if (listener != null) {
                    listener.onProductClick(item);
                }
            });

            // Clic en botón Agregar al Carrito
            binding.btnAgregar.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onAddToCart(item, binding.btnAgregar);
                }
            });
        }
    }
}
