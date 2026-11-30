package rs.etf.vd263337m.gear_hub_mobile.ui.active;

import android.database.Cursor;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.AppCompatButton;
import androidx.fragment.app.Fragment;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Locale;

import rs.etf.vd263337m.gear_hub_mobile.MainActivity;
import rs.etf.vd263337m.gear_hub_mobile.R;
import rs.etf.vd263337m.gear_hub_mobile.data.DataRepository;
import rs.etf.vd263337m.gear_hub_mobile.model.Equipment;
import rs.etf.vd263337m.gear_hub_mobile.model.Rental;
import rs.etf.vd263337m.gear_hub_mobile.util.FormatUtils;

public class ReturnEquipmentFragment extends Fragment {

    private static final String ARG_RENTAL_ID = "rental_id";

    private DataRepository repo;
    private Rental rental;
    private String rentalId;
    private String equipmentName = "Oprema";
    private int finalPrice = 0;
    private String attachedPhotoPath = null;

    private TextView tvReturnStepLabel;
    private TextView tvReturnSubtitle;
    private TextView tvReturnErrorBanner;
    private LinearLayout layoutNoPhoto;
    private LinearLayout layoutWithPhoto;
    private TextView tvAttachedPhotoName;
    private TextView tvTotalDuration;
    private TextView tvTariffLabel;
    private TextView tvTariffValue;
    private TextView tvFinalPrice;

