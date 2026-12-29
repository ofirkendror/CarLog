package com.example.carlog;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class ExpensesAdapter extends ArrayAdapter<Expense> {

    private final SimpleDateFormat df = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());

    public ExpensesAdapter(@NonNull Context context, @NonNull List<Expense> items) {
        super(context, 0, items);
    }

    @NonNull
    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent) {

        if (convertView == null) {
            convertView = LayoutInflater.from(getContext())
                    .inflate(R.layout.item_expense, parent, false);
        }

        Expense e = getItem(position);
        if (e == null) return convertView;

        TextView tvTitle = convertView.findViewById(R.id.tvExpenseTitle);
        TextView tvDate  = convertView.findViewById(R.id.tvExpenseDate);
        TextView tvPrice = convertView.findViewById(R.id.tvExpensePrice);

        tvTitle.setText(e.title != null ? e.title : "");
        tvDate.setText(e.dateMillis > 0 ? df.format(e.dateMillis) : "-");

        if (e.price > 0) {
            tvPrice.setText(((int)e.price) + " ₪");
        } else {
            tvPrice.setText("-");
        }

        return convertView;
    }
}
