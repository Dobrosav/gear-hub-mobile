package rs.etf.vd263337m.gear_hub_mobile.ui.issue;

import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatButton;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import java.util.ArrayList;
import java.util.List;

import rs.etf.vd263337m.gear_hub_mobile.MainActivity;
import rs.etf.vd263337m.gear_hub_mobile.R;
import rs.etf.vd263337m.gear_hub_mobile.data.DataRepository;
import rs.etf.vd263337m.gear_hub_mobile.model.Equipment;
import rs.etf.vd263337m.gear_hub_mobile.model.IssueReport;

public class ReportIssueFragment extends Fragment {

    private static final String ARG_EQUIPMENT_ID = "equipment_id";
    private static final String ARG_RENTAL_ID = "rental_id";

    private final List<Equipment> equipmentList = new ArrayList<>();
    private String attachedPhotoName = null;
    private String attachedPhotoUri = null;
    private String rentalId;

    private TextView tvIssueTopAction;
    private LinearLayout layoutIssueForm;
    private LinearLayout layoutIssueSuccess;
    private TextView tvIssueErrorBanner;
    private Spinner spIssueEquipment;
    private EditText etIssueDescription;
    private LinearLayout layoutIssuePhotoBox;
    private TextView tvIssuePhotoStatus;

    private TextView tvIssueSummaryTitle;
    private TextView tvIssueSummaryDevice;
    private TextView tvIssueSummaryDesc;
    private TextView tvIssueSummaryAttachment;

    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    attachedPhotoUri = uri.toString();
                    attachedPhotoName = getDisplayName(uri);
                    if (tvIssueErrorBanner != null) {
                        tvIssueErrorBanner.setVisibility(View.GONE);
                    }
                    updatePhotoBoxUI();
                }
            });

    public static ReportIssueFragment newInstance(@Nullable String equipmentId, @Nullable String rentalId) {
        ReportIssueFragment fragment = new ReportIssueFragment();
        Bundle args = new Bundle();
        if (equipmentId != null) args.putString(ARG_EQUIPMENT_ID, equipmentId);
        if (rentalId != null) args.putString(ARG_RENTAL_ID, rentalId);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_report_issue, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        String preselectedEqId = getArguments() != null ? getArguments().getString(ARG_EQUIPMENT_ID) : null;
        rentalId = getArguments() != null ? getArguments().getString(ARG_RENTAL_ID) : null;

        tvIssueTopAction = view.findViewById(R.id.tvIssueTopAction);
        layoutIssueForm = view.findViewById(R.id.layoutIssueForm);
        layoutIssueSuccess = view.findViewById(R.id.layoutIssueSuccess);
        tvIssueErrorBanner = view.findViewById(R.id.tvIssueErrorBanner);
        spIssueEquipment = view.findViewById(R.id.spIssueEquipment);
        etIssueDescription = view.findViewById(R.id.etIssueDescription);
        layoutIssuePhotoBox = view.findViewById(R.id.layoutIssuePhotoBox);
        tvIssuePhotoStatus = view.findViewById(R.id.tvIssuePhotoStatus);

        tvIssueSummaryTitle = view.findViewById(R.id.tvIssueSummaryTitle);
        tvIssueSummaryDevice = view.findViewById(R.id.tvIssueSummaryDevice);
        tvIssueSummaryDesc = view.findViewById(R.id.tvIssueSummaryDesc);
        tvIssueSummaryAttachment = view.findViewById(R.id.tvIssueSummaryAttachment);

        AppCompatButton btnSubmitIssue = view.findViewById(R.id.btnSubmitIssue);
        AppCompatButton btnBackToCatalog = view.findViewById(R.id.btnIssueBackToCatalog);
        AppCompatButton btnReportAnother = view.findViewById(R.id.btnReportAnotherIssue);

        DataRepository repo = DataRepository.getInstance(requireContext());
        equipmentList.clear();
        equipmentList.addAll(repo.getAllEquipment());

        List<String> labels = new ArrayList<>();
        int selectedIndex = 0;
        for (int i = 0; i < equipmentList.size(); i++) {
            Equipment eq = equipmentList.get(i);
            labels.add(eq.name + " (" + eq.inventoryCode + ")");
            if (preselectedEqId != null && preselectedEqId.equals(eq.id)) {
                selectedIndex = i;
            }
        }
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(
                requireContext(), android.R.layout.simple_spinner_item, labels);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spIssueEquipment.setAdapter(spinnerAdapter);
        if (!labels.isEmpty()) {
            spIssueEquipment.setSelection(selectedIndex);
        }

        tvIssueTopAction.setOnClickListener(v -> {
            if (layoutIssueForm.getVisibility() == View.VISIBLE && getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).selectTab(MainActivity.Tab.CATALOG);
            }
        });

        layoutIssuePhotoBox.setOnClickListener(v -> pickImageLauncher.launch("image/*"));

        btnSubmitIssue.setOnClickListener(v -> {
            String description = etIssueDescription.getText().toString().trim();

            if (description.isEmpty()) {
                tvIssueErrorBanner.setText("Greška: Unesite kratak opis problema pre slanja prijave.");
                tvIssueErrorBanner.setVisibility(View.VISIBLE);
                return;
            }
            if (attachedPhotoName == null) {
                tvIssueErrorBanner.setText("Greška: Dodirnite polje „Fotografija problema“ da priložite sliku.");
                tvIssueErrorBanner.setVisibility(View.VISIBLE);
                return;
            }
            if (equipmentList.isEmpty()) {
                tvIssueErrorBanner.setText("Greška: Nema dostupne opreme za prijavu problema.");
                tvIssueErrorBanner.setVisibility(View.VISIBLE);
                return;
            }

            Equipment eq = equipmentList.get(spIssueEquipment.getSelectedItemPosition());
            String photoValue = attachedPhotoUri != null ? attachedPhotoUri : attachedPhotoName;
            IssueReport created = repo.reportIssue(eq.id, rentalId, description, photoValue);
            if (created == null) {
                tvIssueErrorBanner.setText("Greška: Prijava problema nije uspela. Proverite da li ste prijavljeni.");
                tvIssueErrorBanner.setVisibility(View.VISIBLE);
                return;
            }

            tvIssueErrorBanner.setVisibility(View.GONE);
            String eqLabel = spIssueEquipment.getSelectedItem() != null
                    ? spIssueEquipment.getSelectedItem().toString()
                    : eq.name;
            showSuccessState(created.id, eqLabel, description, attachedPhotoName);
        });

        btnBackToCatalog.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).selectTab(MainActivity.Tab.CATALOG);
            }
        });

        btnReportAnother.setOnClickListener(v -> resetFormState());

        updatePhotoBoxUI();
    }

    private void updatePhotoBoxUI() {
        if (attachedPhotoName != null) {
            layoutIssuePhotoBox.setBackgroundResource(R.drawable.bg_photo_attached);
            tvIssuePhotoStatus.setText("✓ Priložena fotografija: " + attachedPhotoName);
            tvIssuePhotoStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.status_green));
        } else {
            layoutIssuePhotoBox.setBackgroundResource(R.drawable.bg_photo_placeholder_dashed);
            tvIssuePhotoStatus.setText("+ Dodirnite da priložite fotografiju kvara");
            tvIssuePhotoStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.navy_primary));
        }
    }

    private void showSuccessState(String reportCode, String deviceLabel, String desc, String photo) {
        tvIssueTopAction.setText("Poslato");
        tvIssueSummaryTitle.setText("Rezime prijave #" + reportCode);
        tvIssueSummaryDevice.setText("Uređaj: " + deviceLabel);
        tvIssueSummaryDesc.setText("Opis: " + desc);
        tvIssueSummaryAttachment.setText("Prilog: " + photo);

        layoutIssueForm.setVisibility(View.GONE);
        layoutIssueSuccess.setVisibility(View.VISIBLE);
    }

    private void resetFormState() {
        etIssueDescription.setText("");
        attachedPhotoName = null;
        attachedPhotoUri = null;
        tvIssueErrorBanner.setVisibility(View.GONE);
        tvIssueTopAction.setText("Otkaži");
        updatePhotoBoxUI();

        layoutIssueSuccess.setVisibility(View.GONE);
        layoutIssueForm.setVisibility(View.VISIBLE);
    }

    private String getDisplayName(Uri uri) {
        String name = null;
        if ("content".equals(uri.getScheme())) {
            try (Cursor cursor = requireContext().getContentResolver()
                    .query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (idx >= 0) {
                        name = cursor.getString(idx);
                    }
                }
            } catch (Exception ignored) {
            }
        }
        if (name == null || name.trim().isEmpty()) {
            name = uri.getLastPathSegment();
        }
        return (name == null || name.trim().isEmpty()) ? "kvar_opreme.jpg" : name;
    }
}
