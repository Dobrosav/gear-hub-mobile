package rs.etf.vd263337m.gear_hub_mobile.ui.active;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatButton;
import androidx.fragment.app.Fragment;

import java.util.List;

import rs.etf.vd263337m.gear_hub_mobile.MainActivity;
import rs.etf.vd263337m.gear_hub_mobile.R;
import rs.etf.vd263337m.gear_hub_mobile.data.DataRepository;
import rs.etf.vd263337m.gear_hub_mobile.model.Equipment;
import rs.etf.vd263337m.gear_hub_mobile.model.Rental;
import rs.etf.vd263337m.gear_hub_mobile.util.FormatUtils;

public class ActiveRentalFragment extends Fragment {

    private static final long TIMER_INTERVAL_MS = 5000L;

    private final Handler timerHandler = new Handler(Looper.getMainLooper());
    private DataRepository repo;
    private Rental activeRental;

    private TextView tvDurationValue;
    private TextView tvCurrentPriceValue;

    private final Runnable timerRunnable = new Runnable() {
        @Override
        public void run() {
            refreshLiveMetrics();
            timerHandler.postDelayed(this, TIMER_INTERVAL_MS);
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_active_rental, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        LinearLayout layoutActiveContent = view.findViewById(R.id.layoutActiveContent);
        LinearLayout layoutActiveEmpty = view.findViewById(R.id.layoutActiveEmpty);
        TextView tvActiveTopBadge = view.findViewById(R.id.tvActiveTopBadge);

        TextView tvStartedBanner = view.findViewById(R.id.tvActiveStartedBanner);
        TextView tvEqName = view.findViewById(R.id.tvActiveEqName);
        TextView tvEqSubtitle = view.findViewById(R.id.tvActiveEqSubtitle);
        TextView tvStartValue = view.findViewById(R.id.tvActiveStartValue);
        tvDurationValue = view.findViewById(R.id.tvActiveDurationValue);
        TextView tvRateValue = view.findViewById(R.id.tvActiveRateValue);
        tvCurrentPriceValue = view.findViewById(R.id.tvActiveCurrentPriceValue);

        AppCompatButton btnGoToReturn = view.findViewById(R.id.btnGoToReturnEquipment);
        AppCompatButton btnReportIssue = view.findViewById(R.id.btnReportActiveIssue);
        AppCompatButton btnEmptyGoCatalog = view.findViewById(R.id.btnActiveGoToCatalog);

        repo = DataRepository.getInstance(requireContext());
        List<Rental> activeRentals = repo.getMyRentalsByStatus("ACTIVE");
        activeRental = activeRentals.isEmpty() ? null : activeRentals.get(0);

        if (activeRental != null) {
            layoutActiveContent.setVisibility(View.VISIBLE);
            layoutActiveEmpty.setVisibility(View.GONE);
            tvActiveTopBadge.setText("U toku");

            Equipment eq = repo.getEquipmentById(activeRental.equipmentId);

            long actualStartMs = DataRepository.parseIso(activeRental.actualStart);
            long resStartMs = DataRepository.parseIso(activeRental.reservedStart);
            long resEndMs = DataRepository.parseIso(activeRental.reservedEnd);

            tvStartedBanner.setText("Obaveštenje: Iznajmljivanje opreme je uspešno započeto u "
                    + FormatUtils.formatTime(actualStartMs) + ".");
            tvEqName.setText(eq != null ? eq.name : "Oprema");
            String eqType = eq != null ? eq.type : "Uređaj";
            tvEqSubtitle.setText(eqType + " • Rezervisani termin: "
                    + FormatUtils.formatTime(resStartMs) + " – " + FormatUtils.formatTime(resEndMs));

            tvStartValue.setText(FormatUtils.formatTime(actualStartMs)
                    + " (" + FormatUtils.formatDate(actualStartMs) + ")");
            tvRateValue.setText(FormatUtils.formatCurrency(activeRental.hourlyRate));

            refreshLiveMetrics();

            btnGoToReturn.setOnClickListener(v -> {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).openReturnEquipment(activeRental.id);
                }
            });

            btnReportIssue.setOnClickListener(v -> {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).openReportIssue(activeRental.equipmentId, activeRental.id);
                }
            });
        } else {
            layoutActiveContent.setVisibility(View.GONE);
            layoutActiveEmpty.setVisibility(View.VISIBLE);
            tvActiveTopBadge.setText("Nema aktivnih");
        }

        btnEmptyGoCatalog.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).selectTab(MainActivity.Tab.CATALOG);
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        if (activeRental != null) {
            refreshLiveMetrics();
            timerHandler.removeCallbacks(timerRunnable);
            timerHandler.postDelayed(timerRunnable, TIMER_INTERVAL_MS);
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        timerHandler.removeCallbacks(timerRunnable);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        timerHandler.removeCallbacks(timerRunnable);
    }

    private void refreshLiveMetrics() {
        if (repo == null || activeRental == null || tvDurationValue == null || tvCurrentPriceValue == null) {
            return;
        }
        long elapsedMs = repo.getElapsedMillis(activeRental);
        int currentPrice = repo.calculatePrice(activeRental);
        tvDurationValue.setText(FormatUtils.formatDurationLong(elapsedMs));
        tvCurrentPriceValue.setText(FormatUtils.formatCurrency(currentPrice));
    }
}
