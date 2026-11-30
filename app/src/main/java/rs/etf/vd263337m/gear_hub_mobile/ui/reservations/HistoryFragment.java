package rs.etf.vd263337m.gear_hub_mobile.ui.reservations;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatButton;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import java.util.Collections;
import java.util.List;

import rs.etf.vd263337m.gear_hub_mobile.MainActivity;
import rs.etf.vd263337m.gear_hub_mobile.R;
import rs.etf.vd263337m.gear_hub_mobile.data.DataRepository;
import rs.etf.vd263337m.gear_hub_mobile.model.Equipment;
import rs.etf.vd263337m.gear_hub_mobile.model.Rental;
import rs.etf.vd263337m.gear_hub_mobile.util.FormatUtils;

public class HistoryFragment extends Fragment {

    private static final String ARG_BANNER_MSG = "banner_msg";

    public static HistoryFragment newInstance(@Nullable String completionBanner) {
        HistoryFragment fragment = new HistoryFragment();
        Bundle args = new Bundle();
        if (completionBanner != null) {
            args.putString(ARG_BANNER_MSG, completionBanner);
        }
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_history, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TextView tvBack = view.findViewById(R.id.tvBackToReservations);
        TextView tvProfile = view.findViewById(R.id.tvHistoryProfile);
        TextView tvBanner = view.findViewById(R.id.tvHistoryBanner);
        LinearLayout llRows = view.findViewById(R.id.llHistoryRows);
        AppCompatButton btnNewReservation = view.findViewById(R.id.btnNewReservationFromHistory);

        tvBack.setOnClickListener(v -> requireActivity().getSupportFragmentManager().popBackStack());
        tvProfile.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).selectTab(MainActivity.Tab.PROFILE);
            }
        });
        btnNewReservation.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).selectTab(MainActivity.Tab.CATALOG);
            }
        });

        String bannerMsg = getArguments() != null ? getArguments().getString(ARG_BANNER_MSG) : null;
        if (bannerMsg != null && !bannerMsg.trim().isEmpty()) {
            tvBanner.setText(bannerMsg);
            tvBanner.setVisibility(View.VISIBLE);
        } else {
            tvBanner.setVisibility(View.GONE);
        }

        DataRepository repo = DataRepository.getInstance(requireContext());
        List<Rental> completed = repo.getMyRentalsByStatus("COMPLETED");
        Collections.sort(completed, (a, b) -> Long.compare(
                DataRepository.parseIso(b.actualEnd != null ? b.actualEnd : b.reservedEnd),
                DataRepository.parseIso(a.actualEnd != null ? a.actualEnd : a.reservedEnd)));

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        llRows.removeAllViews();

        if (!completed.isEmpty()) {
            for (int i = 0; i < completed.size(); i++) {
                Rental r = completed.get(i);
                Equipment eq = repo.getEquipmentById(r.equipmentId);
                String eqName = eq != null ? eq.name : "Oprema";
                long dateMs = DataRepository.parseIso(r.actualEnd != null ? r.actualEnd : r.reservedEnd);
                long durationMs = repo.getElapsedMillis(r);
                int price = r.totalPrice != null ? r.totalPrice : repo.calculatePrice(r);
                addRow(inflater, llRows, eqName, FormatUtils.formatDate(dateMs),
                        FormatUtils.formatDurationShort(durationMs),
                        FormatUtils.formatCurrency(price), i == 0);
            }
        } else {
            TextView emptyRow = new TextView(requireContext());
            emptyRow.setText("Još uvek nemate završenih iznajmljivanja.");
            emptyRow.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
            emptyRow.setTextSize(13f);
            emptyRow.setGravity(Gravity.CENTER);
            int padPx = Math.round(16 * getResources().getDisplayMetrics().density);
            emptyRow.setPadding(padPx, padPx, padPx, padPx);
            llRows.addView(emptyRow);
        }
    }

    private void addRow(LayoutInflater inflater, LinearLayout parent,
                        String name, String date, String duration, String price, boolean highlightBold) {
        View row = inflater.inflate(R.layout.item_history_row, parent, false);
        TextView tvEq = row.findViewById(R.id.tvHistEquipment);
        TextView tvDate = row.findViewById(R.id.tvHistDate);
        TextView tvDuration = row.findViewById(R.id.tvHistDuration);
        TextView tvPrice = row.findViewById(R.id.tvHistPrice);

        tvEq.setText(name);
        tvDate.setText(date);
        tvDuration.setText(duration);
        tvPrice.setText(price);

        if (highlightBold) {
            tvEq.setTypeface(null, Typeface.BOLD);
            tvPrice.setTypeface(null, Typeface.BOLD);
        }
        parent.addView(row);
    }
}
