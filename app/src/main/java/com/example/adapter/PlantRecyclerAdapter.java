package com.example.adapter;

import android.content.Context;
import android.view.ContextMenu;
import android.view.LayoutInflater;
import android.view.MenuInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.example.model.Plant;

import java.util.ArrayList;
import java.util.List;

/**
 * Assignment 3 - Custom RecyclerView.Adapter:
 * Displays SQLite-backed Plant cards, exposes an overflow PopupMenu per item,
 * and supports long-press ContextMenu selection.
 */
public class PlantRecyclerAdapter extends RecyclerView.Adapter<PlantRecyclerAdapter.PlantViewHolder> {

    public interface PlantActionListener {
        void onPlantClick(Plant plant);
        void onWaterPlant(Plant plant);
        void onToggleFavorite(Plant plant);
        void onEditPlant(Plant plant);
        void onSharePlant(Plant plant);
        void onDeletePlant(Plant plant);
    }

    private final List<Plant> plants = new ArrayList<>();
    private final PlantActionListener listener;
    private Plant contextSelectedPlant;

    public PlantRecyclerAdapter(PlantActionListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Plant> newPlants) {
        plants.clear();
        if (newPlants != null) {
            plants.addAll(newPlants);
        }
        notifyDataSetChanged();
    }

    public Plant getContextSelectedPlant() {
        return contextSelectedPlant;
    }

    @NonNull
    @Override
    public PlantViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_plant_card, parent, false);
        return new PlantViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PlantViewHolder holder, int position) {
        Plant plant = plants.get(position);
        Context context = holder.itemView.getContext();

        holder.tvName.setText(plant.getName());
        holder.tvSpecies.setText(plant.getSpecies());
        holder.tvMeta.setText(plant.getLocation() + " • " + plant.getSunlight());
        holder.ivFavorite.setVisibility(plant.isFavorite() ? View.VISIBLE : View.GONE);

        int daysRemaining = plant.getDaysRemaining();
        if (daysRemaining < 0) {
            holder.tvStatus.setText(R.string.status_needs_water);
            holder.tvStatus.setBackgroundResource(R.drawable.bg_status_urgent);
            holder.tvStatus.setTextColor(ContextCompat.getColor(context, R.color.flora_status_urgent_text));
            holder.ivBadge.setBackgroundResource(R.drawable.bg_icon_badge_secondary);
            holder.ivBadge.setImageResource(R.drawable.ic_water_drop);
            holder.ivBadge.setColorFilter(ContextCompat.getColor(context, R.color.flora_secondary));
        } else if (daysRemaining == 0) {
            holder.tvStatus.setText(R.string.status_due_today);
            holder.tvStatus.setBackgroundResource(R.drawable.bg_status_urgent);
            holder.tvStatus.setTextColor(ContextCompat.getColor(context, R.color.flora_status_urgent_text));
            holder.ivBadge.setBackgroundResource(R.drawable.bg_icon_badge_tertiary);
            holder.ivBadge.setImageResource(R.drawable.ic_water_drop);
            holder.ivBadge.setColorFilter(ContextCompat.getColor(context, R.color.flora_tertiary));
        } else {
            holder.tvStatus.setText(context.getString(R.string.status_healthy_days, daysRemaining));
            holder.tvStatus.setBackgroundResource(R.drawable.bg_status_healthy);
            holder.tvStatus.setTextColor(ContextCompat.getColor(context, R.color.flora_status_healthy_text));
            holder.ivBadge.setBackgroundResource(R.drawable.bg_icon_badge_primary);
            holder.ivBadge.setImageResource(R.drawable.ic_leaf);
            holder.ivBadge.setColorFilter(ContextCompat.getColor(context, R.color.flora_primary));
        }

        holder.itemView.setOnClickListener(v -> listener.onPlantClick(plant));

        // Long press tracks the active plant for Context Menu
        holder.itemView.setOnLongClickListener(v -> {
            contextSelectedPlant = plant;
            return false; // Let Android display the registered Context Menu
        });

        // Overflow button triggers item Popup Menu (Assignment 3)
        holder.btnPopup.setOnClickListener(v -> showPopupMenu(v, plant));
    }

    private void showPopupMenu(View anchor, Plant plant) {
        PopupMenu popupMenu = new PopupMenu(anchor.getContext(), anchor);
        MenuInflater inflater = popupMenu.getMenuInflater();
        inflater.inflate(R.menu.menu_plant_popup, popupMenu.getMenu());
        popupMenu.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.popup_water) {
                listener.onWaterPlant(plant);
                return true;
            } else if (id == R.id.popup_favorite) {
                listener.onToggleFavorite(plant);
                return true;
            } else if (id == R.id.popup_edit) {
                listener.onEditPlant(plant);
                return true;
            } else if (id == R.id.popup_share) {
                listener.onSharePlant(plant);
                return true;
            } else if (id == R.id.popup_delete) {
                listener.onDeletePlant(plant);
                return true;
            }
            return false;
        });
        popupMenu.show();
    }

    @Override
    public int getItemCount() {
        return plants.size();
    }

    static class PlantViewHolder extends RecyclerView.ViewHolder implements View.OnCreateContextMenuListener {
        final ImageView ivBadge;
        final TextView tvName;
        final TextView tvSpecies;
        final TextView tvMeta;
        final TextView tvStatus;
        final ImageView ivFavorite;
        final ImageButton btnPopup;

        PlantViewHolder(@NonNull View itemView) {
            super(itemView);
            ivBadge = itemView.findViewById(R.id.iv_plant_badge);
            tvName = itemView.findViewById(R.id.tv_plant_name);
            tvSpecies = itemView.findViewById(R.id.tv_plant_species);
            tvMeta = itemView.findViewById(R.id.tv_plant_meta);
            tvStatus = itemView.findViewById(R.id.tv_plant_status);
            ivFavorite = itemView.findViewById(R.id.iv_plant_favorite);
            btnPopup = itemView.findViewById(R.id.btn_plant_popup);
            itemView.setOnCreateContextMenuListener(this);
        }

        @Override
        public void onCreateContextMenu(ContextMenu menu, View v, ContextMenu.ContextMenuInfo menuInfo) {
            menu.setHeaderTitle(tvName.getText());
            menu.add(0, R.id.ctx_plant_water, 0, R.string.action_water_now);
            menu.add(0, R.id.ctx_plant_edit, 1, R.string.action_edit);
            menu.add(0, R.id.ctx_plant_delete, 2, R.string.action_delete);
        }
    }
}
