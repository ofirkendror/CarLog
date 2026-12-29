package com.example.carlog;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.bumptech.glide.Glide;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CarsAdapter extends ArrayAdapter<Car> {

    // slug → path
    private final Map<String, String> logoCache = new HashMap<>();

    public CarsAdapter(@NonNull Context context, @NonNull List<Car> cars) {
        super(context, 0, cars);
    }

    private static class VH {
        TextView tvCarName;
        TextView tvCarPlate;
        ImageView ivCarIcon;
    }

    @NonNull
    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent) {
        VH vh;

        if (convertView == null) {
            convertView = LayoutInflater.from(getContext())
                    .inflate(R.layout.item_car, parent, false);
            vh = new VH();
            vh.tvCarName = convertView.findViewById(R.id.tvCarName);
            vh.tvCarPlate = convertView.findViewById(R.id.tvCarPlate);
            vh.ivCarIcon = convertView.findViewById(R.id.ivCarIcon);
            convertView.setTag(vh);
        } else {
            vh = (VH) convertView.getTag();
        }

        Car car = getItem(position);
        if (car == null) return convertView;

        vh.tvCarName.setText(car.nickname);
        vh.tvCarPlate.setText(car.licensePlate);
        vh.ivCarIcon.setImageResource(R.drawable.ic_car);

        if (car.manufacturer == null || car.manufacturer.isEmpty()) {
            return convertView;
        }

        File logoFile = CarLogoResolver
                .getLogoFileForManufacturer(getContext(), car.manufacturer);

        if (logoFile != null && logoFile.exists()) {
            Glide.with(vh.ivCarIcon.getContext())
                    .load(logoFile)
                    .placeholder(R.drawable.ic_car)
                    .error(R.drawable.ic_car)
                    .into(vh.ivCarIcon);
        }

        return convertView;
    }
}
