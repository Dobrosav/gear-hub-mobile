package rs.etf.vd263337m.gear_hub_mobile.ui.catalog;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import rs.etf.vd263337m.gear_hub_mobile.MainActivity;
import rs.etf.vd263337m.gear_hub_mobile.R;
import rs.etf.vd263337m.gear_hub_mobile.data.DataRepository;
import rs.etf.vd263337m.gear_hub_mobile.model.Equipment;
import rs.etf.vd263337m.gear_hub_mobile.model.User;
import rs.etf.vd263337m.gear_hub_mobile.util.FormatUtils;

public class CatalogFragment extends Fragment {

    private EquipmentAdapter adapter;
    private final List<Equipment> allVisibleEquipment = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_catalog, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        DataRepository repo = DataRepository.getInstance(requireContext());
        User user = FormatUtils.getPreviewUser(repo);

        TextView tvUserName = view.findViewById(R.id.tvCatalogUserName);
        tvUserName.setText(FormatUtils.fullName(user));
        tvUserName.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).selectTab(MainActivity.Tab.PROFILE);
            }
        });

        RecyclerView rvEquipment = view.findViewById(R.id.rvEquipment);
        rvEquipment.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new EquipmentAdapter(equipment -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openEquipmentDetail(equipment.id);
            }
        });
        rvEquipment.setAdapter(adapter);

        allVisibleEquipment.clear();
        for (Equipment eq : repo.getAllEquipment()) {
            if (!"DISABLED".equals(eq.status)) {
                allVisibleEquipment.add(eq);
            }
        }
        adapter.setItems(allVisibleEquipment);

        EditText etSearch = view.findViewById(R.id.etSearchEquipment);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // TODO [UPUTSTVO]: Po želji proširi pretragu i na opis ili inventarski kod
                // (eq.description, eq.inventoryCode), ili dodaj filter čipove po tipu opreme.
                filterEquipment(s != null ? s.toString() : "");
            }

            @Override
            public void afterTextChanged(Editable s) { }
        });
    }

    private void filterEquipment(String query) {
        String q = query.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) {
            adapter.setItems(allVisibleEquipment);
            return;
        }
        List<Equipment> filtered = new ArrayList<>();
        for (Equipment eq : allVisibleEquipment) {
            boolean matchesName = eq.name != null && eq.name.toLowerCase(Locale.ROOT).contains(q);
            boolean matchesType = eq.type != null && eq.type.toLowerCase(Locale.ROOT).contains(q);
            if (matchesName || matchesType) {
                filtered.add(eq);
            }
        }
        adapter.setItems(filtered);
    }
}
