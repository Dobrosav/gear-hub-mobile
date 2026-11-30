package rs.etf.vd263337m.gear_hub_mobile.ui.catalog;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatButton;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import rs.etf.vd263337m.gear_hub_mobile.MainActivity;
import rs.etf.vd263337m.gear_hub_mobile.R;
import rs.etf.vd263337m.gear_hub_mobile.data.DataRepository;
import rs.etf.vd263337m.gear_hub_mobile.model.Equipment;
import rs.etf.vd263337m.gear_hub_mobile.model.Rental;
import rs.etf.vd263337m.gear_hub_mobile.util.AssetImageLoader;
import rs.etf.vd263337m.gear_hub_mobile.util.FormatUtils;

public class EquipmentDetailFragment extends Fragment {

    private static final String ARG_EQUIPMENT_ID = "equipment_id";
    private static final int FIRST_SLOT_HOUR = 10;
    private static final int LAST_SLOT_END_HOUR = 20;

    private static class TimeSlot {
        final int startHour;
        final int endHour;
        final String label;
        final boolean available;
        final boolean past;

        TimeSlot(int startHour, int endHour, boolean available, boolean past) {
            this.startHour = startHour;
            this.endHour = endHour;
            this.label = String.format(Locale.US, "%02d:00 – %02d:00", startHour, endHour);
            this.available = available;
            this.past = past;
        }
    }

    private DataRepository repo;
    private String equipmentId;
    private Equipment equipment;
    private final Calendar selectedDate = Calendar.getInstance();
    private final List<TimeSlot> slots = new ArrayList<>();

    private int selectedStartHour = -1;
    private int selectedStartMinute = 0;
    private int selectedEndHour = -1;
    private int selectedEndMinute = 0;

    private LinearLayout llSlotRows;
    private TextView tvCalendarDateHeader;
    private TextView tvCustomStartTime;
    private TextView tvCustomEndTime;
    private TextView tvSlotStatusBanner;

