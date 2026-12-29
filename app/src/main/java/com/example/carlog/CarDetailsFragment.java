package com.example.carlog;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.carlog.api.VehicleApiService;
import com.example.carlog.api.VehicleCallback;
import com.example.carlog.api.VehicleInfo;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

public class CarDetailsFragment extends Fragment {

    private static final String ARG_PLATE = "plate";

    private LinearLayout layoutLoading;
    private MaterialCardView cardDetails, cardError;
    private TextView tvError;
    private MaterialButton btnRetry;

    private TextView tvManufacturer, tvModel, tvCommercialName, tvYear, tvColor,
            tvFuel, tvOwnership, tvEngine, tvLastTest, tvExpiry;

    public static CarDetailsFragment newInstance(String plate) {
        CarDetailsFragment f = new CarDetailsFragment();
        Bundle b = new Bundle();
        b.putString(ARG_PLATE, plate);
        f.setArguments(b);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_car_details, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        layoutLoading = view.findViewById(R.id.layoutLoading);
        cardDetails = view.findViewById(R.id.cardDetails);
        cardError = view.findViewById(R.id.cardError);
        tvError = view.findViewById(R.id.tvError);
        btnRetry = view.findViewById(R.id.btnRetry);

        tvManufacturer = view.findViewById(R.id.tvManufacturer);
        tvModel = view.findViewById(R.id.tvModel);
        tvCommercialName = view.findViewById(R.id.tvCommercialName);
        tvYear = view.findViewById(R.id.tvYear);
        tvColor = view.findViewById(R.id.tvColor);
        tvFuel = view.findViewById(R.id.tvFuel);
        tvOwnership = view.findViewById(R.id.tvOwnership);
        tvEngine = view.findViewById(R.id.tvEngine);
        tvLastTest = view.findViewById(R.id.tvLastTest);
        tvExpiry = view.findViewById(R.id.tvExpiry);

        btnRetry.setOnClickListener(v -> load());

        load();
    }

    private void load() {
        String plate = getArguments() != null ? getArguments().getString(ARG_PLATE) : null;
        if (plate == null || plate.trim().isEmpty()) {
            showError("מספר רישוי לא תקין");
            return;
        }

        showLoading();

        VehicleApiService.getInstance()
                .fetchVehicleByNumber(plate, new VehicleCallback() {
                    @Override
                    public void onSuccess(VehicleInfo vehicle) {
                        if (!isAdded()) return;
                        requireActivity().runOnUiThread(() -> showData(vehicle));
                    }

                    @Override
                    public void onError(String errorMessage) {
                        if (!isAdded()) return;
                        requireActivity().runOnUiThread(() -> showError(errorMessage));
                    }
                });
    }

    private void showLoading() {
        layoutLoading.setVisibility(View.VISIBLE);
        cardDetails.setVisibility(View.GONE);
        cardError.setVisibility(View.GONE);
    }

    private void showError(String msg) {
        layoutLoading.setVisibility(View.GONE);
        cardDetails.setVisibility(View.GONE);
        cardError.setVisibility(View.VISIBLE);
        tvError.setText(msg);
    }

    private void showData(VehicleInfo v) {
        layoutLoading.setVisibility(View.GONE);
        cardError.setVisibility(View.GONE);
        cardDetails.setVisibility(View.VISIBLE);

        tvManufacturer.setText(emptyToDash(v.manufacturer));
        tvModel.setText(emptyToDash(v.model));
        tvCommercialName.setText(emptyToDash(v.commercialName));
        tvYear.setText(v.year > 0 ? String.valueOf(v.year) : "—");
        tvColor.setText(emptyToDash(v.color));
        tvFuel.setText(emptyToDash(v.fuelType));
        tvOwnership.setText(emptyToDash(v.ownership));
        tvEngine.setText(emptyToDash(v.engineModel));
        tvLastTest.setText(emptyToDash(v.lastTestDate));
        tvExpiry.setText(emptyToDash(v.licenseExpiryDate));
    }

    private String emptyToDash(String s) {
        if (s == null) return "—";
        s = s.trim();
        return s.isEmpty() ? "—" : s;
    }
}