package com.example.s1210519_labandroidproject.ui.budget;

import android.app.AlertDialog;
import android.database.Cursor;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import com.example.s1210519_labandroidproject.R;
import com.example.s1210519_labandroidproject.database.DatabaseHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class BudgetFragment extends Fragment {

    private RecyclerView rvBudgets;
    private MaterialButton fabAddBudget;
    private DatabaseHelper db;
    private BudgetAdapter adapter;
    private List<BudgetItem> list = new ArrayList<>();

    public BudgetFragment() {
        // Required empty public constructor
    }

    public static BudgetFragment newInstance() {
        return new BudgetFragment();
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the budget fragment layout
        View view = inflater.inflate(R.layout.fragment_budget, container, false);
        rvBudgets = view.findViewById(R.id.rvBudgets);
        fabAddBudget = view.findViewById(R.id.fabAddBudget);
        db = new DatabaseHelper(getContext());

        // Set up recycler view
        rvBudgets.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new BudgetAdapter(list, this);
        rvBudgets.setAdapter(adapter);

        loadBudgets();

        // Ensure button is visible and clickable
        fabAddBudget.setVisibility(View.VISIBLE);
        fabAddBudget.setOnClickListener(v -> {
            if (getContext() != null) Toast.makeText(getContext(), "Button clicked", Toast.LENGTH_SHORT).show();
            showAddDialog();
        });

        return view;
    }

    void loadBudgets() {
        list.clear();
        Cursor c = null;
        try {
            String email = getActivity().getSharedPreferences("user_prefs", getContext().MODE_PRIVATE).getString("logged_in_email", "");
            c = db.getBudgetsForUser(email);
            while (c.moveToNext()) {
                int id = c.getInt(0);
                String category = c.getString(1);
                double limit = c.getDouble(2);
                int month = c.getInt(3);
                int year = c.getInt(4);
                int active = c.getInt(5);

                double spent = db.getSpentForCategoryMonth(email, category, month, year);
                list.add(new BudgetItem(id, category, limit, month, year, active, spent));
            }
            adapter.notifyDataSetChanged();
            // debug: show logged-in user and count
            if (getContext() != null) {
                final int count = list.size();
                Toast.makeText(getContext(), "User: " + email + " — Budgets: " + count, Toast.LENGTH_LONG).show();
            }
        } catch (Exception e) {
            e.printStackTrace();
            if (getContext() != null) {
                Toast.makeText(getContext(), "Error loading budgets: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        } finally {
            if (c != null) c.close();
        }
    }

    void showAddDialog() {
        View v = LayoutInflater.from(getContext()).inflate(R.layout.dialog_add_budget, null);
        Spinner spinnerCat = v.findViewById(R.id.spinnerCategoryBudget);
        EditText etLimit = v.findViewById(R.id.etLimitAmount);
        Spinner spinnerMonth = v.findViewById(R.id.spinnerMonth);
        Spinner spinnerYear = v.findViewById(R.id.spinnerYear);

        // load categories (expense categories only)
        String email = getActivity().getSharedPreferences("user_prefs", getContext().MODE_PRIVATE).getString("logged_in_email", "");
        Cursor catC = db.getCategories(email, "expense");
        List<String> catList = new ArrayList<>();
        while (catC.moveToNext()) catList.add(catC.getString(1));
        catC.close();
        if (catList.isEmpty()) catList.add("Other");
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item, catList);
        catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCat.setAdapter(catAdapter);

        // months
        List<String> months = new ArrayList<>();
        for (int i = 1; i <= 12; i++) months.add(String.valueOf(i));
        ArrayAdapter<String> monthAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item, months);
        monthAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMonth.setAdapter(monthAdapter);

        // years (this year and next)
        int y = Calendar.getInstance().get(Calendar.YEAR);
        List<String> years = new ArrayList<>();
        years.add(String.valueOf(y));
        years.add(String.valueOf(y + 1));
        ArrayAdapter<String> yearAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item, years);
        yearAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerYear.setAdapter(yearAdapter);

        AlertDialog.Builder b = new AlertDialog.Builder(getContext());
        b.setTitle("Add Budget");
        b.setView(v);
        b.setPositiveButton("Add", (dialog, which) -> {
            String category = spinnerCat.getSelectedItem().toString();
            String amtStr = etLimit.getText().toString().trim();
            if (amtStr.isEmpty()) {
                Toast.makeText(getContext(), "Limit required", Toast.LENGTH_SHORT).show();
                return;
            }
            double amt = Double.parseDouble(amtStr);
            int month = Integer.parseInt(spinnerMonth.getSelectedItem().toString());
            int year = Integer.parseInt(spinnerYear.getSelectedItem().toString());

            long id = db.insertBudget(email, category, amt, month, year, 1);
            if (id != -1) {
                Toast.makeText(getContext(), "Budget added", Toast.LENGTH_SHORT).show();
                loadBudgets();
            } else {
                Toast.makeText(getContext(), "Failed to add", Toast.LENGTH_SHORT).show();
            }
        });
        b.setNegativeButton("Cancel", null);
        b.show();
    }

    public void deleteBudgetWithUndo(BudgetItem item) {
        if (db.deleteBudget(item.id)) {
            loadBudgets();
            Snackbar.make(requireView(), "Budget deleted", Snackbar.LENGTH_LONG).setAction("Undo", v -> {
                long id2 = db.insertBudget(getActivity().getSharedPreferences("user_prefs", getContext().MODE_PRIVATE).getString("logged_in_email", ""), item.category, item.limit, item.month, item.year, item.active);
                if (id2 != -1) {
                    Toast.makeText(getContext(), "Restored", Toast.LENGTH_SHORT).show();
                    loadBudgets();
                }
            }).show();
        }
    }

    public void editBudget(BudgetItem item) {
        // show dialog prefilled
        View v = LayoutInflater.from(getContext()).inflate(R.layout.dialog_add_budget, null);
        Spinner spinnerCat = v.findViewById(R.id.spinnerCategoryBudget);
        EditText etLimit = v.findViewById(R.id.etLimitAmount);
        Spinner spinnerMonth = v.findViewById(R.id.spinnerMonth);
        Spinner spinnerYear = v.findViewById(R.id.spinnerYear);

        String email = getActivity().getSharedPreferences("user_prefs", getContext().MODE_PRIVATE).getString("logged_in_email", "");
        Cursor catC = db.getCategories(email, "expense");
        List<String> catList = new ArrayList<>();
        while (catC.moveToNext()) catList.add(catC.getString(1));
        catC.close();
        if (catList.isEmpty()) catList.add("Other");
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item, catList);
        catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCat.setAdapter(catAdapter);

        List<String> months = new ArrayList<>();
        for (int i = 1; i <= 12; i++) months.add(String.valueOf(i));
        ArrayAdapter<String> monthAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item, months);
        monthAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMonth.setAdapter(monthAdapter);

        int y = Calendar.getInstance().get(Calendar.YEAR);
        List<String> years = new ArrayList<>();
        years.add(String.valueOf(y));
        years.add(String.valueOf(y + 1));
        ArrayAdapter<String> yearAdapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item, years);
        yearAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerYear.setAdapter(yearAdapter);

        // set current values
        etLimit.setText(String.valueOf(item.limit));
        for (int i = 0; i < spinnerCat.getAdapter().getCount(); i++) {
            if (spinnerCat.getAdapter().getItem(i).toString().equals(item.category)) { spinnerCat.setSelection(i); break; }
        }
        for (int i = 0; i < spinnerMonth.getAdapter().getCount(); i++) {
            if (Integer.parseInt(spinnerMonth.getAdapter().getItem(i).toString()) == item.month) { spinnerMonth.setSelection(i); break; }
        }
        for (int i = 0; i < spinnerYear.getAdapter().getCount(); i++) {
            if (Integer.parseInt(spinnerYear.getAdapter().getItem(i).toString()) == item.year) { spinnerYear.setSelection(i); break; }
        }

        AlertDialog.Builder b = new AlertDialog.Builder(getContext());
        b.setTitle("Edit Budget");
        b.setView(v);
        b.setPositiveButton("Save", (dialog, which) -> {
            String category = spinnerCat.getSelectedItem().toString();
            String amtStr = etLimit.getText().toString().trim();
            if (amtStr.isEmpty()) {
                Toast.makeText(getContext(), "Limit required", Toast.LENGTH_SHORT).show();
                return;
            }
            double amt = Double.parseDouble(amtStr);
            int month = Integer.parseInt(spinnerMonth.getSelectedItem().toString());
            int year = Integer.parseInt(spinnerYear.getSelectedItem().toString());

            if (db.updateBudget(item.id, category, amt, month, year, item.active)) {
                Toast.makeText(getContext(), "Updated", Toast.LENGTH_SHORT).show();
                loadBudgets();
            } else {
                Toast.makeText(getContext(), "Failed to update", Toast.LENGTH_SHORT).show();
            }
        });
        b.setNegativeButton("Cancel", null);
        b.show();
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);
    }
}