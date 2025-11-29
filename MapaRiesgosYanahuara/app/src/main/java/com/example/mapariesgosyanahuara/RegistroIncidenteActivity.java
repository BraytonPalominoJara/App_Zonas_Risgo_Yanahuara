package com.example.mapariesgosyanahuara;

import android.Manifest;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.text.SimpleDateFormat;
import java.util.*;

public class RegistroIncidenteActivity extends AppCompatActivity {

    private Spinner spTipoIncidente, spSeveridad;
    private EditText etFecha, etHora, etLatitud, etLongitud, etDescripcion;
    private Button btnUbicacion, btnGuardar, btnCancelar, btnFoto;
    private ImageButton btnBack;
    private Uri fotoUri;

    private FirebaseFirestore db;
    private StorageReference storageRef;
    private FusedLocationProviderClient fusedLocationClient;

    private final int REQUEST_LOCATION = 100;
    private final int REQUEST_IMAGE = 101;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registro_incidente);

        db = FirebaseFirestore.getInstance();
        storageRef = FirebaseStorage.getInstance().getReference("imagenes_incidentes");
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        inicializarUI();
        configurarSpinners();
        configurarEventos();
    }

    private void inicializarUI() {
        spTipoIncidente = findViewById(R.id.spTipoIncidente);
        spSeveridad = findViewById(R.id.spSeveridad);
        etFecha = findViewById(R.id.etFecha);
        etHora = findViewById(R.id.etHora);
        etLatitud = findViewById(R.id.etLatitud);
        etLongitud = findViewById(R.id.etLongitud);
        etDescripcion = findViewById(R.id.etDescripcion);
        btnUbicacion = findViewById(R.id.btnUbicacion);
        btnGuardar = findViewById(R.id.btnGuardar);
        btnCancelar = findViewById(R.id.btnCancelar);
        btnFoto = findViewById(R.id.btnFoto);
        btnBack = findViewById(R.id.btnBack);
    }

    private void configurarSpinners() {
        String[] tipos = {"Robo o asalto", "Extorsión", "Riñas o violencia física",
                "Consumo/venta de drogas en vía pública", "Vandalismo o daños a la propiedad"};
        ArrayAdapter<String> adapterTipos = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, tipos);
        spTipoIncidente.setAdapter(adapterTipos);

        String[] severidades = {"1", "2", "3", "4", "5"};
        ArrayAdapter<String> adapterSeveridad = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, severidades);
        spSeveridad.setAdapter(adapterSeveridad);
    }

    private void configurarEventos() {
        etFecha.setOnClickListener(v -> mostrarDatePicker());
        etHora.setOnClickListener(v -> mostrarTimePicker());
        btnUbicacion.setOnClickListener(v -> obtenerUbicacion());
        btnFoto.setOnClickListener(v -> abrirGaleria());
        btnGuardar.setOnClickListener(v -> guardarIncidente());
        btnCancelar.setOnClickListener(v -> finish());
        btnBack.setOnClickListener(v -> finish());
    }

    private void mostrarDatePicker() {
        Calendar c = Calendar.getInstance();
        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            etFecha.setText(dayOfMonth + "/" + (month + 1) + "/" + year);
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void mostrarTimePicker() {
        Calendar c = Calendar.getInstance();
        new TimePickerDialog(this, (view, hourOfDay, minute) -> {
            etHora.setText(String.format(Locale.getDefault(), "%02d:%02d", hourOfDay, minute));
        }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show();
    }

    private void obtenerUbicacion() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, REQUEST_LOCATION);
        } else {
            fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
                if (location != null) {
                    etLatitud.setText(String.valueOf(location.getLatitude()));
                    etLongitud.setText(String.valueOf(location.getLongitude()));
                } else {
                    Toast.makeText(this, "No se pudo obtener la ubicación", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }

    private void abrirGaleria() {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        startActivityForResult(intent, REQUEST_IMAGE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_IMAGE && resultCode == RESULT_OK && data != null) {
            fotoUri = data.getData();
            Toast.makeText(this, "Foto seleccionada correctamente", Toast.LENGTH_SHORT).show();
        }
    }

    private void guardarIncidente() {
        String tipo = spTipoIncidente.getSelectedItem().toString();
        String severidad = spSeveridad.getSelectedItem().toString();
        String fecha = etFecha.getText().toString();
        String hora = etHora.getText().toString();
        String lat = etLatitud.getText().toString();
        String lon = etLongitud.getText().toString();
        String descripcion = etDescripcion.getText().toString();

        if (tipo.isEmpty() || fecha.isEmpty() || hora.isEmpty() || lat.isEmpty() || lon.isEmpty()) {
            Toast.makeText(this, "Completa todos los campos", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> incidente = new HashMap<>();
        incidente.put("tipo", tipo);
        incidente.put("severidad", severidad);
        incidente.put("fecha", fecha);
        incidente.put("hora", hora);
        incidente.put("latitud", lat);
        incidente.put("longitud", lon);
        incidente.put("descripcion", descripcion);
        incidente.put("timestamp", new Date());

        if (fotoUri != null) {
            StorageReference fileRef = storageRef.child(System.currentTimeMillis() + ".jpg");
            fileRef.putFile(fotoUri).addOnSuccessListener(taskSnapshot ->
                    fileRef.getDownloadUrl().addOnSuccessListener(uri -> {
                        incidente.put("fotoUrl", uri.toString());
                        guardarEnFirestore(incidente);
                    })
            ).addOnFailureListener(e ->
                    Toast.makeText(this, "Error al subir la foto", Toast.LENGTH_SHORT).show());
        } else {
            guardarEnFirestore(incidente);
        }
    }

    private void guardarEnFirestore(Map<String, Object> incidente) {
        db.collection("incidentes")
                .add(incidente)
                .addOnSuccessListener(documentReference -> {
                    Toast.makeText(this, "Incidente registrado correctamente", Toast.LENGTH_LONG).show();
                    finish();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error al registrar: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }
}
