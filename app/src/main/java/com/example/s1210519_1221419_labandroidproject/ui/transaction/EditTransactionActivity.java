package com.example.s1210519_labandroidproject.ui.transaction;

import androidx.appcompat.app.AppCompatActivity;

import android.app.DatePickerDialog;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import com.example.s1210519_labandroidproject.R;
import com.example.s1210519_labandroidproject.database.DatabaseHelper;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import com.google.android.material.snackbar.Snackbar;

public class EditTransactionActivity extends AppCompatActivity {

    private EditText etAmountEdit, etDateEdit, etDescriptionEdit;
    private Spinner spinnerCategoryEdit;
    private Button btnPickDateEdit, btnSaveEdit, btnDeleteEdit, btnCancelEdit;
    private DatabaseHelper db;
    private String type;
    private int recordId;
    private SharedPreferences prefs;
    private String email;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Set up the edit transaction activity layout
        setContentView(R.layout.activity_edit_transaction);

        etAmountEdit = findViewById(R.id.etAmountEdit);
        spinnerCategoryEdit = findViewById(R.id.spinnerCategoryEdit);
        etDateEdit = findViewById(R.id.etDateEdit);
        etDescriptionEdit = findViewById(R.id.etDescriptionEdit);
        btnPickDateEdit = findViewById(R.id.btnPickDateEdit);
        btnSaveEdit = findViewById(R.id.btnSaveEdit);
        btnDeleteEdit = findViewById(R.id.btnDeleteEdit);
        btnCancelEdit = findViewById(R.id.btnCancelEdit);

        db = new DatabaseHelper(this);
        prefs = getSharedPreferences("user_prefs", MODE_PRIVATE);
        email = prefs.getString("logged_in_email", "");

        // Get transaction details from intent
        type = getIntent().getStringExtra("type");
        recordId = getIntent().getIntExtra("id", -1);

        loadCategories();

        if (recordId != -1) {
            loadRecord();
        }

        View.OnClickListener openDatePicker = v -> showDatePicker();
        btnPickDateEdit.setOnClickListener(openDatePicker);
        etDateEdit.setOnClickListener(openDatePicker);