    private final ActivityResultLauncher<Void> takePhotoLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), bitmap -> {
                if (bitmap != null) {
                    String fileName = "return_" + System.currentTimeMillis() + ".jpg";
                    File returnsDir = new File(requireContext().getFilesDir(), "returns");
                    if (!returnsDir.exists()) {
                        returnsDir.mkdirs();
                    }
                    File outFile = new File(returnsDir, fileName);
                    try (FileOutputStream fos = new FileOutputStream(outFile)) {
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, fos);
                        onPhotoAttached(outFile.getAbsolutePath(), fileName);
                    } catch (IOException e) {
                        Toast.makeText(requireContext(),
                                "Greška pri čuvanju fotografije.", Toast.LENGTH_SHORT).show();
                    }
                }
            });

    private final ActivityResultLauncher<String> pickPhotoLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    onPhotoAttached(uri.toString(), getDisplayName(uri));
                }
            });

    public static ReturnEquipmentFragment newInstance(String rentalId) {
        ReturnEquipmentFragment fragment = new ReturnEquipmentFragment();
        Bundle args = new Bundle();
        args.putString(ARG_RENTAL_ID, rentalId);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_return_equipment, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        rentalId = getArguments() != null ? getArguments().getString(ARG_RENTAL_ID) : null;
        repo = DataRepository.getInstance(requireContext());
        rental = rentalId != null ? repo.getRentalById(rentalId) : null;

        TextView tvReturnBack = view.findViewById(R.id.tvReturnBack);
        tvReturnStepLabel = view.findViewById(R.id.tvReturnStepLabel);
        tvReturnSubtitle = view.findViewById(R.id.tvReturnSubtitle);
        tvReturnErrorBanner = view.findViewById(R.id.tvReturnErrorBanner);

        layoutNoPhoto = view.findViewById(R.id.layoutReturnNoPhoto);
        layoutWithPhoto = view.findViewById(R.id.layoutReturnWithPhoto);
        LinearLayout boxAttachedPhoto = view.findViewById(R.id.boxAttachedPhoto);
        tvAttachedPhotoName = view.findViewById(R.id.tvAttachedPhotoName);

        tvTotalDuration = view.findViewById(R.id.tvReturnTotalDuration);
        tvTariffLabel = view.findViewById(R.id.tvReturnTariffLabel);
        tvTariffValue = view.findViewById(R.id.tvReturnTariffValue);
        tvFinalPrice = view.findViewById(R.id.tvReturnFinalPrice);

        AppCompatButton btnTakePhoto = view.findViewById(R.id.btnTakeReturnPhoto);
        AppCompatButton btnConfirmReturnFinal = view.findViewById(R.id.btnConfirmReturnFinal);

        tvReturnBack.setOnClickListener(v -> requireActivity().getSupportFragmentManager().popBackStack());

        refreshBillingDetails();

        View.OnClickListener choosePhotoClick = v -> showPhotoSourceDialog();
        btnTakePhoto.setOnClickListener(choosePhotoClick);
        boxAttachedPhoto.setOnClickListener(choosePhotoClick);

        btnConfirmReturnFinal.setOnClickListener(v -> {
            if (attachedPhotoPath == null || attachedPhotoPath.trim().isEmpty()) {
                showReturnValidationError("Greška: Morate priložiti fotografiju opreme kao dokaz o stanju pre završetka iznajmljivanja.");
                return;
            }
            Rental completed = repo.returnEquipment(rentalId, attachedPhotoPath);
            if (completed == null) {
                showReturnValidationError("Greška: Nije moguće evidentirati vraćanje opreme.");
                return;
            }

            int total = completed.totalPrice != null ? completed.totalPrice : finalPrice;
            String banner = "Obaveštenje: Iznajmljivanje za „" + equipmentName
                    + "“ je uspešno završeno. Konačna cena: " + FormatUtils.formatCurrency(total) + ".";
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openHistory(banner);
            }
        });

        updatePhotoState();
    }

    private void showPhotoSourceDialog() {
        String[] options = {"Fotografiši kamerom", "Izaberi iz galerije"};
        new AlertDialog.Builder(requireContext())
                .setTitle("Fotografija stanja opreme")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        takePhotoLauncher.launch(null);
                    } else {
                        pickPhotoLauncher.launch("image/*");
                    }
                })
                .show();
    }

    private void onPhotoAttached(String storedPathOrUri, String displayName) {
        attachedPhotoPath = storedPathOrUri;
        tvAttachedPhotoName.setText(displayName);
        tvReturnErrorBanner.setVisibility(View.GONE);
        refreshBillingDetails();
        updatePhotoState();
    }

    private void refreshBillingDetails() {
        if (rental == null) {
            return;
        }
        Equipment eq = repo.getEquipmentById(rental.equipmentId);
        equipmentName = eq != null ? eq.name : "Oprema";
        long startMs = DataRepository.parseIso(rental.actualStart);
        long nowMs = System.currentTimeMillis();
        long elapsedMs = repo.getElapsedMillis(rental);
        finalPrice = repo.calculatePrice(rental);

        tvReturnSubtitle.setText(equipmentName + " • Početak: "
                + FormatUtils.formatTime(startMs) + " • Završetak: " + FormatUtils.formatTime(nowMs));
        tvTotalDuration.setText(FormatUtils.formatDurationLong(elapsedMs));
        tvTariffLabel.setText("Tarifa (" + FormatUtils.formatCurrency(rental.hourlyRate) + " / sat)");
        double hours = Math.max(0.0, elapsedMs / 3600000.0);
        tvTariffValue.setText(String.format(Locale.US, "%.1f × %s",
                hours, FormatUtils.formatCurrency(rental.hourlyRate)));
        tvFinalPrice.setText(FormatUtils.formatCurrency(finalPrice));
    }

    private void showReturnValidationError(String message) {
        tvReturnErrorBanner.setText(message);
        tvReturnErrorBanner.setVisibility(View.VISIBLE);
    }

    private void updatePhotoState() {
        boolean hasPhoto = attachedPhotoPath != null && !attachedPhotoPath.trim().isEmpty();
        tvReturnStepLabel.setText(hasPhoto ? "Korak 2/2" : "Validacija");
        layoutNoPhoto.setVisibility(hasPhoto ? View.GONE : View.VISIBLE);
        layoutWithPhoto.setVisibility(hasPhoto ? View.VISIBLE : View.GONE);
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
        return (name == null || name.trim().isEmpty()) ? "fotografija_vracanja.jpg" : name;
    }
}