    public static EquipmentDetailFragment newInstance(String equipmentId) {
        EquipmentDetailFragment fragment = new EquipmentDetailFragment();
        Bundle args = new Bundle();
        args.putString(ARG_EQUIPMENT_ID, equipmentId);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_equipment_detail, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        equipmentId = getArguments() != null ? getArguments().getString(ARG_EQUIPMENT_ID) : "eq-001";
        repo = DataRepository.getInstance(requireContext());
        equipment = repo.getEquipmentById(equipmentId);
        if (equipment == null && !repo.getAllEquipment().isEmpty()) {
            equipment = repo.getAllEquipment().get(0);
            equipmentId = equipment.id;
        }

        TextView tvBackToCatalog = view.findViewById(R.id.tvBackToCatalog);
        TextView tvDetailProfile = view.findViewById(R.id.tvDetailProfile);
        ImageView ivDetailPhoto = view.findViewById(R.id.ivDetailPhoto);
        TextView tvDetailPhotoCaption = view.findViewById(R.id.tvDetailPhotoCaption);
        TextView tvDetailName = view.findViewById(R.id.tvDetailName);
        TextView tvDetailDescription = view.findViewById(R.id.tvDetailDescription);
        tvCalendarDateHeader = view.findViewById(R.id.tvCalendarDateHeader);
        TextView tvChangeDate = view.findViewById(R.id.tvChangeDate);
        llSlotRows = view.findViewById(R.id.llSlotRows);
        tvCustomStartTime = view.findViewById(R.id.tvCustomStartTime);
        tvCustomEndTime = view.findViewById(R.id.tvCustomEndTime);
        tvSlotStatusBanner = view.findViewById(R.id.tvSlotStatusBanner);
        AppCompatButton btnReserveSlot = view.findViewById(R.id.btnReserveSlot);
        TextView tvReportIssue = view.findViewById(R.id.tvReportIssueFromDetail);

        tvChangeDate.setPaintFlags(tvChangeDate.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
        tvReportIssue.setPaintFlags(tvReportIssue.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);

        tvBackToCatalog.setOnClickListener(v -> requireActivity().getSupportFragmentManager().popBackStack());
        tvDetailProfile.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).selectTab(MainActivity.Tab.PROFILE);
            }
        });

        if (equipment != null) {
            AssetImageLoader.loadInto(requireContext(), equipment.photoUrl, ivDetailPhoto);
            tvDetailPhotoCaption.setText(equipment.type + " • Cena: "
                    + FormatUtils.formatCurrency(equipment.hourlyRate) + " / sat");
            tvDetailName.setText(equipment.name);
            tvDetailDescription.setText("Tip: " + equipment.type + " • " + equipment.description);
        }

        tvChangeDate.setOnClickListener(v -> openDatePicker());
        tvCustomStartTime.setOnClickListener(v -> openStartTimePicker());
        tvCustomEndTime.setOnClickListener(v -> openEndTimePicker());

        btnReserveSlot.setOnClickListener(v -> {
            String error = validateCurrentSelection();
            if (error != null) {
                showSlotBanner(false, error);
                buildAndRenderSlots(false);
                return;
            }
            long startMs = timeMillis(selectedStartHour, selectedStartMinute);
            long endMs = timeMillis(selectedEndHour, selectedEndMinute);
            Rental created = repo.createReservation(equipmentId, startMs, endMs);
            if (created == null) {
                showSlotBanner(false, "Rezervacija nije uspešno kreirana.");
                return;
            }
            String eqName = equipment != null ? equipment.name : "Oprema";
            String period = formatPeriodLabel();
            String banner = "Rezervacija za „" + eqName + "“ (" + period + ") je uspešno kreirana!";
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openReservationsWithBanner(banner);
            }
        });

        tvReportIssue.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openReportIssue(equipmentId, null);
            }
        });

        buildAndRenderSlots(true);
    }

    private void openDatePicker() {
        DatePickerDialog dialog = new DatePickerDialog(
                requireContext(),
                (datePicker, year, month, dayOfMonth) -> {
                    selectedDate.set(Calendar.YEAR, year);
                    selectedDate.set(Calendar.MONTH, month);
                    selectedDate.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                    buildAndRenderSlots(true);
                },
                selectedDate.get(Calendar.YEAR),
                selectedDate.get(Calendar.MONTH),
                selectedDate.get(Calendar.DAY_OF_MONTH)
        );
        dialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        dialog.show();
    }

    private void openStartTimePicker() {
        int initialHour = selectedStartHour >= 0 ? selectedStartHour : Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        int initialMinute = selectedStartHour >= 0 ? selectedStartMinute : 0;
        new TimePickerDialog(requireContext(), (picker, hourOfDay, minute) -> {
            selectedStartHour = hourOfDay;
            selectedStartMinute = minute;
            if (selectedEndHour < 0 || timeMillis(selectedEndHour, selectedEndMinute) <= timeMillis(hourOfDay, minute)) {
                int nextHour = Math.min(23, hourOfDay + 1);
                selectedEndHour = nextHour;
                selectedEndMinute = (nextHour == hourOfDay) ? 59 : minute;
            }
            renderSlotRows();
            updateSelectionSummary();
        }, initialHour, initialMinute, true).show();
    }

    private void openEndTimePicker() {
        int initialHour = selectedEndHour >= 0 ? selectedEndHour
                : (selectedStartHour >= 0 ? Math.min(23, selectedStartHour + 1) : Calendar.getInstance().get(Calendar.HOUR_OF_DAY) + 1);
        int initialMinute = selectedEndHour >= 0 ? selectedEndMinute : selectedStartMinute;
        new TimePickerDialog(requireContext(), (picker, hourOfDay, minute) -> {
            selectedEndHour = hourOfDay;
            selectedEndMinute = minute;
            renderSlotRows();
            updateSelectionSummary();
        }, initialHour, initialMinute, true).show();
    }

    private void buildAndRenderSlots(boolean resetSelectionToFirstFree) {
        tvCalendarDateHeader.setText("Kalendar dostupnosti — " + FormatUtils.formatDate(selectedDate.getTimeInMillis()));
        slots.clear();

        long nowMs = System.currentTimeMillis();
        for (int hour = FIRST_SLOT_HOUR; hour < LAST_SLOT_END_HOUR; hour++) {
            long startMs = timeMillis(hour, 0);
            long endMs = timeMillis(hour + 1, 0);
            boolean isPast = startMs <= nowMs;
            boolean free = !isPast && repo.isSlotAvailable(equipmentId, startMs, endMs);
            slots.add(new TimeSlot(hour, hour + 1, free, isPast));
        }

        if (resetSelectionToFirstFree) {
            selectedStartHour = -1;
            selectedEndHour = -1;
            for (TimeSlot slot : slots) {
                if (!slot.past && slot.available) {
                    selectedStartHour = slot.startHour;
                    selectedStartMinute = 0;
                    selectedEndHour = slot.endHour;
                    selectedEndMinute = 0;
                    break;
                }
            }
        }

        renderSlotRows();
        updateSelectionSummary();
    }

    private void renderSlotRows() {
        llSlotRows.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());

        boolean hasValidRange = hasSelection()
                && timeMillis(selectedEndHour, selectedEndMinute) > timeMillis(selectedStartHour, selectedStartMinute);
        long selStartMs = hasValidRange ? timeMillis(selectedStartHour, selectedStartMinute) : -1L;
        long selEndMs = hasValidRange ? timeMillis(selectedEndHour, selectedEndMinute) : -1L;

        for (TimeSlot slot : slots) {
            View row = inflater.inflate(R.layout.item_slot_row, llSlotRows, false);
            LinearLayout container = row.findViewById(R.id.rowSlotContainer);
            TextView tvTime = row.findViewById(R.id.tvSlotTime);
            TextView tvStatus = row.findViewById(R.id.tvSlotStatus);

            tvTime.setText(slot.label);
            long slotStartMs = timeMillis(slot.startHour, 0);
            long slotEndMs = timeMillis(slot.endHour, 0);
            boolean overlapsSelection = hasValidRange && selStartMs < slotEndMs && selEndMs > slotStartMs;

            if (slot.past) {
                container.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.bg_placeholder));
                tvTime.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
                tvStatus.setText("Prošao termin (nije dostupno)");
                tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
                tvStatus.setTypeface(null, Typeface.NORMAL);
            } else if (!slot.available) {
                container.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.bg_red_soft));
                tvTime.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_red));
                tvStatus.setText("Zauzeto (preklapanje nije dozvoljeno)");
                tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_red));
                tvStatus.setTypeface(null, Typeface.NORMAL);
            } else if (overlapsSelection) {
                container.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.bg_green_row));
                tvTime.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
                tvStatus.setText("✓ Izabrano (Slobodno)");
                tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_green));
                tvStatus.setTypeface(null, Typeface.BOLD);
            } else {
                container.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.bg_white));
                tvTime.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
                tvStatus.setText("Slobodno");
                tvStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_label));
                tvStatus.setTypeface(null, Typeface.BOLD);
            }

            container.setOnClickListener(v -> {
                if (slot.past) {
                    showSlotBanner(false, "Termin " + slot.label + " je već prošao i ne može se rezervisati.");
                    return;
                }
                if (!slot.available) {
                    showSlotBanner(false, "Termin " + slot.label + " je zauzet (preklapanje nije dozvoljeno).");
                    return;
                }
                selectedStartHour = slot.startHour;
                selectedStartMinute = 0;
                selectedEndHour = slot.endHour;
                selectedEndMinute = 0;
                renderSlotRows();
                updateSelectionSummary();
            });

            llSlotRows.addView(row);
        }
    }

    private void updateSelectionSummary() {
        tvCustomStartTime.setText(selectedStartHour >= 0
                ? String.format(Locale.US, "Od: %02d:%02d", selectedStartHour, selectedStartMinute)
                : "Od: --:--");
        tvCustomEndTime.setText(selectedEndHour >= 0
                ? String.format(Locale.US, "Do: %02d:%02d", selectedEndHour, selectedEndMinute)
                : "Do: --:--");

        String error = validateCurrentSelection();
        if (error == null) {
            showSlotBanner(true, "Oprema je dostupna u izabranom terminu (" + formatPeriodLabel() + ").");
        } else {
            showSlotBanner(false, error);
        }
    }

    @Nullable
    private String validateCurrentSelection() {
        if (!hasSelection()) {
            return "Izaberite slobodan termin iz tabele ili unesite vreme Od – Do.";
        }
        long startMs = timeMillis(selectedStartHour, selectedStartMinute);
        long endMs = timeMillis(selectedEndHour, selectedEndMinute);
        if (endMs <= startMs) {
            return "Vreme završetka mora biti posle vremena početka.";
        }
        if (startMs <= System.currentTimeMillis()) {
            return "Izabrani termin (" + formatPeriodLabel() + ") je već prošao.";
        }
        if (!repo.isSlotAvailable(equipmentId, startMs, endMs)) {
            return "Termin " + formatPeriodLabel() + " se preklapa sa postojećom rezervacijom.";
        }
        return null;
    }

    private boolean hasSelection() {
        return selectedStartHour >= 0 && selectedEndHour >= 0;
    }

    private String formatPeriodLabel() {
        return String.format(Locale.US, "%02d:%02d – %02d:%02d",
                selectedStartHour, selectedStartMinute, selectedEndHour, selectedEndMinute);
    }

    private void showSlotBanner(boolean isAvailable, String message) {
        tvSlotStatusBanner.setText(message);
        if (isAvailable) {
            tvSlotStatusBanner.setBackgroundResource(R.drawable.bg_banner_success);
            tvSlotStatusBanner.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_green));
        } else {
            tvSlotStatusBanner.setBackgroundResource(R.drawable.bg_banner_error);
            tvSlotStatusBanner.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_red_dark));
        }
    }

    private long timeMillis(int hourOfDay, int minute) {
        Calendar cal = (Calendar) selectedDate.clone();
        cal.set(Calendar.HOUR_OF_DAY, hourOfDay);
        cal.set(Calendar.MINUTE, minute);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }
}
