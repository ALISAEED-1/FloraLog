package com.example.fragment;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.PlantCatalogActivity;
import com.example.R;
import com.example.adapter.PlantRecyclerAdapter;
import com.example.data.FloraDatabaseHelper;
import com.example.model.Plant;
import com.example.util.PlantDialogHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

/**
 * Assignment 3 - Tab Fragment displaying filtered plants in a RecyclerView
 * with Context Menu (long-press) and Popup Menu (overflow icon) support.
 */
public class PlantListFragment extends Fragment implements PlantRecyclerAdapter.PlantActionListener {

    private static final String ARG_FILTER_MODE = "filter_mode";

    private int filterMode;
    private FloraDatabaseHelper dbHelper;
    private PlantRecyclerAdapter adapter;
    private RecyclerView recyclerView;
    private LinearLayout emptyContainer;
    private TextView tvEmptyMessage;

    public static PlantListFragment newInstance(int filterMode) {
        PlantListFragment fragment = new PlantListFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_FILTER_MODE, filterMode);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            filterMode = getArguments().getInt(ARG_FILTER_MODE, 0);
        }
        dbHelper = new FloraDatabaseHelper(requireContext());
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        View view = inflater.inflate(R.layout.fragment_plant_list, container, false);
        recyclerView = view.findViewById(R.id.rv_plants);
        emptyContainer = view.findViewById(R.id.layout_empty_plants);
        tvEmptyMessage = view.findViewById(R.id.tv_empty_plants);

        adapter = new PlantRecyclerAdapter(this);
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);
        registerForContextMenu(recyclerView);

        refreshPlants();
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshPlants();
    }

    public void refreshPlants() {
        if (!isAdded() || adapter == null) return;
        String query = "";
        boolean sortUrgency = true;
        if (getActivity() instanceof PlantCatalogActivity) {
            PlantCatalogActivity host = (PlantCatalogActivity) getActivity();
            query = host.getCurrentSearchQuery();
            sortUrgency = host.isSortByUrgency();
        }

        List<Plant> list = dbHelper.getPlantsByFilter(filterMode, query, sortUrgency);
        adapter.submitList(list);

        if (list.isEmpty()) {
            recyclerView.setVisibility(View.GONE);
            emptyContainer.setVisibility(View.VISIBLE);
            if (filterMode == 1) {
                tvEmptyMessage.setText(R.string.empty_plants_water);
            } else if (filterMode == 2) {
                tvEmptyMessage.setText(R.string.empty_plants_favorites);
            } else {
                tvEmptyMessage.setText(R.string.empty_plants_all);
            }
        } else {
            recyclerView.setVisibility(View.VISIBLE);
            emptyContainer.setVisibility(View.GONE);
        }
    }

    @Override
    public boolean onContextItemSelected(@NonNull MenuItem item) {
        if (!isResumed() || adapter == null) {
            return super.onContextItemSelected(item);
        }
        Plant selected = adapter.getContextSelectedPlant();
        if (selected == null) {
            return super.onContextItemSelected(item);
        }

        int id = item.getItemId();
        if (id == R.id.ctx_plant_water) {
            onWaterPlant(selected);
            return true;
        } else if (id == R.id.ctx_plant_edit) {
            onEditPlant(selected);
            return true;
        } else if (id == R.id.ctx_plant_delete) {
            onDeletePlant(selected);
            return true;
        }
        return super.onContextItemSelected(item);
    }

    @Override
    public void onPlantClick(Plant plant) {
        String details = plant.getSpecies()
                + "\n\nLocation: " + plant.getLocation()
                + "\nSunlight: " + plant.getSunlight()
                + "\nWatering Cycle: Every " + plant.getWateringDays() + " days"
                + (plant.getNotes() != null && !plant.getNotes().isEmpty()
                ? "\n\nNotes:\n" + plant.getNotes()
                : "");

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(plant.getName())
                .setMessage(details)
                .setNeutralButton(R.string.action_edit, (d, w) -> onEditPlant(plant))
                .setPositiveButton(R.string.action_water_now, (d, w) -> onWaterPlant(plant))
                .setNegativeButton(android.R.string.ok, null)
                .show();
    }

    @Override
    public void onWaterPlant(Plant plant) {
        if (dbHelper.markPlantWatered(plant)) {
            Toast.makeText(requireContext(), getString(R.string.msg_plant_watered, plant.getName()), Toast.LENGTH_SHORT).show();
            notifyAllTabsChanged();
        }
    }

    @Override
    public void onToggleFavorite(Plant plant) {
        boolean nextState = !plant.isFavorite();
        if (dbHelper.togglePlantFavorite(plant.getId(), nextState)) {
            int msg = nextState ? R.string.msg_favorite_added : R.string.msg_favorite_removed;
            Toast.makeText(requireContext(), getString(msg, plant.getName()), Toast.LENGTH_SHORT).show();
            notifyAllTabsChanged();
        }
    }

    @Override
    public void onEditPlant(Plant plant) {
        PlantDialogHelper.showPlantFormDialog(requireContext(), dbHelper, plant, this::notifyAllTabsChanged);
    }

    @Override
    public void onSharePlant(Plant plant) {
        String shareText = "FloraLog Care Card — " + plant.getName()
                + " (" + plant.getSpecies() + ")\n"
                + "Spot: " + plant.getLocation() + " | Light: " + plant.getSunlight() + "\n"
                + "Water every " + plant.getWateringDays() + " days.";
        Intent sendIntent = new Intent(Intent.ACTION_SEND);
        sendIntent.setType("text/plain");
        sendIntent.putExtra(Intent.EXTRA_TEXT, shareText);
        startActivity(Intent.createChooser(sendIntent, getString(R.string.action_share)));
    }

    @Override
    public void onDeletePlant(Plant plant) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.action_delete)
                .setMessage("Remove " + plant.getName() + " from your FloraLog conservatory?")
                .setNegativeButton(R.string.btn_cancel, null)
                .setPositiveButton(R.string.btn_delete, (d, w) -> {
                    dbHelper.deletePlant(plant.getId());
                    Toast.makeText(requireContext(), getString(R.string.msg_plant_deleted, plant.getName()), Toast.LENGTH_SHORT).show();
                    notifyAllTabsChanged();
                })
                .show();
    }

    private void notifyAllTabsChanged() {
        if (getActivity() instanceof PlantCatalogActivity) {
            ((PlantCatalogActivity) getActivity()).refreshAllTabs();
        } else {
            refreshPlants();
        }
    }
}
