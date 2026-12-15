package com.example.util;

import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.example.R;
import com.example.data.FloraDatabaseHelper;
import com.example.model.Plant;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

/**
 * Reusable Material dialog helper for adding or editing a Plant record in SQLite.
 */
public final class PlantDialogHelper {

    public interface OnPlantSavedListener {
        void onPlantSaved();
    }

    private PlantDialogHelper() {}

    public static void showPlantFormDialog(
            Context context,
            FloraDatabaseHelper dbHelper,
            @Nullable Plant existingPlant,
            OnPlantSavedListener onSaved
    ) {
        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_plant_form, null);
        TextInputEditText etName = dialogView.findViewById(R.id.et_dialog_plant_name);
        TextInputEditText etSpecies = dialogView.findViewById(R.id.et_dialog_plant_species);
        TextInputEditText etLocation = dialogView.findViewById(R.id.et_dialog_plant_location);
        TextInputEditText etSunlight = dialogView.findViewById(R.id.et_dialog_plant_sunlight);
        TextInputEditText etWaterDays = dialogView.findViewById(R.id.et_dialog_watering_days);
        TextInputEditText etNotes = dialogView.findViewById(R.id.et_dialog_plant_notes);

        boolean isEdit = existingPlant != null;
        if (isEdit) {
            etName.setText(existingPlant.getName());
            etSpecies.setText(existingPlant.getSpecies());
            etLocation.setText(existingPlant.getLocation());
            etSunlight.setText(existingPlant.getSunlight());
            etWaterDays.setText(String.valueOf(existingPlant.getWateringDays()));
            etNotes.setText(existingPlant.getNotes());
        } else {
            etSunlight.setText("Bright Indirect");
            etWaterDays.setText("7");
        }

        new MaterialAlertDialogBuilder(context)
                .setTitle(isEdit ? R.string.dialog_edit_plant_title : R.string.dialog_add_plant_title)
                .setView(dialogView)
                .setNegativeButton(R.string.btn_cancel, null)
                .setPositiveButton(R.string.btn_save, (dialog, which) -> {
                    String name = etName.getText() != null ? etName.getText().toString().trim() : "";
                    if (TextUtils.isEmpty(name)) {
                        Toast.makeText(context, R.string.hint_plant_name, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    String species = etSpecies.getText() != null ? etSpecies.getText().toString().trim() : "";
                    String location = etLocation.getText() != null ? etLocation.getText().toString().trim() : "";
                    String sunlight = etSunlight.getText() != null ? etSunlight.getText().toString().trim() : "";
                    String notes = etNotes.getText() != null ? etNotes.getText().toString().trim() : "";
                    int waterDays = 7;
                    try {
                        String rawDays = etWaterDays.getText() != null ? etWaterDays.getText().toString().trim() : "7";
                        waterDays = Integer.parseInt(rawDays);
                    } catch (NumberFormatException ignored) {
                        waterDays = 7;
                    }

                    if (isEdit) {
                        dbHelper.updatePlant(existingPlant.getId(), name, species, location, sunlight, waterDays, notes);
                        Toast.makeText(context, context.getString(R.string.msg_plant_updated, name), Toast.LENGTH_SHORT).show();
                    } else {
                        dbHelper.addPlant(name, species, location, sunlight, waterDays, notes);
                        Toast.makeText(context, context.getString(R.string.msg_plant_added, name), Toast.LENGTH_SHORT).show();
                    }
                    if (onSaved != null) {
                        onSaved.onPlantSaved();
                    }
                })
                .show();
    }
}
