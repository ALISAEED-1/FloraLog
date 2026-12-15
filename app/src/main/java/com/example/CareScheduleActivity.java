package com.example;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.ContextMenu;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.adapter.CareLogListAdapter;
import com.example.data.FloraDatabaseHelper;
import com.example.data.SessionManager;
import com.example.model.CareLog;
import com.example.util.EdgeToEdgeHelper;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

/**
 * Assignment 3 - Care History Screen:
 * Demonstrates classic Android ListView + Custom ArrayAdapter (CareLogListAdapter)
 * + Context Menu (long-press to edit or delete SQLite care log entries).
 */
public class CareScheduleActivity extends AppCompatActivity {

    private FloraDatabaseHelper dbHelper;
    private final List<CareLog> careLogs = new ArrayList<>();
    private CareLogListAdapter adapter;
    private ListView listView;
    private TextView tvEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        new SessionManager(this).applySavedTheme();
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_care_schedule);
        EdgeToEdgeHelper.enableAndApplyInsets(this, findViewById(R.id.care_root));

        dbHelper = new FloraDatabaseHelper(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar_care);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        listView = findViewById(R.id.lv_care_logs);
        tvEmpty = findViewById(R.id.tv_empty_logs);

        adapter = new CareLogListAdapter(this, careLogs);
        listView.setAdapter(adapter);
        registerForContextMenu(listView);

        listView.setOnItemClickListener((parent, view, position, id) -> {
            CareLog clicked = careLogs.get(position);
            showCareLogDialog(clicked);
        });

        FloatingActionButton fab = findViewById(R.id.fab_add_care_log);
        fab.setOnClickListener(v -> showCareLogDialog(null));

        reloadCareLogs();
    }

    private void reloadCareLogs() {
        careLogs.clear();
        careLogs.addAll(dbHelper.getAllCareLogs());
        adapter.notifyDataSetChanged();

        boolean isEmpty = careLogs.isEmpty();
        listView.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        tvEmpty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onCreateContextMenu(ContextMenu menu, View v, ContextMenu.ContextMenuInfo menuInfo) {
        super.onCreateContextMenu(menu, v, menuInfo);
        if (v.getId() == R.id.lv_care_logs) {
            getMenuInflater().inflate(R.menu.menu_carelog_context, menu);
            AdapterView.AdapterContextMenuInfo info = (AdapterView.AdapterContextMenuInfo) menuInfo;
            if (info != null && info.position >= 0 && info.position < careLogs.size()) {
                menu.setHeaderTitle(careLogs.get(info.position).getPlantName());
            }
        }
    }

    @Override
    public boolean onContextItemSelected(@NonNull MenuItem item) {
        AdapterView.AdapterContextMenuInfo info = (AdapterView.AdapterContextMenuInfo) item.getMenuInfo();
        if (info == null || info.position < 0 || info.position >= careLogs.size()) {
            return super.onContextItemSelected(item);
        }

        CareLog selected = careLogs.get(info.position);
        int id = item.getItemId();
        if (id == R.id.ctx_log_edit) {
            showCareLogDialog(selected);
            return true;
        } else if (id == R.id.ctx_log_delete) {
            dbHelper.deleteCareLog(selected.getId());
            Toast.makeText(this, R.string.msg_log_deleted, Toast.LENGTH_SHORT).show();
            reloadCareLogs();
            return true;
        }
        return super.onContextItemSelected(item);
    }

    private void showCareLogDialog(@Nullable CareLog existing) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_care_log_form, null);
        TextInputEditText etPlant = view.findViewById(R.id.et_dialog_log_plant);
        TextInputEditText etAction = view.findViewById(R.id.et_dialog_log_action);
        TextInputEditText etNote = view.findViewById(R.id.et_dialog_log_note);

        boolean isEdit = existing != null;
        if (isEdit) {
            etPlant.setText(existing.getPlantName());
            etAction.setText(existing.getActionType());
            etNote.setText(existing.getNote());
        } else {
            etAction.setText("Watered");
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle(isEdit ? R.string.dialog_edit_log_title : R.string.dialog_add_log_title)
                .setView(view)
                .setNegativeButton(R.string.btn_cancel, null)
                .setPositiveButton(R.string.btn_save, (d, w) -> {
                    String plantName = etPlant.getText() != null ? etPlant.getText().toString().trim() : "";
                    String action = etAction.getText() != null ? etAction.getText().toString().trim() : "Watered";
                    String note = etNote.getText() != null ? etNote.getText().toString().trim() : "";

                    if (TextUtils.isEmpty(plantName)) {
                        Toast.makeText(this, R.string.hint_log_plant_name, Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (isEdit) {
                        dbHelper.updateCareLog(existing.getId(), plantName, action, note);
                    } else {
                        dbHelper.addCareLog(0, plantName, action, note);
                    }
                    Toast.makeText(this, R.string.msg_log_saved, Toast.LENGTH_SHORT).show();
                    reloadCareLogs();
                })
                .show();
    }
}
