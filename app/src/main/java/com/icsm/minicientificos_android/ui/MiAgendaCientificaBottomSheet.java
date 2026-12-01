package com.icsm.minicientificos_android.ui;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.provider.CalendarContract;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.icsm.minicientificos_android.R;
import com.icsm.minicientificos_android.data.local.entity.AgendaTallerEntity;
import com.icsm.minicientificos_android.data.repository.TallerRepository;
import com.icsm.minicientificos_android.databinding.BottomSheetMiAgendaCientificaBinding;
import com.icsm.minicientificos_android.utils.CientificoNotificationHelper;
import com.icsm.minicientificos_android.utils.WhatsAppHelper;

import java.util.List;

public class MiAgendaCientificaBottomSheet extends BottomSheetDialogFragment {

    private BottomSheetMiAgendaCientificaBinding binding;
    private TallerRepository repository;

    public MiAgendaCientificaBottomSheet() {
        // Required empty public constructor
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = BottomSheetMiAgendaCientificaBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        repository = TallerRepository.getInstance(requireContext());
        binding.btnCloseMiAgenda.setOnClickListener(v -> dismiss());

        observarAgenda();
    }

    private void observarAgenda() {
        repository.observarMiAgendaLive().observe(getViewLifecycleOwner(), agendaItems -> {
            if (binding == null) return;

            if (agendaItems == null || agendaItems.isEmpty()) {
                binding.layoutEmptyMiAgenda.setVisibility(View.VISIBLE);
                binding.containerAgendaItems.setVisibility(View.GONE);
                binding.containerAgendaItems.removeAllViews();
            } else {
                binding.layoutEmptyMiAgenda.setVisibility(View.GONE);
                binding.containerAgendaItems.setVisibility(View.VISIBLE);
                renderizarAgendaItems(agendaItems);
            }
        });
    }

