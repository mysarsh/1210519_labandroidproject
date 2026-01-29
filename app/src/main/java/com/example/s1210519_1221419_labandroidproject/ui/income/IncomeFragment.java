package com.example.s1210519_labandroidproject.ui.income;


import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;

import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.Toast;
import android.widget.AdapterView;

import com.example.s1210519_labandroidproject.R;
import com.example.s1210519_labandroidproject.database.DatabaseHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.List;
import android.app.DatePickerDialog;
import com.google.android.material.snackbar.Snackbar;

public class IncomeFragment extends Fragment {

    EditText etAmount, etDescription, etDate;
    Spinner spinnerCategory;
    Button btnAddIncome, btnPickDate;
    ListView listIncome;

    DatabaseHelper dbHelper;
    ArrayAdapter<String> adapter;
    ArrayList<String> incomeList;
    ArrayList<Integer> incomeIds;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        // Inflate the income fragment layout
        View view = inflater.inflate(R.layout.fragment_income, container, false);

        // Initialize form fields
        etAmount = view.findViewById(R.id.etAmount);
        spinnerCategory = view.findViewById(R.id.spinnerCategory);
        etDescription = view.findViewById(R.id.etDescription);
        etDate = view.findViewById(R.id.etDate);
        btnAddIncome = view.findViewById(R.id.btnAddIncome);
        btnPickDate = view.findViewById(R.id.btnPickDate);
        listIncome = view.findViewById(R.id.listIncome);

        dbHelper = new DatabaseHelper(getContext());
        incomeList = new ArrayList<>();
        incomeIds = new ArrayList<>();

        // Set default date to today
        String defaultDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
        etDate.setText(defaultDate);

        // Open date picker when clicking the button or date field
        View.OnClickListener openDatePicker = v -> showDatePicker(etDate);
        btnPickDate.setOnClickListener(openDatePicker);
        etDate.setOnClickListener(openDatePicker);

        // load categories for spinner
        loadCategories();

        loadIncome();

        btnAddIncome.setOnClickListener(v -> addIncome());

