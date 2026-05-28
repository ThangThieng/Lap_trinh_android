package vn.edu.dlu.ctk47c.engmastery;

import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import androidx.appcompat.app.AppCompatActivity;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.util.HashSet;
import java.util.Set;

public class MainActivity extends AppCompatActivity {

    private static final Set<Integer> TOP_LEVEL_IDS = new HashSet<>();
    private static final Set<Integer> HIDE_BOTTOM_NAV_IDS = new HashSet<>();

    static {
        TOP_LEVEL_IDS.add(R.id.homeFragment);
        TOP_LEVEL_IDS.add(R.id.studyFragment);
        TOP_LEVEL_IDS.add(R.id.historyFragment);
        TOP_LEVEL_IDS.add(R.id.profileFragment);

        HIDE_BOTTOM_NAV_IDS.add(R.id.quizFragment);
        HIDE_BOTTOM_NAV_IDS.add(R.id.quizResultFragment);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        LinearLayout logoLayout = findViewById(R.id.ll_toolbar_logo);
        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);

        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        if (navHostFragment == null) return;

        NavController navController = navHostFragment.getNavController();

        // Set toolbar as ActionBar (enables back button + title via NavigationUI)
        setSupportActionBar(toolbar);
        AppBarConfiguration config = new AppBarConfiguration.Builder(TOP_LEVEL_IDS).build();
        NavigationUI.setupActionBarWithNavController(this, navController, config);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
        NavigationUI.setupWithNavController(bottomNav, navController);

        // Toggle logo visibility: show on main tabs, hide on sub-screens
        // Hide bottom navigation on full-screen flows (quiz, quiz result)
        navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            int destId = destination.getId();
            logoLayout.setVisibility(TOP_LEVEL_IDS.contains(destId) ? View.VISIBLE : View.GONE);
            bottomNav.setVisibility(HIDE_BOTTOM_NAV_IDS.contains(destId) ? View.GONE : View.VISIBLE);
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.nav_host_fragment);
        if (navHostFragment != null) {
            return navHostFragment.getNavController().navigateUp() || super.onSupportNavigateUp();
        }
        return super.onSupportNavigateUp();
    }
}
