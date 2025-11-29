package com.example.mapariesgosyanahuara;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Address;
import android.location.Geocoder;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.Polyline;
import com.google.android.gms.maps.model.PolylineOptions;
import com.google.android.gms.maps.model.TileOverlay;
import com.google.android.gms.maps.model.TileOverlayOptions;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.maps.android.heatmaps.HeatmapTileProvider;
import com.google.maps.android.heatmaps.WeightedLatLng;

// PolyUtil es la clase que contiene el método 'decode' para las polilíneas
import com.google.maps.android.PolyUtil;

// Places SDK
import com.google.android.libraries.places.api.Places;
import com.google.android.libraries.places.api.model.AutocompletePrediction;
import com.google.android.libraries.places.api.model.AutocompleteSessionToken;
import com.google.android.libraries.places.api.model.Place;
import com.google.android.libraries.places.api.net.FetchPlaceRequest;
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest;
import com.google.android.libraries.places.api.net.PlacesClient;

// Importaciones de OkHttp
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class MapsActivity extends AppCompatActivity implements OnMapReadyCallback {

    private static final int REQUEST_LOCATION = 1;
    // URL DE TU BACKEND PYTHON (http://10.0.2.2 es la IP especial para el emulador)
    private static final String BASE_URL_API = "https://api-de-directions.uc.r.appspot.com/api/v1";

    private GoogleMap mMap;
    private DrawerLayout drawerLayout;
    private NavigationView navView;
    private ImageButton btnMenu, btnClearSearch;
    private FloatingActionButton btnUbicacion, btnHeatmap;
    private AutoCompleteTextView etBuscar;
    private FusedLocationProviderClient fusedLocationClient;

    // Marcador de búsqueda (único)
    private Marker searchMarker;

    // Marcadores de ruta segura
    private Marker originMarker, destMarker;
    private Polyline routePolyline;

    // Heatmap
    private HeatmapTileProvider heatProvider;
    private TileOverlay heatOverlay;
    private boolean heatEnabled = false;
    private final List<LatLng> heatPoints = new ArrayList<>();
    private final List<WeightedLatLng> weightedPoints = new ArrayList<>();

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    // Places (sugerencias)
    private PlacesClient placesClient;
    private ArrayAdapter<String> searchAdapter;
    private List<AutocompletePrediction> lastPredictions = new ArrayList<>();
    private AutocompleteSessionToken sessionToken;
    private final Handler debounceHandler = new Handler(Looper.getMainLooper());
    private Runnable debounceRunnable;

    // Cliente OkHttp para llamadas a la API de Python
    private final OkHttpClient httpClient = new OkHttpClient();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_maps);

        FirebaseApp.initializeApp(this);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        // Views
        drawerLayout = findViewById(R.id.drawerLayout);
        navView = findViewById(R.id.navView);
        btnMenu = findViewById(R.id.btnMenu);
        btnUbicacion = findViewById(R.id.btnUbicacion);
        btnHeatmap = findViewById(R.id.btnHeatmap);
        etBuscar = findViewById(R.id.etBuscar);
        btnClearSearch = findViewById(R.id.btnClearSearch);

        // Mapa
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) mapFragment.getMapAsync(this);

        // Menú lateral
        btnMenu.setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));
        navView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_registrar) {
                startActivity(new Intent(this, RegistroIncidenteActivity.class));
            } else if (id == R.id.nav_reportes) {
                startActivity(new Intent(this, ReportesActivity.class));
            } else if (id == R.id.nav_contactos) {
                startActivity(new Intent(this, ContactosActivity.class));
            } else if (id == R.id.nav_ayuda) {
                startActivity(new Intent(this, AyudaActivity.class));
            } else if (id == R.id.nav_cerrar) {
                mostrarDialogoCerrarSesion();
            }
            drawerLayout.closeDrawers();
            return true;
        });

        // Header con datos de usuario
        poblarHeaderUsuario();

        // Botones flotantes
        btnUbicacion.setOnClickListener(v -> centrarMiUbicacion());
        btnHeatmap.setOnClickListener(v -> toggleHeatmap());

        // Botón limpiar búsqueda
        btnClearSearch.setOnClickListener(v -> {
            etBuscar.setText("");
            etBuscar.requestFocus();
            etBuscar.dismissDropDown();
            if (searchMarker != null) { searchMarker.remove(); searchMarker = null; }
        });

        // ---- PLACES: inicializar y preparar sugerencias ----
        initPlacesAndSearch();
    }

    // ====== USER HEADER ======
    private void poblarHeaderUsuario() {
        if (navView.getHeaderCount() == 0) return;
        FirebaseUser user = auth.getCurrentUser();
        TextView tvUserName = navView.getHeaderView(0).findViewById(R.id.tvUserName);
        TextView tvUserEmail = navView.getHeaderView(0).findViewById(R.id.tvUserEmail);

        String fallbackName = user != null && user.getDisplayName() != null ? user.getDisplayName() : "Usuario";
        String fallbackEmail = user != null && user.getEmail() != null ? user.getEmail() : "—";

        tvUserName.setText(fallbackName);
        tvUserEmail.setText(fallbackEmail);

        if (user == null) return;

        String uid = user.getUid();
        db.collection("usuarios").document(uid).get()
                .addOnSuccessListener((DocumentSnapshot doc) -> {
                    if (doc != null && doc.exists()) {
                        String nombre = doc.getString("nombres");
                        String correo = doc.getString("correo");
                        if (nombre != null && !nombre.trim().isEmpty()) tvUserName.setText(nombre);
                        if (correo != null && !correo.trim().isEmpty()) tvUserEmail.setText(correo);
                    }
                });
    }

    // ====== MAP ======
    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        LatLng yanahuara = new LatLng(-16.3989, -71.5506);
        mMap.addMarker(new MarkerOptions().position(yanahuara).title("Yanahuara"));
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(yanahuara, 15));

        // Borra el marcador de búsqueda si sale de la vista
        mMap.setOnCameraIdleListener(() -> {
            if (searchMarker != null) {
                boolean visible = mMap.getProjection()
                        .getVisibleRegion()
                        .latLngBounds
                        .contains(searchMarker.getPosition());
                if (!visible) {
                    searchMarker.remove();
                    searchMarker = null;
                }
            }
        });

        // Long-press: fijar origen y destino y calcular ruta segura
        mMap.setOnMapLongClickListener(latLng -> {
            if (originMarker == null) {
                clearRoute();
                originMarker = mMap.addMarker(new MarkerOptions()
                        .position(latLng).title("Origen")
                        .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)));
                Toast.makeText(this, "Origen fijado. Mantén presionado para elegir destino.", Toast.LENGTH_SHORT).show();
            } else if (destMarker == null) {
                destMarker = mMap.addMarker(new MarkerOptions()
                        .position(latLng).title("Destino")
                        .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)));
                computeSafeRoute();
            } else {
                clearRoute();
                originMarker = mMap.addMarker(new MarkerOptions()
                        .position(latLng).title("Origen")
                        .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)));
            }
        });

        // Al tocar cualquier marcador (p.ej. el de búsqueda), preguntas qué hacer
        mMap.setOnMarkerClickListener(marker -> {
            if (marker.equals(searchMarker)) {
                mostrarDialogoRutaConSearchMarker(marker);
                return true;
            }
            return false;
        });
    }

    private void centrarMiUbicacion() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, REQUEST_LOCATION);
            return;
        }
        if (mMap == null) return;

        mMap.setMyLocationEnabled(true);
        fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
            if (location != null) {
                LatLng miUbicacion = new LatLng(location.getLatitude(), location.getLongitude());
                mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(miUbicacion, 17));
            } else {
                Toast.makeText(this, "No se pudo obtener ubicación", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // ====== SEARCH + SUGERENCIAS ======
    private void initPlacesAndSearch() {
        if (!Places.isInitialized()) {
            // Nota: getMapsApiKey() usa la clave del manifest
            Places.initialize(getApplicationContext(), getMapsApiKey());
        }
        placesClient = Places.createClient(this);
        sessionToken = AutocompleteSessionToken.newInstance();

        searchAdapter = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, new ArrayList<>());
        etBuscar.setAdapter(searchAdapter);
        etBuscar.setThreshold(1); // sugerir desde 1 letra

        // Buscar al presionar "Buscar" en teclado
        etBuscar.setOnEditorActionListener((TextView v, int actionId, KeyEvent event) -> {
            boolean isEnter = (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN);
            if (actionId == EditorInfo.IME_ACTION_SEARCH || isEnter) {
                String q = etBuscar.getText().toString().trim();
                if (!q.isEmpty()) {
                    ocultarTeclado();
                    if (!lastPredictions.isEmpty()) {
                        seleccionarPrediccion(lastPredictions.get(0));
                    } else {
                        buscarConGeocoder(q);
                    }
                }
                return true;
            }
            return false;
        });

        // Pide predicciones con "debounce" mientras escribe y muestra/oculta la X
        etBuscar.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                String text = s.toString();
                btnClearSearch.setVisibility(text.isEmpty() ? View.GONE : View.VISIBLE);

                if (debounceRunnable != null) debounceHandler.removeCallbacks(debounceRunnable);
                if (text.isEmpty()) {
                    etBuscar.dismissDropDown();
                    searchAdapter.clear();
                    lastPredictions = new ArrayList<>();
                    return;
                }
                debounceRunnable = () -> solicitarPredicciones(text);
                debounceHandler.postDelayed(debounceRunnable, 250);
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        // Cuando elige una sugerencia de la lista
        etBuscar.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < lastPredictions.size()) {
                AutocompletePrediction p = lastPredictions.get(position);
                ocultarTeclado();
                seleccionarPrediccion(p);
            }
        });
    }

    private void solicitarPredicciones(String query) {
        // Sesgar al área de Yanahuara / Arequipa
        String sesgado = query + ", Yanahuara, Arequipa, Perú";

        FindAutocompletePredictionsRequest req =
                FindAutocompletePredictionsRequest.builder()
                        .setQuery(sesgado)
                        .setSessionToken(sessionToken)
                        .setCountries(Arrays.asList("PE"))
                        .build();

        placesClient.findAutocompletePredictions(req)
                .addOnSuccessListener(response -> {
                    lastPredictions = response.getAutocompletePredictions();
                    List<String> textos = new ArrayList<>();
                    for (AutocompletePrediction p : lastPredictions) {
                        textos.add(p.getFullText(null).toString());
                    }
                    searchAdapter.clear();
                    searchAdapter.addAll(textos);
                    searchAdapter.notifyDataSetChanged();
                    if (!etBuscar.isPopupShowing() && !textos.isEmpty()) {
                        etBuscar.showDropDown();
                    }
                })
                .addOnFailureListener(e -> {
                    // Silencioso
                });
    }

    private void seleccionarPrediccion(AutocompletePrediction p) {
        List<Place.Field> fields = Arrays.asList(Place.Field.ID, Place.Field.NAME, Place.Field.LAT_LNG);
        FetchPlaceRequest req = FetchPlaceRequest.newInstance(p.getPlaceId(), fields);
        placesClient.fetchPlace(req)
                .addOnSuccessListener(r -> {
                    Place place = r.getPlace();
                    LatLng ll = place.getLatLng();
                    if (ll != null) {
                        if (searchMarker != null) { searchMarker.remove(); searchMarker = null; }
                        mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(ll, 17));
                        searchMarker = mMap.addMarker(new MarkerOptions().position(ll).title(place.getName()));
                    }
                    etBuscar.setText(place.getName());
                    etBuscar.setSelection(etBuscar.getText().length());
                    etBuscar.dismissDropDown();
                    sessionToken = AutocompleteSessionToken.newInstance(); // nueva sesión
                })
                .addOnFailureListener(e -> buscarConGeocoder(etBuscar.getText().toString()));
    }

    private void buscarConGeocoder(String query) {
        try {
            Geocoder geocoder = new Geocoder(this, Locale.getDefault());
            List<Address> results = geocoder.getFromLocationName(query, 1);
            if (results != null && !results.isEmpty()) {
                Address a = results.get(0);
                LatLng ll = new LatLng(a.getLatitude(), a.getLongitude());
                if (searchMarker != null) { searchMarker.remove(); searchMarker = null; }
                mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(ll, 17));
                searchMarker = mMap.addMarker(new MarkerOptions().position(ll).title(a.getFeatureName() != null ? a.getFeatureName() : query));
            } else {
                Toast.makeText(this, "No se encontró: " + query, Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "Error al buscar ubicación", Toast.LENGTH_SHORT).show();
        }
    }

    private void ocultarTeclado() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null && etBuscar != null) {
            imm.hideSoftInputFromWindow(etBuscar.getWindowToken(), 0);
        }
    }

    private String getMapsApiKey() {
        try {
            ApplicationInfo ai = getPackageManager().getApplicationInfo(getPackageName(), PackageManager.GET_META_DATA);
            Bundle bundle = ai.metaData;
            return bundle.getString("com.google.android.geo.API_KEY", "");
        } catch (Exception e) {
            return "";
        }
    }

    // ====== CERRAR SESIÓN ======
    private void mostrarDialogoCerrarSesion() {
        new AlertDialog.Builder(this)
                .setTitle("Cerrar sesión")
                .setMessage("¿Deseas salir de tu cuenta?")
                .setPositiveButton("Sí, salir", (d, w) -> cerrarSesion())
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void cerrarSesion() {
        try { FirebaseAuth.getInstance().signOut(); } catch (Exception ignored) {}
        Intent i = new Intent(this, LoginActivity.class);
        i.putExtra("justLoggedOut", true);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }

    // ====== HEATMAP ======
    private void toggleHeatmap() {
        if (mMap == null) return;

        if (!heatEnabled) { // Activar
            if (heatProvider == null) {
                cargarDatosHeatmapDesdeFirestore();
            } else if (heatOverlay != null) {
                heatOverlay.setVisible(true);
            }
            heatEnabled = true;
            Toast.makeText(this, "Mapa de calor ACTIVADO", Toast.LENGTH_SHORT).show();
        } else {            // Desactivar
            if (heatOverlay != null) heatOverlay.setVisible(false);
            heatEnabled = false;
            Toast.makeText(this, "Mapa de calor DESACTIVADO", Toast.LENGTH_SHORT).show();
        }
    }

    private void cargarDatosHeatmapDesdeFirestore() {
        db.collection("incidentes").get()
                .addOnSuccessListener(snap -> {
                    heatPoints.clear();
                    weightedPoints.clear();

                    for (QueryDocumentSnapshot d : snap) {
                        String latS = d.getString("latitud");
                        String lonS = d.getString("longitud");
                        String sevS = d.getString("severidad");

                        Double lat = parseDoubleSafe(latS);
                        Double lon = parseDoubleSafe(lonS);
                        if (lat == null || lon == null) continue;

                        LatLng ll = new LatLng(lat, lon);
                        heatPoints.add(ll);

                        double w = 1.0;
                        try { w = Math.max(1, Math.min(5, Integer.parseInt(sevS))); } catch (Exception ignore) {}
                        weightedPoints.add(new WeightedLatLng(ll, w));
                    }

                    aplicarHeatmap();
                })
                .addOnFailureListener(e -> {
                    Log.e("HEATMAP_LOAD_ERROR", "Fallo al cargar incidentes: ", e);
                    Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void aplicarHeatmap() {
        if (mMap == null) return;

        if (heatOverlay != null) {
            heatOverlay.remove();
            heatOverlay = null;
        }

        if (!weightedPoints.isEmpty()) {
            heatProvider = new HeatmapTileProvider.Builder()
                    .weightedData(weightedPoints)
                    .radius(45)
                    .build();
        } else {
            heatProvider = new HeatmapTileProvider.Builder()
                    .data(heatPoints)
                    .radius(45)
                    .build();
        }

        heatOverlay = mMap.addTileOverlay(
                new TileOverlayOptions()
                        .tileProvider(heatProvider)
                        .transparency(0.25f)
        );

        if (!heatEnabled && heatOverlay != null) {
            heatOverlay.setVisible(false);
        }
    }

    private Double parseDoubleSafe(String s) {
        try { return s == null ? null : Double.parseDouble(s); }
        catch (Exception e) { return null; }
    }

    // ====== RUTA SEGURA (JAVA) - IMPLEMENTACIÓN CON LLAMADA API ======

    private interface LocationReady { void ready(LatLng loc); }

    private void getMyLocation(LocationReady cb) {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, REQUEST_LOCATION);
            Toast.makeText(this, "Concede el permiso de ubicación e inténtalo de nuevo", Toast.LENGTH_SHORT).show();
            return;
        }
        fusedLocationClient.getLastLocation().addOnSuccessListener(this, loc -> {
            if (loc != null) cb.ready(new LatLng(loc.getLatitude(), loc.getLongitude()));
            else Toast.makeText(this, "No se pudo obtener tu ubicación", Toast.LENGTH_SHORT).show();
        });
    }

    private void mostrarDialogoRutaConSearchMarker(Marker marker) {
        new AlertDialog.Builder(this)
                .setTitle(marker.getTitle() != null ? marker.getTitle() : "Punto seleccionado")
                .setItems(new CharSequence[]{
                        "Ruta desde mi ubicación",
                        "Usar como origen",
                        "Usar como destino"
                }, (dialog, which) -> {
                    if (which == 0) { // mi ubicación -> marker
                        getMyLocation(me -> {
                            clearRoute();
                            originMarker = mMap.addMarker(new MarkerOptions()
                                    .position(me).title("Origen")
                                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)));
                            destMarker = mMap.addMarker(new MarkerOptions()
                                    .position(marker.getPosition()).title("Destino")
                                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)));
                            computeSafeRoute();
                        });
                    } else if (which == 1) { // origen
                        clearRoute();
                        originMarker = mMap.addMarker(new MarkerOptions()
                                .position(marker.getPosition()).title("Origen")
                                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)));
                        Toast.makeText(this, "Origen establecido. Mantén presionado en el mapa para elegir destino.", Toast.LENGTH_LONG).show();
                    } else if (which == 2) { // destino
                        if (originMarker == null) {
                            Toast.makeText(this, "Primero fija un origen (mantén presionado en el mapa o elige 'Usar como origen').", Toast.LENGTH_LONG).show();
                            return;
                        }
                        if (destMarker != null) destMarker.remove();
                        destMarker = mMap.addMarker(new MarkerOptions()
                                .position(marker.getPosition()).title("Destino")
                                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)));
                        computeSafeRoute();
                    }
                })
                .show();
    }

    // ⚠️ ESTE ES EL MÉTODO CLAVE ACTUALIZADO
    private void computeSafeRoute() {
        if (originMarker == null || destMarker == null) {
            Toast.makeText(this, "Selecciona origen y destino", Toast.LENGTH_SHORT).show();
            return;
        }

        // Borramos cualquier ruta anterior
        if (routePolyline != null) {
            routePolyline.remove();
            routePolyline = null;
        }

        LatLng start = originMarker.getPosition();
        LatLng end = destMarker.getPosition();

        Toast.makeText(this, "Calculando ruta segura...", Toast.LENGTH_LONG).show();

        // 1. Construir la URL de la solicitud a tu Backend de Python
        String url = BASE_URL_API + "/routes/safe" +
                "?start_lat=" + start.latitude +
                "&start_lon=" + start.longitude +
                "&end_lat=" + end.latitude +
                "&end_lon=" + end.longitude;

        // 2. Ejecutar la solicitud de red en un hilo separado (OkHttp)
        Request request = new Request.Builder().url(url).build();

        httpClient.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                // Se ejecuta si hay un error de red (no encuentra el servidor, etc.)
                new Handler(Looper.getMainLooper()).post(() ->
                        Toast.makeText(MapsActivity.this, "Error de conexión con el backend de rutas. Verifica el servidor Python. " + e.getMessage(), Toast.LENGTH_LONG).show()
                );
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                final String responseBody = response.body() != null ? response.body().string() : "{}";
                new Handler(Looper.getMainLooper()).post(() -> {

                    if (!response.isSuccessful()) {
                        Toast.makeText(MapsActivity.this, "Error en el cálculo de la ruta (" + response.code() + ")", Toast.LENGTH_LONG).show();
                        return;
                    }

                    // 3. Procesar la respuesta JSON del Backend de Python
                    try {
                        JSONObject json = new JSONObject(responseBody);
                        String status = json.optString("status", "OK");
                        String message = json.optString("message", "Ruta generada.");

                        if (status.equals("NO_ROUTE")) {
                            Toast.makeText(MapsActivity.this, "No se encontró una ruta viable.", Toast.LENGTH_LONG).show();
                            return;
                        }

                        String polylineEncoded = json.getString("polyline_encoded");

                        // 4. Decodificar la polyline usando PolyUtil (de la librería android-maps-utils)
                        List<LatLng> points = PolyUtil.decode(polylineEncoded);

                        // 5. Dibujar la ruta
                        drawRoute(points);
                        Toast.makeText(MapsActivity.this, message, Toast.LENGTH_LONG).show();

                        // 6. Si la ruta segura es mucho más larga (RN-08)
                        if (status.equals("TIME_OVERHEAD")) {
                            // Puedes agregar una alerta visual aquí, por ejemplo:
                            // routePolyline.setColor(Color.YELLOW);
                        }

                    } catch (JSONException e) {
                        Toast.makeText(MapsActivity.this, "Error al procesar la respuesta del servidor (JSON inválido).", Toast.LENGTH_LONG).show();
                        e.printStackTrace();
                    }
                });
            }
        });
    }

    private void drawRoute(List<LatLng> points) {
        if (mMap == null || points == null || points.isEmpty()) return;
        if (routePolyline != null) routePolyline.remove();

        // Color azul para la ruta segura
        routePolyline = mMap.addPolyline(new PolylineOptions()
                .addAll(points)
                .width(10f)
                .color(Color.BLUE));

        LatLngBounds.Builder b = new LatLngBounds.Builder();
        for (LatLng p : points) b.include(p);

        // Agregar un margen para que los marcadores no queden justo en el borde
        mMap.animateCamera(CameraUpdateFactory.newLatLngBounds(b.build(), 150));
    }

    private void clearRoute() {
        if (routePolyline != null) { routePolyline.remove(); routePolyline = null; }
        if (originMarker != null) { originMarker.remove(); originMarker = null; }
        if (destMarker != null)   { destMarker.remove();   destMarker   = null; }
    }

    // ====== Permisos ======
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_LOCATION && grantResults.length > 0 &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            centrarMiUbicacion();
        }
    }
}