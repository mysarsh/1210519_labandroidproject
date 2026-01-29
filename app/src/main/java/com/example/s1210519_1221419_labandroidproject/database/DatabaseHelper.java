package com.example.s1210519_labandroidproject.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "financeApp.db";
    private static final int DB_VERSION = 6;

    // USERS TABLE
    public static final String TABLE_USERS = "users";

    // INCOME TABLE
    public static final String TABLE_INCOME = "income";
    // EXPENSE TABLE
    public static final String TABLE_EXPENSE = "expense";
    // CATEGORIES TABLE
    public static final String TABLE_CATEGORIES = "categories";

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Create all necessary tables for the finance app
        // Users table
        db.execSQL(
                "CREATE TABLE " + TABLE_USERS + " (" +
                        "email TEXT PRIMARY KEY, " +
                        "first_name TEXT, " +
                        "last_name TEXT, " +
                        "password TEXT)"
        );

        // Income table
        db.execSQL(
                "CREATE TABLE " + TABLE_INCOME + " (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "user_email TEXT, " +
                        "amount REAL, " +
                        "category TEXT, " +
                        "date TEXT, " +
                        "description TEXT)"
        );

        // expenses table
        db.execSQL(
                "CREATE TABLE " + TABLE_EXPENSE + " (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "user_email TEXT, " +
                        "amount REAL, " +
                        "category TEXT, " +
                        "date TEXT, " +
                        "description TEXT)"
        );

        // categories table
        db.execSQL(
                "CREATE TABLE " + TABLE_CATEGORIES + " (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "user_email TEXT, " +
                        "name TEXT, " +
                        "type TEXT)"
        );

        // budgets table
        db.execSQL(
                "CREATE TABLE budgets (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "user_email TEXT, " +
                        "category TEXT, " +
                        "limit_amount REAL, " +
                        "month INTEGER, " +
                        "year INTEGER, " +
                        "active INTEGER DEFAULT 1)"
        );
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Drop old tables and recreate them on database upgrade
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_INCOME);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_EXPENSE);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_CATEGORIES);
        db.execSQL("DROP TABLE IF EXISTS budgets");
        onCreate(db);
    }

    // Insert user

    public boolean insertUser(String email, String firstName, String lastName, String password) {
        // Insert new user into database
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("email", email);
        cv.put("first_name", firstName); // key must match CREATE TABLE
        cv.put("last_name", lastName);   // key must match CREATE TABLE
        cv.put("password", password);
        long result = db.insert("users", null, cv);
        return result != -1;
    } 


    // Check login credentials
    public boolean checkUser(String email, String password) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery(
                "SELECT * FROM users WHERE email=? AND password=?",
                new String[]{email, password});
        boolean exists = cursor.getCount() > 0;
        cursor.close();
        return exists;
    }

    public double getTotalIncome(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT IFNULL(SUM(amount),0) FROM income WHERE user_email=?",
                new String[]{email}
        );
        c.moveToFirst();
        double total = c.getDouble(0);
        c.close();
        return total;
    }

    public double getTotalExpense(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT IFNULL(SUM(amount),0) FROM expense WHERE user_email=?",
                new String[]{email}
        );
        c.moveToFirst();
        double total = c.getDouble(0);
        c.close();
        return total;
    }

    public double getTotalIncomePeriod(String email, String period) {
        SQLiteDatabase db = this.getReadableDatabase();
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd");
        java.util.Calendar cal = java.util.Calendar.getInstance();
        String endDate = sdf.format(cal.getTime());
        String startDate;
        if ("Daily".equalsIgnoreCase(period)) {
            startDate = endDate;
        } else if ("Weekly".equalsIgnoreCase(period)) {
            cal.add(java.util.Calendar.DAY_OF_YEAR, -6);
            startDate = sdf.format(cal.getTime());
        } else {
            cal.set(java.util.Calendar.DAY_OF_MONTH, 1);
            startDate = sdf.format(cal.getTime());
        }
        Cursor c = db.rawQuery(
                "SELECT IFNULL(SUM(amount),0) FROM income WHERE user_email=? AND date BETWEEN ? AND ?",
                new String[]{email, startDate, endDate}
        );
        c.moveToFirst();
        double total = c.getDouble(0);
        c.close();
        return total;
    }

    public double getTotalExpensePeriod(String email, String period) {
        SQLiteDatabase db = this.getReadableDatabase();
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd");
        java.util.Calendar cal = java.util.Calendar.getInstance();
        String endDate = sdf.format(cal.getTime());
        String startDate;
        if ("Daily".equalsIgnoreCase(period)) {
            startDate = endDate;
        } else if ("Weekly".equalsIgnoreCase(period)) {
            cal.add(java.util.Calendar.DAY_OF_YEAR, -6);
            startDate = sdf.format(cal.getTime());
        } else {
            cal.set(java.util.Calendar.DAY_OF_MONTH, 1);
            startDate = sdf.format(cal.getTime());
        }
        Cursor c = db.rawQuery(
                "SELECT IFNULL(SUM(amount),0) FROM expense WHERE user_email=? AND date BETWEEN ? AND ?",
                new String[]{email, startDate, endDate}
        );
        c.moveToFirst();
        double total = c.getDouble(0);
        c.close();
        return total;
    }

    // Get category-wise expense data for period
    public Cursor getCategoryExpensesPeriod(String email, String period) {
        SQLiteDatabase db = this.getReadableDatabase();
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd");
        java.util.Calendar cal = java.util.Calendar.getInstance();
        String endDate = sdf.format(cal.getTime());
        String startDate;
        if ("Daily".equalsIgnoreCase(period)) {
            startDate = endDate;
        } else if ("Weekly".equalsIgnoreCase(period)) {
            cal.add(java.util.Calendar.DAY_OF_YEAR, -6);
            startDate = sdf.format(cal.getTime());
        } else {
            cal.set(java.util.Calendar.DAY_OF_MONTH, 1);
            startDate = sdf.format(cal.getTime());
        }
        return db.rawQuery(
                "SELECT category, IFNULL(SUM(amount),0) as total FROM expense WHERE user_email=? AND date BETWEEN ? AND ? GROUP BY category ORDER BY total DESC",
                new String[]{email, startDate, endDate}
        );
    }

    // Categories CRUD
    public long insertCategory(String userEmail, String name, String type) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("user_email", userEmail);
        cv.put("name", name);
        cv.put("type", type);
        return db.insert(TABLE_CATEGORIES, null, cv);
    }

    public boolean deleteCategory(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        int res = db.delete(TABLE_CATEGORIES, "id=?", new String[]{String.valueOf(id)});
        return res > 0;
    }

    public Cursor getCategories(String userEmail, String type) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery(
                "SELECT id, name FROM " + TABLE_CATEGORIES + " WHERE user_email=? AND type=?",
                new String[]{userEmail, type});
    }

    // Check if category already exists (case-insensitive)
    public boolean categoryExists(String userEmail, String name, String type) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT id FROM " + TABLE_CATEGORIES + " WHERE user_email=? AND LOWER(name)=LOWER(?) AND type=?",
                new String[]{userEmail, name, type});
        boolean exists = c.getCount() > 0;
        c.close();
        return exists;
    }

    // Get user profile info
    public Cursor getUserProfile(String email) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery(
                "SELECT first_name, last_name, email, password FROM users WHERE email=?",
                new String[]{email});
    }

    // Update user profile (first name, last name)
    public boolean updateUserProfile(String email, String firstName, String lastName) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("first_name", firstName);
        cv.put("last_name", lastName);
        int rows = db.update("users", cv, "email=?", new String[]{email});
        return rows > 0;
    }

    // Change user password
    public boolean changePassword(String email, String oldPassword, String newPassword) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor c = db.rawQuery(
                "SELECT password FROM users WHERE email=?",
                new String[]{email});
        if (c.getCount() == 0) {
            c.close();
            return false;
        }
        c.moveToFirst();
        String storedPassword = c.getString(0);
        c.close();

        if (!storedPassword.equals(oldPassword)) {
            return false; // Old password doesn't match
        }

        // Update with new password
        ContentValues cv = new ContentValues();
        cv.put("password", newPassword);
        db = this.getWritableDatabase();
        int rows = db.update("users", cv, "email=?", new String[]{email});
        return rows > 0;
    }

    // Update income record
    public boolean updateIncome(int id, double amount, String category, String date, String description) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("amount", amount);
        cv.put("category", category);
        cv.put("date", date);
        cv.put("description", description);
        int rows = db.update(TABLE_INCOME, cv, "id=?", new String[]{String.valueOf(id)});
        return rows > 0;
    }

    // Delete income record
    public boolean deleteIncome(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        int rows = db.delete(TABLE_INCOME, "id=?", new String[]{String.valueOf(id)});
        return rows > 0;
    }

    // Update expense record
    public boolean updateExpense(int id, double amount, String category, String date, String description) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("amount", amount);
        cv.put("category", category);
        cv.put("date", date);
        cv.put("description", description);
        int rows = db.update(TABLE_EXPENSE, cv, "id=?", new String[]{String.valueOf(id)});
        return rows > 0;
    }

    // Delete expense record
    public boolean deleteExpense(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        int rows = db.delete(TABLE_EXPENSE, "id=?", new String[]{String.valueOf(id)});
        return rows > 0;
    }

    // Insert income record (used for undo)
    public long insertIncome(String userEmail, double amount, String category, String date, String description) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("user_email", userEmail);
        cv.put("amount", amount);
        cv.put("category", category);
        cv.put("date", date);
        cv.put("description", description);
        return db.insert(TABLE_INCOME, null, cv);
    }

    // Insert expense record (used for undo)
    public long insertExpense(String userEmail, double amount, String category, String date, String description) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("user_email", userEmail);
        cv.put("amount", amount);
        cv.put("category", category);
        cv.put("date", date);
        cv.put("description", description);
        return db.insert(TABLE_EXPENSE, null, cv);
    }

    // Budgets CRUD
    public long insertBudget(String userEmail, String category, double limitAmount, int month, int year, int active) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("user_email", userEmail);
        cv.put("category", category);
        cv.put("limit_amount", limitAmount);
        cv.put("month", month);
        cv.put("year", year);
        cv.put("active", active);
        return db.insert("budgets", null, cv);
    }

    public boolean updateBudget(int id, String category, double limitAmount, int month, int year, int active) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("category", category);
        cv.put("limit_amount", limitAmount);
        cv.put("month", month);
        cv.put("year", year);
        cv.put("active", active);
        int rows = db.update("budgets", cv, "id=?", new String[]{String.valueOf(id)});
        return rows > 0;
    }

    public boolean deleteBudget(int id) {
        SQLiteDatabase db = this.getWritableDatabase();
        int rows = db.delete("budgets", "id=?", new String[]{String.valueOf(id)});
        return rows > 0;
    }

    public Cursor getBudgetsForUser(String userEmail) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT id, category, limit_amount, month, year, active FROM budgets WHERE user_email=?", new String[]{userEmail});
    }

    public Cursor getBudgetById(int id) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT id, user_email, category, limit_amount, month, year, active FROM budgets WHERE id=?", new String[]{String.valueOf(id)});
    }

    public double getSpentForCategoryMonth(String userEmail, String category, int month, int year) {
        SQLiteDatabase db = this.getReadableDatabase();
        String likeMonth = String.format("%04d-%02d-%%", year, month);
        Cursor c = db.rawQuery("SELECT IFNULL(SUM(amount),0) FROM expense WHERE user_email=? AND category=? AND date LIKE ?", new String[]{userEmail, category, likeMonth});
        c.moveToFirst();
        double spent = c.getDouble(0);
        c.close();
        return spent;
    }

    // Get active budget for a given user/category/month/year
    public Cursor getActiveBudgetForCategoryMonth(String userEmail, String category, int month, int year) {
        SQLiteDatabase db = this.getReadableDatabase();
        return db.rawQuery("SELECT id, limit_amount FROM budgets WHERE user_email=? AND category=? AND month=? AND year=? AND active=1",
                new String[]{userEmail, category, String.valueOf(month), String.valueOf(year)});
    }
} 
