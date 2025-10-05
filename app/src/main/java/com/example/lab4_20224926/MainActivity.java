package com.example.lab4_20224926;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.provider.Settings;

import androidx.appcompat.app.AppCompatActivity;

import com.example.lab4_20224926.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.textViewAppName.setText("Weather App");
        binding.textViewElaboratedBy.setText("Elaborado por: Gianfranco Enriquez Soel / 20224926");

        // Si no tienes imágenes, comenta estas líneas o agrega weather1.png y weather2.png a drawable
        binding.imageView1.setImageResource(R.drawable.weather1);
        binding.imageView2.setImageResource(R.drawable.weather2);

        if (!isConnected()) {
            showNoInternetDialog();
        } else {
            binding.buttonIngresar.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, AppActivity.class);
                startActivity(intent);
            });
        }
    }

    private boolean isConnected() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm != null) {
            NetworkCapabilities capabilities = cm.getNetworkCapabilities(cm.getActiveNetwork());
            return capabilities != null && (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) || capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI));
        }
        return false;
    }

    private void showNoInternetDialog() {
        new AlertDialog.Builder(this)
                .setTitle("No hay conexión a Internet")
                .setMessage("Por favor, active su conexión a Internet.")
                .setPositiveButton("Configuración", (dialog, which) -> startActivity(new Intent(Settings.ACTION_SETTINGS)))
                .setNegativeButton("Cancelar", null)
                .setOnDismissListener(dialog -> finish())
                .show();
    }
}