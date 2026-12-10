// models/Finance/LigneFacture.java
package org.erpklassup.erpklassup.models.Finance;

import java.math.BigDecimal;
import java.time.LocalDate;

public class LigneFacture {
    private String idLigneFacture;
    private String idEcole;
    private String idFacture;
    private String idTypeFrais;
    private String libelle;
    private BigDecimal montant = BigDecimal.ZERO;
    private LocalDate dateEcheance;
    private long version = 1;

    // Non persisté : montant déjà imputé (calculé par jointure pour l'affichage)
    private BigDecimal montantImpute = BigDecimal.ZERO;

    public LigneFacture() {}

    public BigDecimal getReste() { return montant.subtract(montantImpute); }

    public String getIdLigneFacture() { return idLigneFacture; }
    public void setIdLigneFacture(String v) { this.idLigneFacture = v; }
    public String getIdEcole() { return idEcole; }
    public void setIdEcole(String v) { this.idEcole = v; }
    public String getIdFacture() { return idFacture; }
    public void setIdFacture(String v) { this.idFacture = v; }
    public String getIdTypeFrais() { return idTypeFrais; }
    public void setIdTypeFrais(String v) { this.idTypeFrais = v; }
    public String getLibelle() { return libelle; }
    public void setLibelle(String v) { this.libelle = v; }
    public BigDecimal getMontant() { return montant; }
    public void setMontant(BigDecimal v) { this.montant = v; }
    public LocalDate getDateEcheance() { return dateEcheance; }
    public void setDateEcheance(LocalDate v) { this.dateEcheance = v; }
    public long getVersion() { return version; }
    public void setVersion(long v) { this.version = v; }
    public BigDecimal getMontantImpute() { return montantImpute; }
    public void setMontantImpute(BigDecimal v) { this.montantImpute = v; }
}