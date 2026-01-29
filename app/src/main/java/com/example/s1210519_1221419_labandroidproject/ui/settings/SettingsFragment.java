package com.example.s1210519_labandroidproject.ui.settings;


import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.Toast;

import com.example.s1210519_labandroidproject.R;

import java.util.ArrayList;

public class SettingsFragment extends Fragment {


    // UI
    private Switch switchTheme;
    private Spinner spinnerPeriod;
    private Spinner spinnerCatType;
    private EditText etNewCategory;
    private Button btnAddCategory;
    private ListView listCategories;

    public static SettingsFragment newInstance() {
        return new SettingsFragment();
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        // Inflate the settings fragment layout
        View view = inflater.inflate(R.layout.fragment_settings, container, false);

        switchTheme = view.findViewById(R.id.switchTheme);
        spinnerPeriod = view.findViewById(R.id.spinnerPeriod);
        spinnerCatType = view.findViewById(R.id.spinnerCatType);
        etNewCategory = view.findViewById(R.id.etNewCategory);
        btnAddCategory = view.findViewById(R.id.btnAddCategory);
        listCategories = view.findViewById(R.id.listCategories);

        // Setup period spinner
        ArrayAdapter<String> periodAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item,
                new String[]{"Daily", "Weekly", "Monthly"});
        periodAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerPeriod.setAdapter(periodAdapter);

        // Setup category type spinner
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item,
                new String[]{"Expense", "Income"});
        typeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCatType.setAdapter(typeAdapter);

        // Load saved preferences
        SharedPreferences prefs = getActivity().getSharedPreferences("app_prefs", getContext().MODE_PRIVATE);
        boolean dark = prefs.getBoolean("theme_dark", false);
        // Set theme switch state
        switchTheme.setChecked(dark);

        String period = prefs.getString("default_period", "Monthly");
        int pos = period.equalsIgnoreCase("Daily") ? 0 : period.equalsIgnoreCase("Weekly") ? 1 : 2;
        spinnerPeriod.setSelection(pos);

        // Category list
        loadCategories();

        // Click listeners
        switchTheme.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean("theme_dark", isChecked).apply();
            // Apply theme immediately by restarting the activity
            getActivity().recreate();
            Toast.makeText(getContext(), "Theme updated", Toast.LENGTH_SHORT).show();
        });

        spinnerPeriod.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view1, int position, long id) {
                String val = (String) parent.getItemAtPosition(position);
                prefs.edit().putString("default_period", val).apply();
                Toast.makeText(getContext(), "Default period: " + val, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {

            }
        });

        btnAddCategory.setOnClickListener(v -> {
            String name = etNewCategory.getText().toString().trim();
            if (name.isEmpty()) {
                etNewCategory.setError("Enter category name");
                return;
            }
            String type = spinnerCatType.getSelectedItem().toString().toLowerCase();
            SharedPreferences userPrefs = getActivity().getSharedPreferences("user_prefs", getContext().MODE_PRIVATE);
            String email = userPrefs.getString("logged_in_email", "");
            com.example.s1210519_labandroidproject.database.DatabaseHelper db = new com.example.s1210519_labandroidproject.database.DatabaseHelper(getContext());
            
            // Check for duplicates
            if (db.categoryExists(email, name, type)) {
                Toast.makeText(getContext(), "Category already exists", Toast.LENGTH_SHORT).show();
                return;
            }
            
            long id = db.insertCategory(email, name, type);
            if (id != -1) {
                etNewCategory.setText("");
                Toast.makeText(getContext(), "Category added", Toast.LENGTH_SHORT).show();
                loadCategories();
            } else {
                Toast.makeText(getContext(), "Failed to add", Toast.LENGTH_SHORT).show();
            }
        });

        listCategories.setOnItemLongClickListener((parent, view12, position, id) -> {
            // delete selected
            String item = (String) parent.getItemAtPosition(position);
            // item format: "id:name"
            String[] parts = item.split(":", 2);
            int cid = Integer.parseInt(parts[0]);
            boolean ok = new com.example.s1210519_labandroidproject.database.DatabaseHelper(getContext()).deleteCategory(cid);
            if (ok) {
                Toast.makeText(getContext(), "Deleted", Toast.LENGTH_SHORT).show();
                loadCategories();
            }
            return true;
        });

        return view;
    }

    private void loadCategories() {
        SharedPreferences userPrefs = getActivity().getSharedPreferences("user_prefs", getContext().MODE_PRIVATE);
        String email = userPrefs.getString("logged_in_email", "");
        String type = spinnerCatType.getSelectedItem().toString().toLowerCase();
        Cursor c = new com.example.s1210519_labandroidproject.database.DatabaseHelper(getContext()).getCategories(email, type);
        ArrayList<String> list = new ArrayList<>();
        while (c.moveToNext()) {
            list.add(c.getInt(0) + ":" + c.getString(1));
        }
        c.close();
        ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_list_item_1, list);
        listCategories.setAdapter(adapter);
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
    }

}