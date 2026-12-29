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

public class TreatmentsAdapter extends ArrayAdapter<Treatment> {

    private final SimpleDateFormat df = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());

    public TreatmentsAdapter(@NonNull Context context, @NonNull List<Treatment> items) {
        super(context, 0, items);
    }

    @NonNull
    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent) {

        if (convertView == null) {
            convertView = LayoutInflater.from(getContext())
                    .inflate(R.layout.item_treatment, parent, false);
        }

        Treatment t = getItem(position);
        if (t == null) return convertView;

        TextView tvTitle = convertView.findViewById(R.id.tvTreatmentTitle);
        TextView tvDate  = convertView.findViewById(R.id.tvTreatmentDate);
        TextView tvPrice = convertView.findViewById(R.id.tvTreatmentPrice);

        tvTitle.setText(t.title != null ? t.title : "");

        tvDate.setText(t.dateMillis > 0 ? df.format(t.dateMillis) : "-");

        if (t.price > 0) {
            tvPrice.setText(((int) t.price) + " ₪");
        } else {
            tvPrice.setText("-");
        }

        return convertView;
    }
}
