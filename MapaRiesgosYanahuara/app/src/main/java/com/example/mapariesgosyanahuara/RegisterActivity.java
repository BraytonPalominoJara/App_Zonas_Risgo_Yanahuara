package com.example.mapariesgosyanahuara;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    private EditText etNombre, etFecha, etDni, etTelefono, etProvincia, etDistrito, etUrbanizacion, etDireccion, etCorreo, etPassword;
    private RadioGroup rgGenero;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        etNombre = findViewById(R.id.etNombre);
        etFecha = findViewById(R.id.etFechaNacimiento);
        etDni = findViewById(R.id.etDni);
        etTelefono = findViewById(R.id.etTelefono);
        etProvincia = findViewById(R.id.etProvincia);
        etDistrito = findViewById(R.id.etDistrito);
        etUrbanizacion = findViewById(R.id.etUrbanizacion);
        etDireccion = findViewById(R.id.etDireccionDetallada);
        etCorreo = findViewById(R.id.etCorreo);
        etPassword = findViewById(R.id.etPassword);
        rgGenero = findViewById(R.id.rgGenero);
        Button btnRegistrar = findViewById(R.id.btnRegistrar);

        // Selector de fecha
        etFecha.setOnClickListener(v -> {
            final Calendar c = Calendar.getInstance();
            DatePickerDialog datePicker = new DatePickerDialog(
                    this,
                    (view, y, m, d) -> etFecha.setText(d + "/" + (m + 1) + "/" + y),
                    c.get(Calendar.YEAR),
                    c.get(Calendar.MONTH),
                    c.get(Calendar.DAY_OF_MONTH)
            );
            datePicker.show();
        });

        btnRegistrar.setOnClickListener(v -> registrarUsuario());
    }

    private void registrarUsuario() {
        String nombre = etNombre.getText().toString().trim();
        String fecha = etFecha.getText().toString().trim();
        String dni = etDni.getText().toString().trim();
        String telefono = etTelefono.getText().toString().trim();
        String provincia = etProvincia.getText().toString().trim();
        String distrito = etDistrito.getText().toString().trim();
        String urbanizacion = etUrbanizacion.getText().toString().trim();
        String direccion = etDireccion.getText().toString().trim();
        String correo = etCorreo.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        int selectedGenderId = rgGenero.getCheckedRadioButtonId();
        RadioButton rbSelected = selectedGenderId != -1 ? findViewById(selectedGenderId) : null;
        String genero = rbSelected != null ? rbSelected.getText().toString() : "";

        // Validaciones básicas
        if (nombre.isEmpty() || dni.isEmpty() || correo.isEmpty() || password.isEmpty()
                || provincia.isEmpty() || distrito.isEmpty() || urbanizacion.isEmpty() || direccion.isEmpty()) {
            Toast.makeText(this, "Completa todos los campos obligatorios", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            Toast.makeText(this, "Correo electrónico no válido", Toast.LENGTH_SHORT).show();
            return;
        }
        if (password.length() < 6) {
            Toast.makeText(this, "La contraseña debe tener al menos 6 caracteres", Toast.LENGTH_SHORT).show();
            return;
        }

        // Verificar si el DNI ya existe
        db.collection("usuarios").whereEqualTo("dni", dni).get()
                .addOnSuccessListener(dniDocs -> {
                    if (!dniDocs.isEmpty()) {
                        Toast.makeText(this, "DNI ya registrado", Toast.LENGTH_SHORT).show();
                    } else {
                        // Verificar si el correo ya existe
                        db.collection("usuarios").whereEqualTo("correo", correo).get()
                                .addOnSuccessListener(correoDocs -> {
                                    if (!correoDocs.isEmpty()) {
                                        Toast.makeText(this, "Correo ya registrado", Toast.LENGTH_SHORT).show();
                                    } else {
                                        crearCuenta(nombre, fecha, genero, dni, telefono, provincia, distrito,
                                                urbanizacion, direccion, correo, password);
                                    }
                                })
                                .addOnFailureListener(e ->
                                        Toast.makeText(this, "Error verificando correo: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                                );
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error verificando DNI: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
    }

    private void crearCuenta(String nombre, String fecha, String genero, String dni,
                             String telefono, String provincia, String distrito,
                             String urbanizacion, String direccion, String correo, String password) {

        mAuth.createUserWithEmailAndPassword(correo, password)
                .addOnSuccessListener(authResult -> {
                    // Actualiza displayName del perfil (útil para el header como respaldo)
                    if (authResult.getUser() != null) {
                        authResult.getUser().updateProfile(
                                new UserProfileChangeRequest.Builder()
                                        .setDisplayName(nombre)
                                        .build()
                        );
                    }

                    String uid = authResult.getUser() != null ? authResult.getUser().getUid() : null;
                    if (uid == null) {
                        Toast.makeText(this, "No se pudo obtener el UID del usuario", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    Map<String, Object> usuario = new HashMap<>();
                    usuario.put("uid", uid);
                    usuario.put("nombres", nombre);
                    usuario.put("fechaNacimiento", fecha);
                    usuario.put("genero", genero);
                    usuario.put("dni", dni);
                    usuario.put("telefono", telefono);
                    usuario.put("provincia", provincia);
                    usuario.put("distrito", distrito);
                    usuario.put("urbanizacion", urbanizacion);
                    usuario.put("direccion", direccion);
                    usuario.put("correo", correo);

                    db.collection("usuarios").document(uid).set(usuario)
                            .addOnSuccessListener(aVoid -> {
                                Toast.makeText(this, "Cuenta creada con éxito", Toast.LENGTH_SHORT).show();
                                // Ir directo al mapa (sesión queda activa)
                                Intent i = new Intent(this, MapsActivity.class);
                                i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                startActivity(i);
                                finish();
                            })
                            .addOnFailureListener(e ->
                                    Toast.makeText(this, "Error al guardar datos: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Error al crear cuenta: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }
}
