// models/Finance/LignePaiement.java
package org.erpklassup.erpklassup.models.Finance;

import java.math.BigDecimal;

public class LignePaiement {
    private String idLignePaiement;
    private String idEcole;
    private String idPaiement;
    private String idLigneFacture; // null = avance
    private String idTypeFrais;
    private BigDecimal montant = BigDecimal.ZERO;
    private long version = 1;

    public LignePaiement() {}

    public LignePaiement(String idTypeFrais, String idLigneFacture, BigDecimal montant) {
        this.idTypeFrais = idTypeFrais;
        this.idLigneFacture = idLigneFacture;
        this.montant = montant;
    }

    public boolean estAvance() { return idLigneFacture == null; }

    public String getIdLignePaiement() { return idLignePaiement; }
    public void setIdLignePaiement(String v) { this.idLignePaiement = v; }
    public String getIdEcole() { return idEcole; }
    public void setIdEcole(String v) { this.idEcole = v; }
    public String getIdPaiement() { return idPaiement; }
    public void setIdPaiement(String v) { this.idPaiement = v; }
    public String getIdLigneFacture() { return idLigneFacture; }
    public void setIdLigneFacture(String v) { this.idLigneFacture = v; }
    public String getIdTypeFrais() { return idTypeFrais; }
    public void setIdTypeFrais(String v) { this.idTypeFrais = v; }
    public BigDecimal getMontant() { return montant; }
    public void setMontant(BigDecimal v) { this.montant = v; }
    public long getVersion() { return version; }
    public void setVersion(long v) { this.version = v; }
}