package rs.etf.vd263337m.gear_hub_mobile.ui.catalog;

import android.app.DatePickerDialog;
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

    private String equipmentId;
    private Equipment equipment;
    private final Calendar selectedDate = Calendar.getInstance();
    private final List<TimeSlot> slots = new ArrayList<>();
    private int selectedSlotIndex = -1;

    private LinearLayout llSlotRows;
    private TextView tvCalendarDateHeader;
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
        DataRepository repo = DataRepository.getInstance(requireContext());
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

        tvChangeDate.setOnClickListener(v -> {
            DatePickerDialog dialog = new DatePickerDialog(
                    requireContext(),
                    (datePicker, year, month, dayOfMonth) -> {
                        selectedDate.set(Calendar.YEAR, year);
                        selectedDate.set(Calendar.MONTH, month);
                        selectedDate.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                        buildAndRenderSlots(repo);
                    },
                    selectedDate.get(Calendar.YEAR),
                    selectedDate.get(Calendar.MONTH),
                    selectedDate.get(Calendar.DAY_OF_MONTH)
            );
            dialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
            dialog.show();
        });

        btnReserveSlot.setOnClickListener(v -> {
            if (selectedSlotIndex < 0 || selectedSlotIndex >= slots.size()
                    || slots.get(selectedSlotIndex).past
                    || !slots.get(selectedSlotIndex).available) {
                showSlotBanner(false, "Izaberite slobodan budući termin iz tabele ili promenite datum.");
                return;
            }
            TimeSlot chosen = slots.get(selectedSlotIndex);
            long startMs = slotMillis(chosen.startHour);
            long endMs = slotMillis(chosen.endHour);

            if (startMs <= System.currentTimeMillis()) {
                showSlotBanner(false, "Izabrani termin je već prošao.");
                buildAndRenderSlots(repo);
                return;
            }

            boolean slotAvailable = repo.isSlotAvailable(equipmentId, startMs, endMs);
            if (!slotAvailable) {
                showSlotBanner(false, "Izabrani termin je zauzet.");
                return;
            }
            Rental created = repo.createReservation(equipmentId, startMs, endMs);
            if (created == null) {
                showSlotBanner(false, "Rezervacija nije uspešno kreirana.");
                return;
            }
            String eqName = equipment != null ? equipment.name : "Oprema";
            String banner = "Rezervacija za „" + eqName + "“ (" + chosen.label + ") je uspešno kreirana!";
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openReservationsWithBanner(banner);
            }
        });

        tvReportIssue.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openReportIssue(equipmentId, null);
            }
        });

        buildAndRenderSlots(repo);
    }

    private void buildAndRenderSlots(DataRepository repo) {
        tvCalendarDateHeader.setText("Kalendar dostupnosti — " + FormatUtils.formatDate(selectedDate.getTimeInMillis()));
        slots.clear();
        selectedSlotIndex = -1;

        long nowMs = System.currentTimeMillis();
        int[][] hours = {{10, 12}, {12, 14}, {14, 16}, {16, 18}, {18, 20}};
        for (int[] pair : hours) {
            long startMs = slotMillis(pair[0]);
            long endMs = slotMillis(pair[1]);
            boolean isPast = startMs <= nowMs;
            boolean free = !isPast && repo.isSlotAvailable(equipmentId, startMs, endMs);
            slots.add(new TimeSlot(pair[0], pair[1], free, isPast));
        }

        for (int i = 0; i < slots.size(); i++) {
            if (!slots.get(i).past && slots.get(i).available) {
                selectedSlotIndex = i;
                break;
            }
        }
        renderSlotRows();
    }

    private void renderSlotRows() {
        llSlotRows.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());

        for (int i = 0; i < slots.size(); i++) {
            TimeSlot slot = slots.get(i);
            View row = inflater.inflate(R.layout.item_slot_row, llSlotRows, false);
            LinearLayout container = row.findViewById(R.id.rowSlotContainer);
            TextView tvTime = row.findViewById(R.id.tvSlotTime);
            TextView tvStatus = row.findViewById(R.id.tvSlotStatus);

            tvTime.setText(slot.label);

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
            } else if (i == selectedSlotIndex) {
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

            final int index = i;
            container.setOnClickListener(v -> {
                if (slot.past) {
                    showSlotBanner(false, "Termin " + slot.label + " je već prošao i ne može se rezervisati.");
                    return;
                }
                if (!slot.available) {
                    showSlotBanner(false, "Termin " + slot.label + " je zauzet (preklapanje nije dozvoljeno).");
                    return;
                }
                selectedSlotIndex = index;
                renderSlotRows();
            });

            llSlotRows.addView(row);
        }

        if (selectedSlotIndex >= 0 && selectedSlotIndex < slots.size()) {
            TimeSlot chosen = slots.get(selectedSlotIndex);
            showSlotBanner(true, "Oprema je dostupna u izabranom terminu (" + chosen.label + ").");
        } else {
            showSlotBanner(false, "Nema dostupnih budućih termina za izabrani datum. Izaberite drugi datum.");
        }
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

    private long slotMillis(int hourOfDay) {
        Calendar cal = (Calendar) selectedDate.clone();
        cal.set(Calendar.HOUR_OF_DAY, hourOfDay);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }
}
