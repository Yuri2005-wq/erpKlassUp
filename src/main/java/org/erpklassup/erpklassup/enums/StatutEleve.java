package org.erpklassup.erpklassup.enums;

public enum StatutEleve {
    ACTIF("Actif"),
    SUSPENDU("Suspendu"),
    SORTI("Sorti"),
    DIPLOME("Diplômé"),
    ABANDON("Abandon");

    private final String libelle;
    StatutEleve(String libelle) { this.libelle = libelle; }
    public String getLibelle() { return libelle; }
}