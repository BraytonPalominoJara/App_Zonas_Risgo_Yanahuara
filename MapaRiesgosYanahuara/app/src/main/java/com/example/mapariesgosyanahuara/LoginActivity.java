package com.example.mapariesgosyanahuara;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;

public class LoginActivity extends AppCompatActivity {

    private EditText etCorreoLogin, etPasswordLogin;
    private Button btnIngresar, btnCrearCuenta;
    private TextView tvOlvideContrasena;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // Inicializar Firebase
        FirebaseApp.initializeApp(this);
        mAuth = FirebaseAuth.getInstance();

        // Si vienes de "Cerrar sesión", muestra confirmación
        if (getIntent() != null && getIntent().getBooleanExtra("justLoggedOut", false)) {
            Toast.makeText(this, "Sesión cerrada correctamente", Toast.LENGTH_SHORT).show();
        }

        // Referencias a los elementos de UI
        etCorreoLogin = findViewById(R.id.etCorreoLogin);
        etPasswordLogin = findViewById(R.id.etPasswordLogin);
        btnIngresar = findViewById(R.id.btnIngresar);
        btnCrearCuenta = findViewById(R.id.btnCrearCuenta);
        tvOlvideContrasena = findViewById(R.id.tvOlvideContrasena);

        // Botón Ingresar
        btnIngresar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                loginUsuario();
            }
        });

        // Botón Crear cuenta nueva
        btnCrearCuenta.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
                startActivity(intent);
            }
        });

        // "Olvidé mi contraseña"
        tvOlvideContrasena.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String correo = etCorreoLogin.getText().toString().trim();
                if (correo.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
                    Toast.makeText(LoginActivity.this, "Ingresa un correo válido para restablecer tu contraseña", Toast.LENGTH_SHORT).show();
                    return;
                }

                mAuth.sendPasswordResetEmail(correo)
                        .addOnCompleteListener(task -> {
                            if (task.isSuccessful()) {
                                Toast.makeText(LoginActivity.this, "Se envió un correo para restablecer tu contraseña", Toast.LENGTH_LONG).show();
                            } else {
                                Toast.makeText(LoginActivity.this, "Error al enviar el correo: " + (task.getException()!=null ? task.getException().getMessage() : "desconocido"), Toast.LENGTH_SHORT).show();
                            }
                        });
            }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        // AUTOSALTAR: si ya hay usuario autenticado, ir directo al mapa
        if (mAuth.getCurrentUser() != null) {
            Intent intent = new Intent(LoginActivity.this, MapsActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        }
    }

    private void loginUsuario() {
        String correo = etCorreoLogin.getText().toString().trim();
        String password = etPasswordLogin.getText().toString().trim();

        // Validaciones locales
        if (TextUtils.isEmpty(correo)) {
            etCorreoLogin.setError("Ingresa tu correo");
            etCorreoLogin.requestFocus();
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            etCorreoLogin.setError("Correo no válido");
            etCorreoLogin.requestFocus();
            return;
        }
        if (TextUtils.isEmpty(password)) {
            etPasswordLogin.setError("Ingresa tu contraseña");
            etPasswordLogin.requestFocus();
            return;
        }

        // Autenticación con Firebase
        mAuth.signInWithEmailAndPassword(correo, password)
                .addOnCompleteListener(new OnCompleteListener<AuthResult>() {
                    @Override
                    public void onComplete(@NonNull Task<AuthResult> task) {
                        if (task.isSuccessful()) {
                            Toast.makeText(LoginActivity.this, "Inicio de sesión exitoso ✅", Toast.LENGTH_SHORT).show();

                            // Redirigir al mapa (pantalla principal) y limpiar back stack
                            Intent intent = new Intent(LoginActivity.this, MapsActivity.class);
                            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(intent);
                            finish();

                        } else {
                            String errorMsg = task.getException() != null ? task.getException().getMessage() : "Error desconocido";
                            if (errorMsg.contains("no user record")) {
                                Toast.makeText(LoginActivity.this, "La cuenta no existe. Verifica tu correo o crea una nueva.", Toast.LENGTH_LONG).show();
                            } else if (errorMsg.toLowerCase().contains("password")) {
                                Toast.makeText(LoginActivity.this, "Contraseña incorrecta.", Toast.LENGTH_LONG).show();
                            } else {
                                Toast.makeText(LoginActivity.this, "Error al iniciar sesión: " + errorMsg, Toast.LENGTH_LONG).show();
                            }
                        }
                    }
                });
    }
}
