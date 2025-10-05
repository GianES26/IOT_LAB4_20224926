package com.example.lab4_20224926;

import android.app.AlertDialog;
import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.lab4_20224926.databinding.FragmentForecastBinding;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class ForecastFragment extends Fragment implements SensorEventListener {

    private FragmentForecastBinding binding;
    private List<ForecastDayModel> forecastDays = new ArrayList<>();
    private ForecastAdapter adapter;
    private SensorManager sensorManager;
    private Sensor accelerometer;
    private boolean shakeDetected = false;
    private String locationName = "";
    private long lastToastTime = 0;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentForecastBinding.inflate(inflater, container, false);

        binding.recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new ForecastAdapter(forecastDays);
        binding.recyclerView.setAdapter(adapter);

        sensorManager = (SensorManager) getActivity().getSystemService(Context.SENSOR_SERVICE);
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);

        Bundle bundle = getArguments();
        if (bundle != null) {
            int locationId = bundle.getInt("locationId", -1);
            if (locationId != -1) {
                binding.editTextId.setText(String.valueOf(locationId));
                locationName = bundle.getString("locationName", "");
                binding.textViewLocationName.setText("Locación: " + locationName);
            }
        }

        binding.buttonSearch.setOnClickListener(v -> searchForecast());

        return binding.getRoot();
    }

    @Override
    public void onResume() {
        // Indica al usuario que el escaneo del acelerómetro es cada segundo
        TextView infoText = new TextView(getContext());
        infoText.setText("El escaneo del acelerómetro se realiza cada 1 segundo. No te impacientes si no ves cambios inmediatos.");
        infoText.setTextSize(14);
        infoText.setPadding(0, 0, 0, 8);
        ((LinearLayout) binding.getRoot()).addView(infoText, 0);
        super.onResume();
        sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_NORMAL);
    }

    @Override
    public void onPause() {
        super.onPause();
        sensorManager.unregisterListener(this);
    }

    private void searchForecast() {
        String idStr = binding.editTextId.getText().toString().trim();
        String daysStr = binding.editTextDays.getText().toString().trim();
        if (idStr.isEmpty() || daysStr.isEmpty()) {
            Toast.makeText(getContext(), "Complete los campos", Toast.LENGTH_SHORT).show();
            return;
        }
        int id;
        int days;
        try {
            id = Integer.parseInt(idStr);
            days = Integer.parseInt(daysStr);
        } catch (NumberFormatException e) {
            Toast.makeText(getContext(), "Ingrese números válidos", Toast.LENGTH_SHORT).show();
            return;
        }
        if (days > 14 || days < 1) {
            Toast.makeText(getContext(), "Días entre 1 y 14", Toast.LENGTH_SHORT).show();
            return;
        }

        new Thread(() -> {
            try {
                URL url = new URL("https://api.weatherapi.com/v1/forecast.json?key=5586a0acd5a345e0b4361158250210&q=id:" + id + "&days=" + days);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");

                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line);
                }
                br.close();

                JSONObject jsonObject = new JSONObject(sb.toString());
                if (locationName.isEmpty()) {
                    JSONObject locationObj = jsonObject.getJSONObject("location");
                    locationName = locationObj.getString("name") + ", " + locationObj.getString("region") + ", " + locationObj.getString("country");
                }
                JSONArray forecastDayArray = jsonObject.getJSONObject("forecast").getJSONArray("forecastday");
                List<ForecastDayModel> newForecast = new ArrayList<>();
                for (int i = 0; i < forecastDayArray.length(); i++) {
                    JSONObject dayObj = forecastDayArray.getJSONObject(i).getJSONObject("day");
                    JSONObject condition = dayObj.getJSONObject("condition");
                    newForecast.add(new ForecastDayModel(
                            forecastDayArray.getJSONObject(i).getString("date"),
                            dayObj.getDouble("maxtemp_c"),
                            dayObj.getDouble("mintemp_c"),
                            condition.getString("text"),
                            dayObj.getDouble("avgtemp_c")
                    ));
                }

                new Handler(Looper.getMainLooper()).post(() -> {
                    forecastDays.clear();
                    forecastDays.addAll(newForecast);
                    adapter.notifyDataSetChanged();
                    binding.textViewLocationName.setText("Locación: " + locationName);
                });

            } catch (Exception e) {
                e.printStackTrace();
                new Handler(Looper.getMainLooper()).post(() -> Toast.makeText(getContext(), "Error al buscar pronóstico", Toast.LENGTH_SHORT).show());
            }
        }).start();
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() != Sensor.TYPE_ACCELEROMETER) return;
        float x = event.values[0];
        float y = event.values[1];
        float z = event.values[2];
        float acceleration = (float) Math.sqrt(x * x + y * y + z * z) - SensorManager.GRAVITY_EARTH;
        long currentTime = System.currentTimeMillis();
        if (currentTime - lastToastTime > 1000) { // 1 segundo
            Toast.makeText(getContext(), "Acelerómetro: " + acceleration, Toast.LENGTH_SHORT).show();
            lastToastTime = currentTime;
        }
        if (acceleration > 2) {
            if (!shakeDetected) {
                shakeDetected = true;
                showUndoDialog();
            }
        } else {
            shakeDetected = false;
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    private void showUndoDialog() {
        new AlertDialog.Builder(getContext())
                .setTitle("Agitación detectada")
                .setMessage("¿Desea deshacer la última acción (limpiar lista)?")
                .setPositiveButton("Sí", (dialog, which) -> {
                    forecastDays.clear();
                    adapter.notifyDataSetChanged();
                })
                .setNegativeButton("No", null)
                .show();
    }
}

