package rs.etf.vd263337m.gear_hub_mobile.ui.reservations;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatButton;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import rs.etf.vd263337m.gear_hub_mobile.MainActivity;
import rs.etf.vd263337m.gear_hub_mobile.R;
import rs.etf.vd263337m.gear_hub_mobile.data.DataRepository;
import rs.etf.vd263337m.gear_hub_mobile.model.Equipment;
import rs.etf.vd263337m.gear_hub_mobile.model.Rental;
import rs.etf.vd263337m.gear_hub_mobile.util.FormatUtils;

public class ReservationsFragment extends Fragment {

    private static final String ARG_BANNER_MSG = "banner_msg";

    private RecyclerView rvReservations;
    private LinearLayout layoutReservationsEmpty;
    private ReservationAdapter adapter;

    public static ReservationsFragment newInstance(@Nullable String bannerMessage) {
        ReservationsFragment fragment = new ReservationsFragment();
        Bundle args = new Bundle();
        if (bannerMessage != null) {
            args.putString(ARG_BANNER_MSG, bannerMessage);
        }
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_reservations, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TextView tvTopHistory = view.findViewById(R.id.tvTopHistoryLink);
        TextView tvBanner = view.findViewById(R.id.tvReservationBanner);
        rvReservations = view.findViewById(R.id.rvReservations);
        layoutReservationsEmpty = view.findViewById(R.id.layoutReservationsEmpty);
        AppCompatButton btnOpenHistory = view.findViewById(R.id.btnOpenHistory);

        String bannerMsg = getArguments() != null ? getArguments().getString(ARG_BANNER_MSG) : null;
        if (bannerMsg != null && !bannerMsg.trim().isEmpty()) {
            tvBanner.setText(bannerMsg);
            tvBanner.setVisibility(View.VISIBLE);
        } else {
            tvBanner.setVisibility(View.GONE);
        }

        View.OnClickListener openHistoryClick = v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openHistory(null);
            }
        };
        tvTopHistory.setOnClickListener(openHistoryClick);
        btnOpenHistory.setOnClickListener(openHistoryClick);

        DataRepository repo = DataRepository.getInstance(requireContext());
        rvReservations.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new ReservationAdapter(item -> {
            if (!repo.canConfirmPickup(item.rental)) {
                Toast.makeText(requireContext(),
                        "Preuzimanje je moguće najranije 1 sat pre početka termina.",
                        Toast.LENGTH_SHORT).show();
                loadReservations(repo);
                return;
            }
            boolean started = repo.confirmPickup(item.rental.id);
            if (!started) {
                Toast.makeText(requireContext(),
                        "Preuzimanje opreme trenutno nije moguće.",
                        Toast.LENGTH_SHORT).show();
                loadReservations(repo);
                return;
            }
            Toast.makeText(requireContext(),
                    "Iznajmljivanje opreme je uspešno započeto!",
                    Toast.LENGTH_SHORT).show();
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).selectTab(MainActivity.Tab.ACTIVE);
            }
        });
        rvReservations.setAdapter(adapter);

        loadReservations(repo);
    }

    private void loadReservations(DataRepository repo) {
        List<ReservationAdapter.ReservationItem> items = buildReservationItems(repo);
        adapter.setItems(items);
        boolean empty = items.isEmpty();
        rvReservations.setVisibility(empty ? View.GONE : View.VISIBLE);
        layoutReservationsEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
    }

    private List<ReservationAdapter.ReservationItem> buildReservationItems(DataRepository repo) {
        List<ReservationAdapter.ReservationItem> result = new ArrayList<>();
        List<Rental> myReserved = repo.getMyRentalsByStatus("RESERVED");
        Collections.sort(myReserved, Comparator.comparingLong(r -> DataRepository.parseIso(r.reservedStart)));

        for (Rental r : myReserved) {
            Equipment eq = repo.getEquipmentById(r.equipmentId);
            String eqName = eq != null ? eq.name : "Oprema";
            long startMs = DataRepository.parseIso(r.reservedStart);
            long endMs = DataRepository.parseIso(r.reservedEnd);
            boolean ready = repo.canConfirmPickup(r);

            String dateSlot = FormatUtils.formatDate(startMs) + " • "
                    + FormatUtils.formatTime(startMs) + " – " + FormatUtils.formatTime(endMs)
                    + " (" + FormatUtils.formatCurrency(r.hourlyRate) + "/sat)";
            String hint = ready
                    ? "Preuzimanje je dostupno (unutar granice od 1 sat pre termina)."
                    : "Preuzimanje nije još dostupno (više od 1 sat pre termina).";

            result.add(new ReservationAdapter.ReservationItem(r, eqName, dateSlot, hint, ready));
        }

        return result;
    }
}
