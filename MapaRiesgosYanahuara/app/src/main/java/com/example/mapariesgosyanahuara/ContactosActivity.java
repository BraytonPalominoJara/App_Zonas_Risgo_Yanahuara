package com.example.mapariesgosyanahuara;

import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ImageButton;

public class ContactosActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_contactos);

        ImageButton btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> onBackPressed());

        // CardViews (no LinearLayout)
        CardView itemComisaria = findViewById(R.id.itemComisaria);
        CardView itemHospital = findViewById(R.id.itemHospital);
        CardView itemCentroSalud = findViewById(R.id.itemCentroSalud);
        CardView itemBomberos = findViewById(R.id.itemBomberos);
        CardView itemHospitalGeneral = findViewById(R.id.itemHospitalGeneral);

        // Acciones: abrir marcador telefónico al hacer clic
        itemComisaria.setOnClickListener(v -> llamar("054276444"));
        itemHospital.setOnClickListener(v -> llamar("054226969"));
        itemCentroSalud.setOnClickListener(v -> llamar("054253672"));
        itemBomberos.setOnClickListener(v -> llamar("054253933"));
        itemHospitalGeneral.setOnClickListener(v -> llamar("054219702"));
    }

    private void llamar(String numero) {
        Intent intent = new Intent(Intent.ACTION_DIAL);
        intent.setData(Uri.parse("tel:" + numero));
        startActivity(intent);
    }
}

