// models/Finance/TrancheTarification.java
package org.erpklassup.erpklassup.models.Finance;

import org.erpklassup.erpklassup.models.RBAC.BaseEntity;

import java.math.BigDecimal;
import java.time.LocalDate;

public class TrancheTarification extends BaseEntity {

    private String idEcole;
    private String idTarification;
    private int ordre = 1;
    private String libelle;
    private BigDecimal montant;
    private LocalDate dateEcheance;        // nullable uniquement en paiement unique

    public TrancheTarification() {
        super();
    }

    public TrancheTarification(String libelle, BigDecimal montant, LocalDate dateEcheance) {
        super();
        this.libelle = libelle;
        this.montant = montant;
        this.dateEcheance = dateEcheance;
    }

    public String getIdTrancheTarification() { return getId(); }
    public void setIdTrancheTarification(String id) { setId(id); }

    public String getIdEcole() { return idEcole; }
    public void setIdEcole(String idEcole) { this.idEcole = idEcole; }

    public String getIdTarification() { return idTarification; }
    public void setIdTarification(String idTarification) { this.idTarification = idTarification; }

    public int getOrdre() { return ordre; }
    public void setOrdre(int ordre) { this.ordre = ordre; }

    public String getLibelle() { return libelle; }
    public void setLibelle(String libelle) { this.libelle = libelle; }

    public BigDecimal getMontant() { return montant; }
    public void setMontant(BigDecimal montant) { this.montant = montant; }

    public LocalDate getDateEcheance() { return dateEcheance; }
    public void setDateEcheance(LocalDate dateEcheance) { this.dateEcheance = dateEcheance; }

    @Override
    public String toString() {
        return libelle != null ? libelle : "Tranche " + ordre;
    }
}