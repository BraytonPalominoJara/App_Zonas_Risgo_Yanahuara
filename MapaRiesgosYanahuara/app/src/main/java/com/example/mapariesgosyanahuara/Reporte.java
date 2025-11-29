package com.example.mapariesgosyanahuara;

public class Reporte {
    private String tipo;
    private String severidad;
    private String fecha;
    private String hora;
    private String latitud;
    private String longitud;
    private String descripcion;
    private String fotoUrl;

    public Reporte() { } // Constructor vacío requerido por Firestore

    public Reporte(String tipo, String severidad, String fecha, String hora,
                   String latitud, String longitud, String descripcion, String fotoUrl) {
        this.tipo = tipo;
        this.severidad = severidad;
        this.fecha = fecha;
        this.hora = hora;
        this.latitud = latitud;
        this.longitud = longitud;
        this.descripcion = descripcion;
        this.fotoUrl = fotoUrl;
    }

    // Getters y Setters
    public String getTipo() { return tipo; }
    public String getSeveridad() { return severidad; }
    public String getFecha() { return fecha; }
    public String getHora() { return hora; }
    public String getLatitud() { return latitud; }
    public String getLongitud() { return longitud; }
    public String getDescripcion() { return descripcion; }
    public String getFotoUrl() { return fotoUrl; }

    public void setTipo(String tipo) { this.tipo = tipo; }
    public void setSeveridad(String severidad) { this.severidad = severidad; }
    public void setFecha(String fecha) { this.fecha = fecha; }
    public void setHora(String hora) { this.hora = hora; }
    public void setLatitud(String latitud) { this.latitud = latitud; }
    public void setLongitud(String longitud) { this.longitud = longitud; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public void setFotoUrl(String fotoUrl) { this.fotoUrl = fotoUrl; }
}