        btnSaveEdit.setOnClickListener(v -> save());
        btnDeleteEdit.setOnClickListener(v -> confirmDelete());
        btnCancelEdit.setOnClickListener(v -> finish());
    }

    private void loadCategories() {
        Cursor c = db.getCategories(email, type);
        List<String> list = new ArrayList<>();
        list.add("Select category...");
        while (c.moveToNext()) {
            list.add(c.getString(1));
        }
        c.close();
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, list);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategoryEdit.setAdapter(adapter);
    }

    private void loadRecord() {
        Cursor c;
        if ("income".equals(type)) {
            c = db.getReadableDatabase().rawQuery("SELECT amount, category, date, description FROM income WHERE id=?", new String[]{String.valueOf(recordId)});
        } else {
            c = db.getReadableDatabase().rawQuery("SELECT amount, category, date, description FROM expense WHERE id=?", new String[]{String.valueOf(recordId)});
        }
        if (c.moveToFirst()) {
            etAmountEdit.setText(String.valueOf(c.getDouble(0)));
            String category = c.getString(1);
            etDateEdit.setText(c.getString(2));
            etDescriptionEdit.setText(c.getString(3));

            // set spinner selection
            for (int i = 0; i < spinnerCategoryEdit.getAdapter().getCount(); i++) {
                if (spinnerCategoryEdit.getAdapter().getItem(i).toString().equals(category)) {
                    spinnerCategoryEdit.setSelection(i);
                    break;
                }
            }
        }
        c.close();
    }

    private void save() {
        String amountStr = etAmountEdit.getText().toString().trim();
        String date = etDateEdit.getText().toString().trim();
        String description = etDescriptionEdit.getText().toString().trim();

        if (amountStr.isEmpty()) {
            Toast.makeText(this, "Amount required", Toast.LENGTH_SHORT).show();
            etAmountEdit.requestFocus();
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountStr);
        } catch (Exception e) {
            Toast.makeText(this, "Invalid amount", Toast.LENGTH_SHORT).show();
            etAmountEdit.requestFocus();
            return;
        }

        if (amount <= 0) {
            Toast.makeText(this, "Amount must be greater than zero", Toast.LENGTH_SHORT).show();
            etAmountEdit.requestFocus();
            return;
        }

        if (spinnerCategoryEdit.getSelectedItemPosition() <= 0) {
            Toast.makeText(this, "Please select a category", Toast.LENGTH_SHORT).show();
            return;
        }
        String category = spinnerCategoryEdit.getSelectedItem().toString();

        if (date.isEmpty()) {
            Toast.makeText(this, "Please pick a date", Toast.LENGTH_SHORT).show();
            return;
        }

        // Validate date format yyyy-MM-dd
        if (!date.matches("\\d{4}-\\d{2}-\\d{2}")) {
            Toast.makeText(this, "Date must be in format yyyy-MM-dd", Toast.LENGTH_SHORT).show();
            return;
        }
        // Try parsing to be strict
        try {
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd");
            sdf.setLenient(false);
            sdf.parse(date);
        } catch (Exception e) {
            Toast.makeText(this, "Invalid date", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean ok;
        if ("income".equals(type)) {
            ok = db.updateIncome(recordId, amount, category, date, description);
        } else {
            ok = db.updateExpense(recordId, amount, category, date, description);
        }

        if (ok) {
            Toast.makeText(this, "Updated", Toast.LENGTH_SHORT).show();
            // Check budgets for this updated transaction
            checkBudgetAfterChange(category, date);
            setResult(RESULT_OK);
            finish();
        } else {
            Toast.makeText(this, "Failed to update", Toast.LENGTH_SHORT).show();
        }
    }

    private void confirmDelete() {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Delete")
                .setMessage("Delete this record?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    // fetch record details before delete to allow undo
                    Cursor c;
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
                    if ("income".equals(type)) {
                        c = db.getReadableDatabase().rawQuery("SELECT user_email, amount, category, date, description FROM income WHERE id=?", new String[]{String.valueOf(recordId)});
                    } else {
                        c = db.getReadableDatabase().rawQuery("SELECT user_email, amount, category, date, description FROM expense WHERE id=?", new String[]{String.valueOf(recordId)});
                    }
                    if (c.moveToFirst()) {
                        uEmailArr[0] = c.getString(0);
                        amtArr[0] = c.getDouble(1);
                        catArr[0] = c.getString(2);
                        dateArr[0] = c.getString(3);
                        descArr[0] = c.getString(4);
                    }
                    c.close();

                    boolean ok;
                    if ("income".equals(type)) {
                        ok = db.deleteIncome(recordId);
                    } else {
                        ok = db.deleteExpense(recordId);
                    }

                    if (ok) {
                        // show snackbar allowing undo. If user doesn't undo, finish when snackbar dismissed
                        final boolean[] undone = {false};
                        Snackbar sb = Snackbar.make(findViewById(android.R.id.content), "Record deleted", Snackbar.LENGTH_LONG)
                                .setAction("Undo", v -> {
                                    long newId;
                                    if ("income".equals(type)) {
                                        newId = db.insertIncome(uEmailArr[0], amtArr[0], catArr[0], dateArr[0], descArr[0]);
                                    } else {
                                        newId = db.insertExpense(uEmailArr[0], amtArr[0], catArr[0], dateArr[0], descArr[0]);
                                    }
                                    if (newId != -1) {
                                        undone[0] = true;
                                        recordId = (int) newId;
                                        Toast.makeText(this, "Restored", Toast.LENGTH_SHORT).show();
                                        // reload record into editor
                                        loadRecord();
                                    } else {
                                        Toast.makeText(this, "Failed to restore", Toast.LENGTH_SHORT).show();
                                    }
                                });
                        sb.addCallback(new Snackbar.Callback() {
                            @Override
                            public void onDismissed(Snackbar transientBottomBar, int event) {
                                super.onDismissed(transientBottomBar, event);
                                // if not undone, finish activity
                                if (!undone[0]) {
                                    setResult(RESULT_OK);
                                    finish();
                                }
                            }
                        });
                        sb.show();
                    } else {
                        Toast.makeText(this, "Failed to delete", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void checkBudgetAfterChange(String category, String date) {
        try {
            String[] parts = date.split("-");
            if (parts.length < 2) return;
            int year = Integer.parseInt(parts[0]);
            int month = Integer.parseInt(parts[1]);

            Cursor bc = db.getActiveBudgetForCategoryMonth(email, category, month, year);
            if (bc.moveToFirst()) {
                double limit = bc.getDouble(1);
                bc.close();
                double spent = db.getSpentForCategoryMonth(email, category, month, year);
                double pct = (limit > 0) ? (spent / limit) : 0;
                if (pct >= 1.0) {
                    new androidx.appcompat.app.AlertDialog.Builder(this)
                            .setTitle("Budget Exceeded")
                            .setMessage(String.format("You've exceeded the budget for %s (%.2f/%.2f)", category, spent, limit))
                            .setPositiveButton("OK", null)
                            .show();
                } else if (pct >= 0.5) {
                    Snackbar.make(findViewById(android.R.id.content), String.format("Budget for %s reached %.0f%%", category, pct * 100), Snackbar.LENGTH_LONG).show();
                }
            } else {
                bc.close();
            }
        } catch (Exception e) {
            // ignore parse errors
        }
    }

    private void showDatePicker() {
        String current = etDateEdit.getText().toString();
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
            // ignore
        }
        int year = c.get(Calendar.YEAR);
        int month = c.get(Calendar.MONTH);
        int day = c.get(Calendar.DAY_OF_MONTH);
        DatePickerDialog dpd = new DatePickerDialog(this, (view, y, m, d) -> {
            String s = String.format(Locale.getDefault(), "%04d-%02d-%02d", y, m + 1, d);
            etDateEdit.setText(s);
        }, year, month, day);
        dpd.show();
    }
}