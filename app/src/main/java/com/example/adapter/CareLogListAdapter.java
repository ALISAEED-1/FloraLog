package com.example.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.R;
import com.example.model.CareLog;

import java.util.List;
import java.util.Locale;

/**
 * Assignment 3 - Custom ArrayAdapter for ListView:
 * Binds SQLite CareLog entries into styled botanical care history rows.
 */
public class CareLogListAdapter extends ArrayAdapter<CareLog> {

    public CareLogListAdapter(@NonNull Context context, @NonNull List<CareLog> logs) {
        super(context, 0, logs);
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.item_care_log, parent, false);
            holder = new ViewHolder(convertView);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        CareLog log = getItem(position);
        if (log != null) {
            holder.tvPlantName.setText(log.getPlantName());
            holder.tvActionPill.setText(log.getActionType());
            holder.tvNote.setText(log.getNote());
            holder.tvTimestamp.setText(log.getTimestamp());

            String actionLower = log.getActionType().toLowerCase(Locale.US);
            if (actionLower.contains("water") || actionLower.contains("mist")) {
                holder.ivIcon.setImageResource(R.drawable.ic_water_drop);
                holder.ivIcon.setBackgroundResource(R.drawable.bg_icon_badge_primary);
                holder.ivIcon.setColorFilter(ContextCompat.getColor(getContext(), R.color.flora_primary));
            } else if (actionLower.contains("sun") || actionLower.contains("rotat")) {
                holder.ivIcon.setImageResource(R.drawable.ic_sun);
                holder.ivIcon.setBackgroundResource(R.drawable.bg_icon_badge_tertiary);
                holder.ivIcon.setColorFilter(ContextCompat.getColor(getContext(), R.color.flora_tertiary));
            } else {
                holder.ivIcon.setImageResource(R.drawable.ic_leaf);
                holder.ivIcon.setBackgroundResource(R.drawable.bg_icon_badge_secondary);
                holder.ivIcon.setColorFilter(ContextCompat.getColor(getContext(), R.color.flora_secondary));
            }
        }
        return convertView;
    }

    private static class ViewHolder {
        final ImageView ivIcon;
        final TextView tvPlantName;
        final TextView tvActionPill;
        final TextView tvNote;
        final TextView tvTimestamp;

        ViewHolder(View view) {
            ivIcon = view.findViewById(R.id.iv_log_icon);
            tvPlantName = view.findViewById(R.id.tv_log_plant_name);
            tvActionPill = view.findViewById(R.id.tv_log_action_pill);
            tvNote = view.findViewById(R.id.tv_log_note);
            tvTimestamp = view.findViewById(R.id.tv_log_timestamp);
        }
    }
}
