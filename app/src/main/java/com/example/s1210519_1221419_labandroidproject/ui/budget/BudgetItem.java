package com.example.s1210519_labandroidproject.ui.budget;

// Model class for budget items
public class BudgetItem {
    public int id;
    public String category;
    public double limit;
    public int month;
    public int year;
    public int active;
    public double spent;
    public BudgetItem(int id, String category, double limit, int month, int year, int active, double spent) {
        this.id = id;
        this.category = category;
        this.limit = limit;
        this.month = month;
        this.year = year;
        this.active = active;
        this.spent = spent;
    }
    
}