package com.example.lab4_20224926;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.lab4_20224926.databinding.FragmentLocationsBinding;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

import android.os.Handler;
import android.os.Looper;

public class LocationsFragment extends Fragment {

    private FragmentLocationsBinding binding;
    private List<LocationModel> locations = new ArrayList<>();
    private LocationAdapter adapter;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentLocationsBinding.inflate(inflater, container, false);

        binding.recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new LocationAdapter(locations, this::navigateToForecast);
        binding.recyclerView.setAdapter(adapter);

        binding.buttonSearch.setOnClickListener(v -> searchLocations());

        return binding.getRoot();
    }

    private void searchLocations() {
        String query = binding.editTextLocation.getText().toString().trim();
        if (query.isEmpty()) {
            Toast.makeText(getContext(), "Ingrese una locación", Toast.LENGTH_SHORT).show();
            return;
        }

        new Thread(() -> {
            try {
                String encodedQuery = query.replace(" ", "%20");
                URL url = new URL("https://api.weatherapi.com/v1/search.json?key=5586a0acd5a345e0b4361158250210&q=" + encodedQuery);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");

                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line);
                }
                br.close();

                JSONArray jsonArray = new JSONArray(sb.toString());
                List<LocationModel> newLocations = new ArrayList<>();
                for (int i = 0; i < jsonArray.length(); i++) {
                    JSONObject obj = jsonArray.getJSONObject(i);
                    newLocations.add(new LocationModel(
                            obj.getInt("id"),
                            obj.getString("name"),
                            obj.getString("region"),
                            obj.getString("country"),
                            obj.getDouble("lat"),
                            obj.getDouble("lon")
                    ));
                }

                new Handler(Looper.getMainLooper()).post(() -> {
                    locations.clear();
                    locations.addAll(newLocations);
                    adapter.notifyDataSetChanged();
                });

            } catch (Exception e) {
                e.printStackTrace();
                new Handler(Looper.getMainLooper()).post(() -> Toast.makeText(getContext(), "Error al buscar locaciones", Toast.LENGTH_SHORT).show());
            }
        }).start();
    }

    private void navigateToForecast(LocationModel location) {
        Bundle bundle = new Bundle();
        bundle.putInt("locationId", location.getId());
        bundle.putString("locationName", location.getName() + ", " + location.getRegion() + ", " + location.getCountry());
        NavController navController = Navigation.findNavController(getView());
        navController.navigate(R.id.action_locations_to_forecast, bundle);
    }
}

class LocationModel {
    private int id;
    private String name;
    private String region;
    private String country;
    private double lat;
    private double lon;

    public LocationModel(int id, String name, String region, String country, double lat, double lon) {
        this.id = id;
        this.name = name;
        this.region = region;
        this.country = country;
        this.lat = lat;
        this.lon = lon;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getRegion() { return region; }
    public String getCountry() { return country; }
    public double getLat() { return lat; }
    public double getLon() { return lon; }
}

class LocationAdapter extends RecyclerView.Adapter<LocationAdapter.ViewHolder> {

    private List<LocationModel> locations;
    private OnItemClickListener listener;

    interface OnItemClickListener {
        void onItemClick(LocationModel location);
    }

    public LocationAdapter(List<LocationModel> locations, OnItemClickListener listener) {
        this.locations = locations;
        this.listener = listener;
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_location, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {
        LocationModel location = locations.get(position);
        holder.textViewId.setText("ID: " + location.getId());
        holder.textViewName.setText("Nombre: " + location.getName());
        holder.textViewRegion.setText("Región: " + location.getRegion());
        holder.textViewCountry.setText("País: " + location.getCountry());
        holder.textViewLatLon.setText("Lat/Lon: " + location.getLat() + ", " + location.getLon());

        holder.itemView.setOnClickListener(v -> listener.onItemClick(location));
    }

    @Override
    public int getItemCount() {
        return locations.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView textViewId, textViewName, textViewRegion, textViewCountry, textViewLatLon;

        public ViewHolder(View itemView) {
            super(itemView);
            textViewId = itemView.findViewById(R.id.textViewId);
            textViewName = itemView.findViewById(R.id.textViewName);
            textViewRegion = itemView.findViewById(R.id.textViewRegion);
            textViewCountry = itemView.findViewById(R.id.textViewCountry);
            textViewLatLon = itemView.findViewById(R.id.textViewLatLon);
        }
    }
}