class ForecastDayModel {
    private String date;
    private double maxTemp;
    private double minTemp;
    private String condition;
    private double avgTemp;

    public ForecastDayModel(String date, double maxTemp, double minTemp, String condition, double avgTemp) {
        this.date = date;
        this.maxTemp = maxTemp;
        this.minTemp = minTemp;
        this.condition = condition;
        this.avgTemp = avgTemp;
    }

    public String getDate() { return date; }
    public double getMaxTemp() { return maxTemp; }
    public double getMinTemp() { return minTemp; }
    public String getCondition() { return condition; }
    public double getAvgTemp() { return avgTemp; }
}

class ForecastAdapter extends RecyclerView.Adapter<ForecastAdapter.ViewHolder> {

    private List<ForecastDayModel> forecastDays;

    public ForecastAdapter(List<ForecastDayModel> forecastDays) {
        this.forecastDays = forecastDays;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_forecast, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        ForecastDayModel day = forecastDays.get(position);
        holder.textViewDate.setText("Fecha: " + day.getDate());
        holder.textViewMaxTemp.setText("Temp Máx: " + day.getMaxTemp() + "°C");
        holder.textViewMinTemp.setText("Temp Mín: " + day.getMinTemp() + "°C");
        holder.textViewAvgTemp.setText("Temp Prom: " + day.getAvgTemp() + "°C");
        holder.textViewCondition.setText("Condición: " + day.getCondition());
    }

    @Override
    public int getItemCount() {
        return forecastDays.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView textViewDate, textViewMaxTemp, textViewMinTemp, textViewAvgTemp, textViewCondition;

        public ViewHolder(View itemView) {
            super(itemView);
            textViewDate = itemView.findViewById(R.id.textViewDate);
            textViewMaxTemp = itemView.findViewById(R.id.textViewMaxTemp);
            textViewMinTemp = itemView.findViewById(R.id.textViewMinTemp);
            textViewAvgTemp = itemView.findViewById(R.id.textViewAvgTemp);
            textViewCondition = itemView.findViewById(R.id.textViewCondition);
        }
    }
}