    private void renderizarAgendaItems(List<AgendaTallerEntity> items) {
        if (binding == null || getContext() == null) return;
        binding.containerAgendaItems.removeAllViews();

        for (AgendaTallerEntity item : items) {
            MaterialCardView card = new MaterialCardView(requireContext());
            LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            cardLp.setMargins(0, 0, 0, 24);
            card.setLayoutParams(cardLp);
            card.setRadius(24);
            card.setCardElevation(4);
            card.setCardBackgroundColor(Color.parseColor("#1E293B"));
            card.setStrokeColor(Color.parseColor("#00A8E8"));
            card.setStrokeWidth(2);

            LinearLayout content = new LinearLayout(requireContext());
            content.setOrientation(LinearLayout.VERTICAL);
            content.setPadding(24, 20, 24, 20);

            // FILA CABECERA: TÍTULO Y BOTÓN ELIMINAR
            LinearLayout headerRow = new LinearLayout(requireContext());
            headerRow.setOrientation(LinearLayout.HORIZONTAL);
            headerRow.setGravity(android.view.Gravity.CENTER_VERTICAL);

            TextView tvTitulo = new TextView(requireContext());
            LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            tvTitulo.setLayoutParams(titleLp);
            tvTitulo.setText("🔬 " + item.tituloTaller);
            tvTitulo.setTextColor(Color.parseColor("#FACC15"));
            tvTitulo.setTextSize(16);
            tvTitulo.setTypeface(null, Typeface.BOLD);

            ImageButton btnTrash = new ImageButton(requireContext());
            btnTrash.setImageResource(R.drawable.ic_trash);
            btnTrash.setBackgroundColor(Color.TRANSPARENT);
            btnTrash.setColorFilter(Color.parseColor("#EF4444"));
            btnTrash.setOnClickListener(v -> repository.eliminarDeMiAgenda(item.tallerId));

            headerRow.addView(tvTitulo);
            headerRow.addView(btnTrash);

            // DETALLES: MODALIDAD Y HORARIO
            TextView tvDetalles = new TextView(requireContext());
            tvDetalles.setText("📍 Modalidad: " + item.modalidadElegida + "\n📅 Horario: " + item.horario);
            tvDetalles.setTextColor(Color.WHITE);
            tvDetalles.setTextSize(12);
            tvDetalles.setPadding(0, 8, 0, 8);

            TextView tvMateriales = new TextView(requireContext());
            tvMateriales.setText("🧰 Materiales: " + item.materialesResumen);
            tvMateriales.setTextColor(Color.parseColor("#94A3B8"));
            tvMateriales.setTextSize(11);

            // FILA 3 BOTONES DE ACCIÓN
            LinearLayout btnRow = new LinearLayout(requireContext());
            btnRow.setOrientation(LinearLayout.VERTICAL);
            btnRow.setPadding(0, 16, 0, 0);

            MaterialButton btnCalendario = new MaterialButton(requireContext());
            btnCalendario.setText("📆 Agendar en Calendario del Celular");
            btnCalendario.setTextColor(Color.parseColor("#0B2C5E"));
            btnCalendario.setBackgroundColor(Color.parseColor("#FACC15"));
            btnCalendario.setCornerRadius(18);
            btnCalendario.setTextSize(12);
            btnCalendario.setOnClickListener(v -> exportarACalendarioAndroid(item));

            MaterialButton btnNotificacion = new MaterialButton(requireContext());
            btnNotificacion.setText("🔔 Probar Alerta / Recordatorio");
            btnNotificacion.setTextColor(Color.WHITE);
            btnNotificacion.setBackgroundColor(Color.parseColor("#00A8E8"));
            btnNotificacion.setCornerRadius(18);
            btnNotificacion.setTextSize(12);
            btnNotificacion.setOnClickListener(v -> {
                CientificoNotificationHelper.mostrarNotificacionTaller(requireContext(), item);
                Toast.makeText(requireContext(), "🚀 ¡Notificación enviada a la barra superior!", Toast.LENGTH_SHORT).show();
            });

            MaterialButton btnWa = new MaterialButton(requireContext());
            btnWa.setText("💬 Confirmar Inscripción por WhatsApp");
            btnWa.setTextColor(Color.WHITE);
            btnWa.setBackgroundColor(Color.parseColor("#16A34A"));
            btnWa.setCornerRadius(18);
            btnWa.setTextSize(12);
            btnWa.setOnClickListener(v -> WhatsAppHelper.abrirConsultaContacto(
                    requireContext(),
                    "Mini Científico",
                    "No especificado",
                    "No especificado",
                    "Inscripción Taller: " + item.tituloTaller,
                    "¡Hola! Quisiera confirmar mi vacante para el taller " + item.tituloTaller + " en modalidad " + item.modalidadElegida + "."
            ));

            btnRow.addView(btnCalendario);
            btnRow.addView(btnNotificacion);
            btnRow.addView(btnWa);

            content.addView(headerRow);
            content.addView(tvDetalles);
            content.addView(tvMateriales);
            content.addView(btnRow);

            card.addView(content);
            binding.containerAgendaItems.addView(card);
        }
    }

    private void exportarACalendarioAndroid(AgendaTallerEntity item) {
        if (item == null || getContext() == null) return;
        try {
            Intent intent = new Intent(Intent.ACTION_INSERT);
            intent.setData(CalendarContract.Events.CONTENT_URI);
            intent.putExtra(CalendarContract.Events.TITLE, "🔬 Taller Mini Científicos: " + item.tituloTaller);
            intent.putExtra(CalendarContract.Events.DESCRIPTION,
                    "Modalidad: " + item.modalidadElegida + "\nHorario: " + item.horario + "\nMateriales: " + item.materialesResumen + "\nConsultas WhatsApp: +51 916 313 634");
            intent.putExtra(CalendarContract.Events.EVENT_LOCATION, "Laboratorio Mini Científicos ICSM / Virtual Zoom");

            startActivity(intent);
            Toast.makeText(requireContext(), "📆 ¡Abriendo Calendario de Android para agendar!", Toast.LENGTH_SHORT).show();
        } catch (Throwable e) {
            Toast.makeText(requireContext(), "No se pudo abrir la app de Calendario.", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