        return view;
    }

    // Add new income to database
    private void addIncome() {

        String amountStr = etAmount.getText().toString();
        String description = etDescription.getText().toString();
        String date = etDate.getText().toString();


        if (amountStr.isEmpty()) {
            Toast.makeText(getContext(), "Please fill required fields", Toast.LENGTH_SHORT).show();
            return;
        }

        double amount = Double.parseDouble(amountStr);

        // Validate category selection
        if (spinnerCategory.getSelectedItemPosition() <= 0) {
            Toast.makeText(getContext(), "Please select a category", Toast.LENGTH_SHORT).show();
            return;
        }
        String category = (String) spinnerCategory.getSelectedItem();

        // Get logged-in email from SharedPreferences
        SharedPreferences prefs = getActivity().getSharedPreferences("user_prefs", Context.MODE_PRIVATE);
        String email = prefs.getString("logged_in_email", "");

        SQLiteDatabase db = dbHelper.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put("user_email", email);
        values.put("amount", amount);
        values.put("category", category);
        values.put("description", description);
        values.put("date", date);

        db.insert("income", null, values);

        // Check budgets for this transaction
        checkBudgetAfterTransaction(email, category, date);

        etAmount.setText("");
        spinnerCategory.setSelection(0);
        etDescription.setText("");
        // reset date to today
        etDate.setText(new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date()));


        loadIncome();
    }

    // Load and display income list
    private void loadIncome() {

        incomeList.clear();
        if (incomeIds == null) incomeIds = new ArrayList<>();
        incomeIds.clear();

        SharedPreferences prefs = getActivity().getSharedPreferences("user_prefs", Context.MODE_PRIVATE);
        String email = prefs.getString("logged_in_email", "");

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT id, amount, category, date FROM income WHERE user_email = ? ORDER BY date DESC",
                new String[]{email});

        while (cursor.moveToNext()) {
            int id = cursor.getInt(0);
            String item =
                    cursor.getDouble(1) + " | " +
                            cursor.getString(2) + " | " +
                            cursor.getString(3);
            incomeIds.add(id);
            incomeList.add(item);
        }

        cursor.close();

        adapter = new ArrayAdapter<>(getContext(),
                android.R.layout.simple_list_item_1, incomeList);
        listIncome.setAdapter(adapter);

        listIncome.setOnItemClickListener((parent, view, position, id) -> {
            int recordId = incomeIds.get(position);
            android.content.Intent intent = new android.content.Intent(getContext(), com.example.s1210519_labandroidproject.ui.transaction.EditTransactionActivity.class);
            intent.putExtra("type", "income");
            intent.putExtra("id", recordId);
            startActivity(intent);
        });

        listIncome.setOnItemLongClickListener((parent, view, position, id) -> {
            int recordId = incomeIds.get(position);
            new androidx.appcompat.app.AlertDialog.Builder(getContext())
                    .setTitle("Delete")
                    .setMessage("Delete this income record?")
                    .setPositiveButton("Delete", (dialog, which) -> {
                        // fetch record details
                        Cursor c = dbHelper.getReadableDatabase().rawQuery(
                                "SELECT user_email, amount, category, date, description FROM income WHERE id=?",
                                new String[]{String.valueOf(recordId)});
                        final String[] uEmailArr = new String[1];
                        final double[] amtArr = new double[1];
                        final String[] catArr = new String[1];
                        final String[] dateArr = new String[1];
                        final String[] descArr = new String[1];
                        uEmailArr[0] = "";
                        amtArr[0] = 0.0;
                        catArr[0] = "";
                        dateArr[0] = "";
                        descArr[0] = "";
                        if (c.moveToFirst()) {
                            uEmailArr[0] = c.getString(0);
                            amtArr[0] = c.getDouble(1);
                            catArr[0] = c.getString(2);
                            dateArr[0] = c.getString(3);
                            descArr[0] = c.getString(4);
                        }
                        c.close();

                        if (dbHelper.deleteIncome(recordId)) {
                            loadIncome();
                            Snackbar.make(requireView(), "Income deleted", Snackbar.LENGTH_LONG)
                                    .setAction("Undo", v2 -> {
                                        long id2 = dbHelper.insertIncome(uEmailArr[0], amtArr[0], catArr[0], dateArr[0], descArr[0]);
                                        if (id2 != -1) {
                                            Toast.makeText(getContext(), "Restored", Toast.LENGTH_SHORT).show();
                                            loadIncome();
                                        }
                                    }).show();
                        } else {
                            Toast.makeText(getContext(), "Failed to delete", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            return true;
        });
    }

    // Show date picker dialog
    private void showDatePicker(final EditText target) {
        String current = target.getText().toString();
        final Calendar c = Calendar.getInstance();
        try {
            String[] parts = current.split("-");
            if (parts.length == 3) {
                int y = Integer.parseInt(parts[0]);
                int m = Integer.parseInt(parts[1]) - 1;
                int d = Integer.parseInt(parts[2]);
                c.set(y, m, d);
            }
        } catch (Exception e) {
            // ignore and use today
        }
        int year = c.get(Calendar.YEAR);
        int month = c.get(Calendar.MONTH);
        int day = c.get(Calendar.DAY_OF_MONTH);
        DatePickerDialog dpd = new DatePickerDialog(getContext(), (view, y, m, d) -> {
            String s = String.format(Locale.getDefault(), "%04d-%02d-%02d", y, m + 1, d);
            target.setText(s);
        }, year, month, day);
        dpd.show();
    }

    // Load income categories into spinner
    private void loadCategories() {
        SharedPreferences prefs = getActivity().getSharedPreferences("user_prefs", Context.MODE_PRIVATE);
        String email = prefs.getString("logged_in_email", "");
        DatabaseHelper db = new DatabaseHelper(getContext());
        Cursor c = db.getCategories(email, "income");
        List<String> list = new ArrayList<>();
        list.add("Select category...");
        while (c.moveToNext()) {
            list.add(c.getString(1));
        }
        c.close();
        list.add("Add category...");
        final ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item, list);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(adapter);
        spinnerCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            boolean initialized = false;

            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (!initialized) { initialized = true; return; }
                int lastIndex = adapter.getCount() - 1;
                if (position == lastIndex) {
                    // reset selection and open dialog
                    spinnerCategory.setSelection(0);
                    showAddCategoryDialog(email, "income", spinnerCategory);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {

            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        loadCategories();
        loadIncome();
    }

    // Show dialog to add new category
    private void showAddCategoryDialog(String email, String type, Spinner spinner) {
        final EditText input = new EditText(getContext());
        input.setHint("Category name");
        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(getContext());
        builder.setTitle("Add category");
        builder.setView(input);
        builder.setPositiveButton("Add", (dialog, which) -> {
            String name = input.getText().toString().trim();
            if (name.isEmpty()) {
                Toast.makeText(getContext(), "Name required", Toast.LENGTH_SHORT).show();
                return;
            }
            DatabaseHelper db = new DatabaseHelper(getContext());
            // Check for duplicates
            if (db.categoryExists(email, name, type)) {
                Toast.makeText(getContext(), "Category already exists", Toast.LENGTH_SHORT).show();
                return;
            }
            long id = db.insertCategory(email, name, type);
            if (id != -1) {
                Toast.makeText(getContext(), "Category added", Toast.LENGTH_SHORT).show();
                loadCategories();
                // select newly added
                for (int i = 0; i < spinnerCategory.getAdapter().getCount(); i++) {
                    if (spinnerCategory.getAdapter().getItem(i).toString().equals(name)) {
                        spinnerCategory.setSelection(i);
                        break;
                    }
                }
            } else {
                Toast.makeText(getContext(), "Failed to add", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> {
            // no-op
        });
        builder.show();
    }

    // Check budget limits after adding income
    private void checkBudgetAfterTransaction(String userEmail, String category, String date) {
        // parse month/year from yyyy-MM-dd
        try {
            String[] parts = date.split("-");
            if (parts.length < 2) return;
            int year = Integer.parseInt(parts[0]);
            int month = Integer.parseInt(parts[1]);

            Cursor bc = dbHelper.getActiveBudgetForCategoryMonth(userEmail, category, month, year);
            if (bc.moveToFirst()) {
                double limit = bc.getDouble(1);
                bc.close();
                double spent = dbHelper.getSpentForCategoryMonth(userEmail, category, month, year);
                double pct = (limit > 0) ? (spent / limit) : 0;
                if (pct >= 1.0) {
                    new androidx.appcompat.app.AlertDialog.Builder(getContext())
                            .setTitle("Budget Exceeded")
                            .setMessage(String.format("You've exceeded the budget for %s (%.2f/%.2f)", category, spent, limit))
                            .setPositiveButton("OK", null)
                            .show();
                } else if (pct >= 0.5) {
                    Snackbar.make(requireView(), String.format("Budget for %s reached %.0f%%", category, pct * 100), Snackbar.LENGTH_LONG).show();
                }
            } else {
                bc.close();
            }
        } catch (Exception e) {
            // ignore parse errors
        }
    }
}
