package com.example.lab4_20224926;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.lab4_20224926.databinding.FragmentFutureBinding;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import android.os.Handler;
import android.os.Looper;

public class FutureFragment extends Fragment {

    private FragmentFutureBinding binding;
    private List<HourlyModel> hourlyList = new ArrayList<>();
    private HourlyAdapter adapter;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentFutureBinding.inflate(inflater, container, false);

        binding.recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new HourlyAdapter(hourlyList);
        binding.recyclerView.setAdapter(adapter);

        binding.buttonSearch.setOnClickListener(v -> searchFuture());

        return binding.getRoot();
    }

    private void searchFuture() {
        String idStr = binding.editTextId.getText().toString().trim();
        String dateStr = binding.editTextDate.getText().toString().trim();
        if (idStr.isEmpty() || dateStr.isEmpty()) {
            Toast.makeText(getContext(), "Complete los campos", Toast.LENGTH_SHORT).show();
            return;
        }

        String endpoint;
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
            Date date = sdf.parse(dateStr);
            Date today = new Date();
            long diff = (date.getTime() - today.getTime()) / (1000 * 60 * 60 * 24);
            if (diff > 14 && diff <= 300) {
                endpoint = "future.json";
            } else if (diff < 0 && Math.abs(diff) <= 365) {
                endpoint = "history.json";
            } else {
                Toast.makeText(getContext(), "Fecha fuera de rango (14-300 días futuro o 1-365 días pasado)", Toast.LENGTH_LONG).show();
                return;
            }
        } catch (ParseException e) {
            Toast.makeText(getContext(), "Formato de fecha inválido (YYYY-MM-DD)", Toast.LENGTH_SHORT).show();
            return;
        }

        new Thread(() -> {
            try {
                URL url = new URL("https://api.weatherapi.com/v1/" + endpoint + "?key=5586a0acd5a345e0b4361158250210&q=id:" + idStr + "&dt=" + dateStr);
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
                JSONArray hourArray = jsonObject.getJSONObject("forecast").getJSONArray("forecastday").getJSONObject(0).getJSONArray("hour");
                List<HourlyModel> newHourly = new ArrayList<>();
                for (int i = 0; i < hourArray.length(); i++) {
                    JSONObject hourObj = hourArray.getJSONObject(i);
                    JSONObject condition = hourObj.getJSONObject("condition");
                    newHourly.add(new HourlyModel(
                            hourObj.getString("time"),
                            hourObj.getDouble("temp_c"),
                            condition.getString("text"),
                            hourObj.getInt("humidity"),
                            hourObj.getInt("chance_of_rain")
                    ));
                }

                new Handler(Looper.getMainLooper()).post(() -> {
                    hourlyList.clear();
                    hourlyList.addAll(newHourly);
                    adapter.notifyDataSetChanged();
                });

            } catch (Exception e) {
                e.printStackTrace();
                new Handler(Looper.getMainLooper()).post(() -> Toast.makeText(getContext(), "Error al buscar", Toast.LENGTH_SHORT).show());
            }
        }).start();
    }
}

class HourlyModel {
    private String time;
    private double temp;
    private String condition;
    private int humidity;
    private int chanceOfRain;

    public HourlyModel(String time, double temp, String condition, int humidity, int chanceOfRain) {
        this.time = time;
        this.temp = temp;
        this.condition = condition;
        this.humidity = humidity;
        this.chanceOfRain = chanceOfRain;
    }

    public String getTime() { return time; }
    public double getTemp() { return temp; }
    public String getCondition() { return condition; }
    public int getHumidity() { return humidity; }
    public int getChanceOfRain() { return chanceOfRain; }
}

class HourlyAdapter extends RecyclerView.Adapter<HourlyAdapter.ViewHolder> {

    private List<HourlyModel> hourlyList;

    public HourlyAdapter(List<HourlyModel> hourlyList) {
        this.hourlyList = hourlyList;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_hourly, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        HourlyModel hour = hourlyList.get(position);
        holder.textViewTime.setText("Time: " + hour.getTime());
        holder.textViewTemp.setText("Temp: " + hour.getTemp() + "°C");
        holder.textViewCondition.setText("Condición: " + hour.getCondition());
        holder.textViewHumidity.setText("Humedad: " + hour.getHumidity() + "%");
        holder.textViewRain.setText("Pronóstico de lluvia: " + hour.getChanceOfRain() + "%");
    }

    @Override
    public int getItemCount() {
        return hourlyList.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView textViewTime, textViewTemp, textViewCondition, textViewHumidity, textViewRain;

        public ViewHolder(View itemView) {
            super(itemView);
            textViewTime = itemView.findViewById(R.id.textViewTime);
            textViewTemp = itemView.findViewById(R.id.textViewTemp);
            textViewCondition = itemView.findViewById(R.id.textViewCondition);
            textViewHumidity = itemView.findViewById(R.id.textViewHumidity);
            textViewRain = itemView.findViewById(R.id.textViewRain);
        }
    }
}