package com.example.s1210519_labandroidproject.ui.budget;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.s1210519_labandroidproject.R;

import java.util.List;

public class BudgetAdapter extends RecyclerView.Adapter<BudgetAdapter.VH> {

    private List<BudgetItem> items;
    private BudgetFragment parent;

    public BudgetAdapter(List<BudgetItem> items, BudgetFragment parent) {
        this.items = items;
        this.parent = parent;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_budget, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        // Bind budget item data to the view holder
        BudgetItem it = items.get(position);
        holder.tvTitle.setText(it.category + " - " + String.format("%02d/%04d", it.month, it.year));
        holder.tvAmount.setText(String.format("%.2f", it.limit));
        int progress = 0;
        if (it.limit > 0) progress = (int) Math.min(100, (it.spent / it.limit) * 100);
        holder.pb.setProgress(progress);
        
        // Change progress bar color based on status
        if (progress >= 100) {
            // Red when budget is filled or exceeded
            holder.pb.setProgressTintList(ContextCompat.getColorStateList(holder.itemView.getContext(), R.color.expense_red));
        } else {
            // Green when budget is not filled
            holder.pb.setProgressTintList(ContextCompat.getColorStateList(holder.itemView.getContext(), R.color.income_green));
        }
        
        holder.tvProgress.setText(String.format("%.2f / %.2f", it.spent, it.limit));

        holder.itemView.setOnClickListener(v -> parent.editBudget(it));
        holder.itemView.setOnLongClickListener(v -> {
            parent.deleteBudgetWithUndo(it);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvTitle, tvAmount, tvProgress;
        ProgressBar pb;

        public VH(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvBudgetTitle);
            tvAmount = itemView.findViewById(R.id.tvBudgetAmount);
            tvProgress = itemView.findViewById(R.id.tvBudgetProgress);
            pb = itemView.findViewById(R.id.pbBudget);
        }
    }
}
