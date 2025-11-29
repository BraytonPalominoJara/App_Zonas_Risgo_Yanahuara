package com.example.mapariesgosyanahuara;

import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

public class DetalleReporteActivity extends AppCompatActivity {

    private TextView tvTipo, tvFechaHora, tvUbicacion, tvSeveridad, tvDescripcion;
    private ImageView imgFoto;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detalle_reporte);

        db = FirebaseFirestore.getInstance();

        tvTipo = findViewById(R.id.tvTipo);
        tvFechaHora = findViewById(R.id.tvFechaHora);
        tvUbicacion = findViewById(R.id.tvUbicacion);
        tvSeveridad = findViewById(R.id.tvSeveridad);
        tvDescripcion = findViewById(R.id.tvDescripcion);
        imgFoto = findViewById(R.id.imgFoto);

        String reporteId = getIntent().getStringExtra("reporteId");
        if (reporteId != null) {
            cargarDetalle(reporteId);
        } else {
            Toast.makeText(this, "Error: no se encontró el ID del reporte", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void cargarDetalle(String id) {
        db.collection("incidentes").document(id)
                .get()
                .addOnSuccessListener(this::mostrarDetalle)
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error al cargar el reporte", Toast.LENGTH_SHORT).show());
    }

    private void mostrarDetalle(DocumentSnapshot doc) {
        if (!doc.exists()) {
            Toast.makeText(this, "El reporte no existe", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        String tipo = doc.getString("tipo");
        String fecha = doc.getString("fecha");
        String hora = doc.getString("hora");
        String lat = doc.getString("latitud");
        String lon = doc.getString("longitud");
        String severidad = doc.getString("severidad");
        String descripcion = doc.getString("descripcion");
        String fotoUrl = doc.getString("fotoUrl");

        tvTipo.setText("Tipo: " + tipo);
        tvFechaHora.setText("Fecha y hora: " + fecha + " " + hora);
        tvUbicacion.setText("Ubicación: " + lat + ", " + lon);
        tvSeveridad.setText("Severidad: " + severidad);
        tvDescripcion.setText("Descripción: " + descripcion);

        if (fotoUrl != null && !fotoUrl.isEmpty()) {
            Glide.with(this).load(fotoUrl).into(imgFoto);
        } else {
            imgFoto.setImageResource(R.drawable.placeholder_image);
        }
    }
}
