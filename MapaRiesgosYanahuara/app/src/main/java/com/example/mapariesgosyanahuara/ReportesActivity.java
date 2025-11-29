package com.example.mapariesgosyanahuara;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class ReportesActivity extends AppCompatActivity {

    private RecyclerView recyclerReportes;
    private ReporteAdapter adapter;
    private List<Reporte> listaReportes;
    private FirebaseFirestore db;
    private ImageButton btnBack;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reportes);

        db = FirebaseFirestore.getInstance();
        recyclerReportes = findViewById(R.id.recyclerReportes);
        btnBack = findViewById(R.id.btnBack);

        recyclerReportes.setLayoutManager(new LinearLayoutManager(this));
        listaReportes = new ArrayList<>();
        adapter = new ReporteAdapter(listaReportes, this);
        recyclerReportes.setAdapter(adapter);

        btnBack.setOnClickListener(v -> finish());

        cargarReportes();
    }

    private void cargarReportes() {
        CollectionReference incidentesRef = db.collection("incidentes");

        incidentesRef.get().addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                listaReportes.clear();
                for (QueryDocumentSnapshot document : task.getResult()) {
                    Reporte reporte = document.toObject(Reporte.class);
                    listaReportes.add(reporte);
                }
                adapter.notifyDataSetChanged();

                if (listaReportes.isEmpty()) {
                    Toast.makeText(this, "No hay reportes disponibles", Toast.LENGTH_SHORT).show();
                }

            } else {
                Toast.makeText(this, "Error al cargar reportes", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
