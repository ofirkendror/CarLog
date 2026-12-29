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

public class FuelingsAdapter extends ArrayAdapter<Fueling> {

    private final SimpleDateFormat df = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());

    public FuelingsAdapter(@NonNull Context context, @NonNull List<Fueling> items) {
        super(context, 0, items);
    }

    @NonNull
    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent) {

        if (convertView == null) {
            convertView = LayoutInflater.from(getContext())
                    .inflate(R.layout.item_fueling, parent, false);
        }

        Fueling f = getItem(position);
        if (f == null) return convertView;

        TextView tvTitle = convertView.findViewById(R.id.tvFuelTitle);
        TextView tvDate  = convertView.findViewById(R.id.tvFuelDate);
        TextView tvPrice = convertView.findViewById(R.id.tvFuelPrice);


        String litersTxt = f.liters > 0 ? trim1(f.liters) + " ל׳" : "-";
        String kmTxt = f.odometer > 0 ? f.odometer + " ק״מ" : "-";
        tvTitle.setText(litersTxt + " • " + kmTxt);

        tvDate.setText(f.dateMillis > 0 ? df.format(f.dateMillis) : "-");

        tvPrice.setText(f.price > 0 ? ("₪" + trim1(f.price)) : "-");

        return convertView;
    }

    private String trim1(double x) {
        if (Math.abs(x - Math.round(x)) < 0.0001) return String.valueOf((int)Math.round(x));
        return String.format(Locale.getDefault(), "%.1f", x);
    }
}
