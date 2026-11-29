package com.danielcarpio.tucosecha.model;

import com.google.firebase.Timestamp;

public class Mensaje {
    private String id;
    private String remitenteId;
    private String remitenteNombre;
    private String texto;
    private Timestamp fecha;

    public Mensaje() {}

    public Mensaje(String id, String remitenteId, String remitenteNombre, String texto, Timestamp fecha) {
        this.id = id;
        this.remitenteId = remitenteId;
        this.remitenteNombre = remitenteNombre;
        this.texto = texto;
        this.fecha = fecha;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getRemitenteId() { return remitenteId; }
    public void setRemitenteId(String remitenteId) { this.remitenteId = remitenteId; }
    public String getRemitenteNombre() { return remitenteNombre; }
    public void setRemitenteNombre(String remitenteNombre) { this.remitenteNombre = remitenteNombre; }
    public String getTexto() { return texto; }
    public void setTexto(String texto) { this.texto = texto; }
    public Timestamp getFecha() { return fecha; }
    public void setFecha(Timestamp fecha) { this.fecha = fecha; }
}
