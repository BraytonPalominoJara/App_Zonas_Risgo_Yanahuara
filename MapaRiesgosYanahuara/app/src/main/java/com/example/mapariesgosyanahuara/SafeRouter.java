package com.example.mapariesgosyanahuara;

import androidx.annotation.NonNull;

import com.google.android.gms.maps.model.LatLng;
import com.google.maps.android.PolyUtil;
import com.google.maps.android.SphericalUtil;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

import okhttp3.*;

public class SafeRouter {

    public static class Incident {
        public final LatLng pos;
        public final double severity; // 1..5

        public Incident(LatLng pos, double severity) {
            this.pos = pos;
            this.severity = severity;
        }
    }

    public static class RouteResult {
        public final List<LatLng> path;
        public final double riskScore;

        public RouteResult(List<LatLng> path, double riskScore) {
            this.path = path;
            this.riskScore = riskScore;
        }
    }

    private final OkHttpClient http = new OkHttpClient();
    private final String apiKey;
    private final String baseUrl; // https://maps.googleapis.com
    private final String mode;    // "walking" o "driving"

    // Hiperparámetros del modelo de riesgo
    private final double sigmaMeters;     // extensión del riesgo
    private final double lambda;          // peso del riesgo
    private final double incidentRadius;  // radio para considerar “peligrosos”
    private final int maxIters;           // máx. desvíos (waypoints)
    private final double minImprove;      // mejora mínima para aceptar nueva ruta

    public SafeRouter(@NonNull String apiKey,
                      @NonNull String mode,
                      double sigmaMeters,
                      double lambda,
                      double incidentRadius,
                      int maxIters,
                      double minImprove) {
        this.apiKey = apiKey;
        this.mode = mode;
        this.baseUrl = "https://maps.googleapis.com";
        this.sigmaMeters = sigmaMeters;      // p.ej. 120
        this.lambda = lambda;                // p.ej. 1.7
        this.incidentRadius = incidentRadius; // p.ej. 400
        this.maxIters = maxIters;            // p.ej. 3
        this.minImprove = minImprove;        // p.ej. 0.1 (10%)
    }

    /* =================== API DIRECTIONS =================== */

    private RouteResult requestDirections(LatLng origin, LatLng dest, List<LatLng> waypoints, List<Incident> incidents) throws Exception {
        StringBuilder url = new StringBuilder(baseUrl + "/maps/api/directions/json?");
        url.append("origin=").append(origin.latitude).append(",").append(origin.longitude);
        url.append("&destination=").append(dest.latitude).append(",").append(dest.longitude);
        url.append("&mode=").append(mode);
        url.append("&alternatives=false");
        if (waypoints != null && !waypoints.isEmpty()) {
            url.append("&waypoints=optimize:true|");
            List<String> wp = new ArrayList<>();
            for (LatLng p : waypoints) {
                wp.add(p.latitude + "," + p.longitude);
            }
            url.append(URLEncoder.encode(String.join("|", wp), "UTF-8"));
        }
        url.append("&key=").append(apiKey);

        Request req = new Request.Builder().url(url.toString()).get().build();
        Response resp = http.newCall(req).execute();
        if (!resp.isSuccessful()) throw new IOException("HTTP " + resp.code());
        String body = resp.body() != null ? resp.body().string() : "";
        JSONObject o = new JSONObject(body);
        if (!"OK".equals(o.optString("status"))) {
            throw new IOException("Directions error: " + o.optString("status") + " / " + o.optString("error_message"));
        }
        JSONArray routes = o.getJSONArray("routes");
        if (routes.length() == 0) throw new IOException("Sin rutas");

        JSONObject best = routes.getJSONObject(0);
        String encoded = best.getJSONObject("overview_polyline").getString("points");
        List<LatLng> path = PolyUtil.decode(encoded);

        double risk = computeRisk(path, incidents);

        return new RouteResult(path, risk);
    }

    /* ================ RIESGO Y DESVÍO ================= */

    // Riesgo total de una polilínea
    private double computeRisk(List<LatLng> path, List<Incident> incidents) {
        if (path == null || path.isEmpty() || incidents == null || incidents.isEmpty()) return 0.0;
        double sum = 0.0;
        for (LatLng p : path) {
            double local = 0.0;
            for (Incident inc : incidents) {
                double d = SphericalUtil.computeDistanceBetween(p, inc.pos);
                if (d <= incidentRadius) {
                    local += inc.severity * Math.exp(-(d * d) / (2.0 * sigmaMeters * sigmaMeters));
                }
            }
            sum += (1.0 + lambda * local);
        }
        return sum / path.size(); // score promedio
    }

