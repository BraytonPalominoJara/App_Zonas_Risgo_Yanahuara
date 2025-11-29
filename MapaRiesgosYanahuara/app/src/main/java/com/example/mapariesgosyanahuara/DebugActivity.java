package com.example.mapariesgosyanahuara;

import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.FirebaseApp;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class DebugActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_debug);

        TextView tvError = findViewById(R.id.tvError);

        try {
            FirebaseApp.initializeApp(this);
            FirebaseFirestore db = FirebaseFirestore.getInstance();

            tvError.setText("✅ Firebase inicializado correctamente.\nIntentando escribir en Firestore...");

            Map<String, Object> prueba = new HashMap<>();
            prueba.put("mensaje", "Conexión correcta con Firestore!");
            prueba.put("timestamp", System.currentTimeMillis());

            db.collection("test").add(prueba)
                    .addOnSuccessListener(doc -> tvError.setText(
                            "✅ Firestore funcionando.\nDocumento creado con ID:\n" + doc.getId()))
                    .addOnFailureListener(e -> tvError.setText(
                            "❌ Error al escribir en Firestore:\n" + e.getMessage()));
        } catch (Exception e) {
            tvError.setText("❌ Error general:\n" + e.getMessage());
            e.printStackTrace();
        }
    }
}

