package com.example.s1210519_labandroidproject.ui.home;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.fragment.app.Fragment;

import com.example.s1210519_labandroidproject.R;
import com.example.s1210519_labandroidproject.database.DatabaseHelper;
import com.example.s1210519_labandroidproject.databinding.FragmentHomeBinding;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.utils.ColorTemplate;
import com.github.mikephil.charting.formatter.ValueFormatter;

import java.util.ArrayList;
import java.util.List;
public class HomeFragment extends Fragment {

    TextView tvIncome, tvExpense, tvBalance;
    TextView tvBudgetStatus;
    Spinner spinnerPeriod;
    PieChart pieChart;
    BarChart barChart;
    DatabaseHelper db;

    String userEmail;
    String currentPeriod = "Monthly";

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        // Inflate the home fragment layout
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        tvIncome = view.findViewById(R.id.tvIncome);
        tvExpense = view.findViewById(R.id.tvExpense);
        tvBalance = view.findViewById(R.id.tvBalance);
        spinnerPeriod = view.findViewById(R.id.spinnerPeriod);
        pieChart = view.findViewById(R.id.pieChart);
        barChart = view.findViewById(R.id.barChart);
        tvBudgetStatus = view.findViewById(R.id.tvBudgetStatus);

        db = new DatabaseHelper(getContext());

        // Get user email from preferences
        SharedPreferences prefs =
                getActivity().getSharedPreferences("user_prefs", Context.MODE_PRIVATE);
        userEmail = prefs.getString("logged_in_email", "");

        // Load default period from Settings
        SharedPreferences appPrefs = getActivity().getSharedPreferences("app_prefs", Context.MODE_PRIVATE);
        currentPeriod = appPrefs.getString("default_period", "Monthly");

        // Setup period spinner
        ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item,
                new String[]{"Daily", "Weekly", "Monthly"});
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerPeriod.setAdapter(adapter);

        // Set selection to current period
        int pos = currentPeriod.equalsIgnoreCase("Daily") ? 0 : currentPeriod.equalsIgnoreCase("Weekly") ? 1 : 2;
        spinnerPeriod.setSelection(pos);

        // Period change listener
        spinnerPeriod.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view1, int position, long id) {
                currentPeriod = (String) parent.getItemAtPosition(position);
                loadSummary();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        loadSummary();
        return view;
    }

    // Load financial summary for selected period
    private void loadSummary() {
        double income = db.getTotalIncomePeriod(userEmail, currentPeriod);
        double expense = db.getTotalExpensePeriod(userEmail, currentPeriod);
        double balance = income - expense;

        tvIncome.setText(currentPeriod + " Income: " + String.format("%.2f", income));
        tvExpense.setText(currentPeriod + " Expenses: " + String.format("%.2f", expense));
        tvBalance.setText(currentPeriod + " Balance: " + String.format("%.2f", balance));

        // Update charts
        updatePieChart(income, expense);
        updateBarChart();
        
        // Update budget status
        updateBudgetStatus();
    }

    // Update budget status display
    private void updateBudgetStatus() {
        // Get month/year from currentPeriod context (use current month for budgets)
        java.util.Calendar cal = java.util.Calendar.getInstance();
        int month = cal.get(java.util.Calendar.MONTH) + 1;
        int year = cal.get(java.util.Calendar.YEAR);

        Cursor budgetCursor = db.getBudgetsForUser(userEmail);
        StringBuilder budgetText = new StringBuilder();
        int budgetCount = 0;
        int warningCount = 0;
        int criticalCount = 0;

        while (budgetCursor.moveToNext()) {
            int id = budgetCursor.getInt(0);
            String category = budgetCursor.getString(1);
            double limit = budgetCursor.getDouble(2);
            int bMonth = budgetCursor.getInt(3);
            int bYear = budgetCursor.getInt(4);
            int active = budgetCursor.getInt(5);

            if (active == 1 && bMonth == month && bYear == year) {
                budgetCount++;
                double spent = db.getSpentForCategoryMonth(userEmail, category, month, year);
                double percentage = (limit > 0) ? (spent / limit) * 100 : 0;

                if (percentage >= 100) {
                    criticalCount++;
                    budgetText.append("🔴 ").append(category).append(": ").append(String.format("%.0f%%", percentage)).append("\n");
                } else if (percentage >= 50) {
                    warningCount++;
                    budgetText.append("🟡 ").append(category).append(": ").append(String.format("%.0f%%", percentage)).append("\n");
                }
            }
        }
        budgetCursor.close();

        if (budgetCount == 0) {
            tvBudgetStatus.setText("No budgets set for this month");
        } else if (criticalCount > 0 || warningCount > 0) {
            budgetText.insert(0, "Budget Alerts:\n");
            tvBudgetStatus.setText(budgetText.toString());
        } else {
            tvBudgetStatus.setText("All budgets on track ✓");
        }
    }

    // Update pie chart with income and expense data
    private void updatePieChart(double income, double expense) {
        List<PieEntry> entries = new ArrayList<>();
        if (income > 0) entries.add(new PieEntry((float) income, "Income"));
        if (expense > 0) entries.add(new PieEntry((float) expense, "Expenses"));

        if (entries.isEmpty()) {
            entries.add(new PieEntry(1, "No Data"));
        }

        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setColors(ColorTemplate.MATERIAL_COLORS);
        dataSet.setValueTextSize(12f);

        PieData data = new PieData(dataSet);
        pieChart.setData(data);
        pieChart.setUsePercentValues(true);
        pieChart.getDescription().setEnabled(false);
        pieChart.getLegend().setEnabled(true);
        pieChart.invalidate();
    }

    // Update bar chart with category expenses
    private void updateBarChart() {
        Cursor c = db.getCategoryExpensesPeriod(userEmail, currentPeriod);
        List<BarEntry> entries = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        int index = 0;

        while (c.moveToNext()) {
            String category = c.getString(0);
            double amount = c.getDouble(1);
            entries.add(new BarEntry(index, (float) amount));
            labels.add(category);
            index++;
        }
        c.close();

        if (entries.isEmpty()) {
            entries.add(new BarEntry(0, 0));
            labels.add("No Data");
        }

        BarDataSet dataSet = new BarDataSet(entries, "Expenses");
        dataSet.setColors(ColorTemplate.MATERIAL_COLORS);
        dataSet.setValueTextSize(10f);

        BarData data = new BarData(dataSet);
        barChart.setData(data);
        barChart.getDescription().setEnabled(false);
        barChart.getLegend().setEnabled(true);
        barChart.getXAxis().setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                int i = (int) value;
                return i < labels.size() ? labels.get(i) : "";
            }
        });
        barChart.invalidate();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadSummary();
    }
}
