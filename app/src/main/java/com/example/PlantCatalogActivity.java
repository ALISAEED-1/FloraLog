package com.example;

import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;

import com.example.adapter.PlantTabsPagerAdapter;
import com.example.data.FloraDatabaseHelper;
import com.example.data.SessionManager;
import com.example.fragment.PlantListFragment;
import com.example.util.EdgeToEdgeHelper;
import com.example.util.PlantDialogHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

/**
 * Assignment 3 - Plant Catalog with Tab Navigation (TabLayout + ViewPager2),
 * Options Menu (SearchView, Sort, Water All, Night Mode), and SQLite-backed RecyclerView tabs.
 */
public class PlantCatalogActivity extends AppCompatActivity {

    public static final String EXTRA_INITIAL_TAB = "initial_tab";

    private FloraDatabaseHelper dbHelper;
    private SessionManager sessionManager;
    private String currentSearchQuery = "";
    private boolean sortByUrgency = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        sessionManager = new SessionManager(this);
        sessionManager.applySavedTheme();
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_plant_catalog);
        EdgeToEdgeHelper.enableAndApplyInsets(this, findViewById(R.id.catalog_root));

        dbHelper = new FloraDatabaseHelper(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar_catalog);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        TabLayout tabLayout = findViewById(R.id.tab_layout_plants);
        ViewPager2 viewPager = findViewById(R.id.view_pager_plants);

        PlantTabsPagerAdapter pagerAdapter = new PlantTabsPagerAdapter(this);
        viewPager.setAdapter(pagerAdapter);

        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
            if (position == PlantTabsPagerAdapter.TAB_NEEDS_WATER) {
                tab.setText(R.string.tab_needs_water);
            } else if (position == PlantTabsPagerAdapter.TAB_FAVORITES) {
                tab.setText(R.string.tab_favorites);
            } else {
                tab.setText(R.string.tab_all_plants);
            }
        }).attach();

        int initialTab = getIntent().getIntExtra(EXTRA_INITIAL_TAB, PlantTabsPagerAdapter.TAB_ALL);
        if (initialTab >= 0 && initialTab < pagerAdapter.getItemCount()) {
            viewPager.setCurrentItem(initialTab, false);
        }

        ExtendedFloatingActionButton fab = findViewById(R.id.fab_add_plant);
        fab.setOnClickListener(v -> PlantDialogHelper.showPlantFormDialog(
                this,
                dbHelper,
                null,
                this::refreshAllTabs
        ));
    }

    public String getCurrentSearchQuery() {
        return currentSearchQuery;
    }

    public boolean isSortByUrgency() {
        return sortByUrgency;
    }

    public void refreshAllTabs() {
        for (Fragment fragment : getSupportFragmentManager().getFragments()) {
            if (fragment instanceof PlantListFragment) {
                ((PlantListFragment) fragment).refreshPlants();
            }
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_catalog_options, menu);
        MenuItem searchItem = menu.findItem(R.id.action_search);
        if (searchItem != null && searchItem.getActionView() instanceof SearchView) {
            SearchView searchView = (SearchView) searchItem.getActionView();
            searchView.setQueryHint(getString(R.string.menu_search));
            searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
                @Override
                public boolean onQueryTextSubmit(String query) {
                    currentSearchQuery = query != null ? query : "";
                    refreshAllTabs();
                    return true;
                }

                @Override
                public boolean onQueryTextChange(String newText) {
                    currentSearchQuery = newText != null ? newText : "";
                    refreshAllTabs();
                    return true;
                }
            });
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_sort_name) {
            sortByUrgency = false;
            refreshAllTabs();
            Toast.makeText(this, R.string.menu_sort_name, Toast.LENGTH_SHORT).show();
            return true;
        } else if (id == R.id.action_sort_urgent) {
            sortByUrgency = true;
            refreshAllTabs();
            Toast.makeText(this, R.string.menu_sort_urgent, Toast.LENGTH_SHORT).show();
            return true;
        } else if (id == R.id.action_water_all) {
            int count = dbHelper.waterAllDuePlants();
            if (count > 0) {
                Toast.makeText(this, getString(R.string.msg_all_watered, count), Toast.LENGTH_SHORT).show();
                refreshAllTabs();
            } else {
                Toast.makeText(this, R.string.empty_plants_water, Toast.LENGTH_SHORT).show();
            }
            return true;
        } else if (id == R.id.action_toggle_night) {
            sessionManager.toggleNightMode();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
