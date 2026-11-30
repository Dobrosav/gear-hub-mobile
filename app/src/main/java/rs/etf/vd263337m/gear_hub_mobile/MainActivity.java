package rs.etf.vd263337m.gear_hub_mobile;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import rs.etf.vd263337m.gear_hub_mobile.data.DataRepository;
import rs.etf.vd263337m.gear_hub_mobile.ui.active.ActiveRentalFragment;
import rs.etf.vd263337m.gear_hub_mobile.ui.active.ReturnEquipmentFragment;
import rs.etf.vd263337m.gear_hub_mobile.ui.auth.LoginActivity;
import rs.etf.vd263337m.gear_hub_mobile.ui.catalog.CatalogFragment;
import rs.etf.vd263337m.gear_hub_mobile.ui.catalog.EquipmentDetailFragment;
import rs.etf.vd263337m.gear_hub_mobile.ui.issue.ReportIssueFragment;
import rs.etf.vd263337m.gear_hub_mobile.ui.profile.ProfileFragment;
import rs.etf.vd263337m.gear_hub_mobile.ui.reservations.HistoryFragment;
import rs.etf.vd263337m.gear_hub_mobile.ui.reservations.ReservationsFragment;

public class MainActivity extends AppCompatActivity {

    public enum Tab {
        CATALOG,
        RESERVATIONS,
        ACTIVE,
        ISSUE,
        PROFILE
    }

    private TextView tabCatalog;
    private TextView tabReservations;
    private TextView tabActive;
    private TextView tabIssue;
    private TextView tabProfile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        View bottomNavBar = findViewById(R.id.bottomNavBar);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            boolean imeVisible = insets.isVisible(WindowInsetsCompat.Type.ime());
            bottomNavBar.setVisibility(imeVisible ? View.GONE : View.VISIBLE);
            return insets;
        });

        tabCatalog = findViewById(R.id.tabCatalog);
        tabReservations = findViewById(R.id.tabReservations);
        tabActive = findViewById(R.id.tabActive);
        tabIssue = findViewById(R.id.tabIssue);
        tabProfile = findViewById(R.id.tabProfile);

        tabCatalog.setOnClickListener(v -> selectTab(Tab.CATALOG));
        tabReservations.setOnClickListener(v -> selectTab(Tab.RESERVATIONS));
        tabActive.setOnClickListener(v -> selectTab(Tab.ACTIVE));
        tabIssue.setOnClickListener(v -> selectTab(Tab.ISSUE));
        tabProfile.setOnClickListener(v -> selectTab(Tab.PROFILE));

        if (savedInstanceState == null) {
            selectTab(Tab.CATALOG);
        }
    }

    public void selectTab(Tab tab) {
        getSupportFragmentManager().popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        highlightTab(tab);

        Fragment target;
        switch (tab) {
            case RESERVATIONS:
                target = ReservationsFragment.newInstance(null);
                break;
            case ACTIVE:
                target = new ActiveRentalFragment();
                break;
            case ISSUE:
                target = ReportIssueFragment.newInstance(null, null);
                break;
            case PROFILE:
                target = new ProfileFragment();
                break;
            case CATALOG:
            default:
                target = new CatalogFragment();
                break;
        }
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, target)
                .commit();
    }

    public void openEquipmentDetail(String equipmentId) {
        highlightTab(Tab.CATALOG);
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, EquipmentDetailFragment.newInstance(equipmentId))
                .addToBackStack("equipment_detail")
                .commit();
    }

    public void openReservationsWithBanner(String bannerMessage) {
        getSupportFragmentManager().popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        highlightTab(Tab.RESERVATIONS);
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, ReservationsFragment.newInstance(bannerMessage))
                .commit();
    }

    public void openHistory(String completionBannerMessage) {
        highlightTab(Tab.RESERVATIONS);
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, HistoryFragment.newInstance(completionBannerMessage))
                .addToBackStack("history")
                .commit();
    }

    public void openReturnEquipment(String rentalId) {
        highlightTab(Tab.ACTIVE);
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, ReturnEquipmentFragment.newInstance(rentalId))
                .addToBackStack("return_equipment")
                .commit();
    }

    public void openReportIssue(String preselectedEquipmentId, String rentalId) {
        getSupportFragmentManager().popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        highlightTab(Tab.ISSUE);
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, ReportIssueFragment.newInstance(preselectedEquipmentId, rentalId))
                .commit();
    }

    public void logoutToLogin() {
        DataRepository.getInstance(this).logout();

        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void highlightTab(Tab activeTab) {
        updateTabAppearance(tabCatalog, activeTab == Tab.CATALOG);
        updateTabAppearance(tabReservations, activeTab == Tab.RESERVATIONS);
        updateTabAppearance(tabActive, activeTab == Tab.ACTIVE);
        updateTabAppearance(tabIssue, activeTab == Tab.ISSUE);
        updateTabAppearance(tabProfile, activeTab == Tab.PROFILE);
    }

    private void updateTabAppearance(TextView tabView, boolean isActive) {
        tabView.setBackgroundResource(isActive
                ? R.drawable.bg_bottom_tab_active
                : R.drawable.bg_bottom_tab_inactive);
        tabView.setTextColor(ContextCompat.getColor(this,
                isActive ? R.color.navy_primary : R.color.text_tab_inactive));
        tabView.setTypeface(null, isActive ? Typeface.BOLD : Typeface.NORMAL);
    }
}