    // Encuentra incidente más "influyente" sobre la ruta (más grave y cercano)
    private Incident findWorstIncident(List<LatLng> path, List<Incident> incidents) {
        double bestScore = -1;
        Incident worst = null;
        for (Incident inc : incidents) {
            double minD = Double.MAX_VALUE;
            for (int i = 1; i < path.size(); i++) {
                double d = distancePointToSegment(inc.pos, path.get(i - 1), path.get(i));
                if (d < minD) minD = d;
            }
            // score = severidad * decaimiento gaussiano
            double score = inc.severity * Math.exp(-(minD * minD) / (2.0 * sigmaMeters * sigmaMeters));
            if (score > bestScore) { bestScore = score; worst = inc; }
        }
        return worst;
    }

    // Distancia punto-segmento (aprox esférico con SphericalUtil; suficiente para distancias cortas)
    private double distancePointToSegment(LatLng p, LatLng a, LatLng b) {
        // proyecto p sobre el segmento a-b y mido la distancia
        double headingAB = SphericalUtil.computeHeading(a, b);
        double ap = SphericalUtil.computeDistanceBetween(a, p);
        // punto que está a la misma proyección (puede salirse del segmento)
        LatLng proj = SphericalUtil.computeOffset(a, ap * Math.cos(Math.toRadians(headingDiff(a, b, p))), headingAB);
        // recorto a los extremos del segmento
        double da = SphericalUtil.computeDistanceBetween(proj, a);
        double db = SphericalUtil.computeDistanceBetween(proj, b);
        double ab = SphericalUtil.computeDistanceBetween(a, b);
        if (da > ab) proj = b;
        else if (db > ab) proj = a;
        return SphericalUtil.computeDistanceBetween(p, proj);
    }

    // diferencia de rumbos entre AP y AB
    private double headingDiff(LatLng a, LatLng b, LatLng p) {
        double hAB = SphericalUtil.computeHeading(a, b);
        double hAP = SphericalUtil.computeHeading(a, p);
        double d = hAP - hAB;
        while (d < -180) d += 360;
        while (d > 180) d -= 360;
        return d;
    }

    // Genera un waypoint de desvío alejando la ruta del incidente "worst"
    private LatLng makeDetourWaypoint(List<LatLng> path, Incident worst, double detourMeters) {
        // Busco el segmento más cercano al incidente
        int bestIdx = -1; double bestD = Double.MAX_VALUE;
        for (int i = 1; i < path.size(); i++) {
            double d = distancePointToSegment(worst.pos, path.get(i - 1), path.get(i));
            if (d < bestD) { bestD = d; bestIdx = i; }
        }
        if (bestIdx < 1) return null;

        LatLng a = path.get(bestIdx - 1);
        LatLng b = path.get(bestIdx);

        // punto medio del segmento
        LatLng mid = SphericalUtil.interpolate(a, b, 0.5);
        // Rumbo del segmento
        double heading = SphericalUtil.computeHeading(a, b);

        // Dos candidatos perpendiculares: +90 y -90
        LatLng c1 = SphericalUtil.computeOffset(mid, detourMeters, heading + 90);
        LatLng c2 = SphericalUtil.computeOffset(mid, detourMeters, heading - 90);

        // Elige el que se aleje más del incidente
        double d1 = SphericalUtil.computeDistanceBetween(c1, worst.pos);
        double d2 = SphericalUtil.computeDistanceBetween(c2, worst.pos);

        return (d1 > d2) ? c1 : c2;
    }

    /* =================== API PÚBLICA =================== */

    public RouteResult findSafeRoute(LatLng origin, LatLng dest, List<Incident> incidents) throws Exception {
        // 1) ruta base
        RouteResult best = requestDirections(origin, dest, new ArrayList<>(), incidents);

        // 2) iterar desvíos si riesgo alto
        List<LatLng> waypoints = new ArrayList<>();
        double lastRisk = best.riskScore;

        for (int it = 0; it < maxIters; it++) {
            Incident worst = findWorstIncident(best.path, incidents);
            if (worst == null) break;

            // si está "lejos", no forzamos desvío
            double minD = Double.MAX_VALUE;
            for (int i = 1; i < best.path.size(); i++) {
                double d = distancePointToSegment(worst.pos, best.path.get(i - 1), best.path.get(i));
                if (d < minD) minD = d;
            }
            if (minD > incidentRadius * 0.75) break;

            LatLng wp = makeDetourWaypoint(best.path, worst, incidentRadius * 0.8);
            if (wp == null) break;
            waypoints.add(wp);

            RouteResult candidate = requestDirections(origin, dest, waypoints, incidents);

            // ¿mejora suficiente?
            double improve = (lastRisk - candidate.riskScore) / Math.max(1e-6, lastRisk);
            if (improve >= minImprove) {
                best = candidate;
                lastRisk = candidate.riskScore;
            } else {
                // si no mejora, probamos un desvío menos agresivo (o cortamos)
                if (it == maxIters - 1) break;
            }
        }
        return best;
    }
}
