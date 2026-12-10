// models/Finance/Remboursement.java
package org.erpklassup.erpklassup.models.Finance;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class Remboursement {
    private String idRemboursement;
    private String idEcole;
    private String idPaiementOrigine;
    private String idEleve;
    private String idAnnee;
    private String numeroRemboursement;
    private BigDecimal montant = BigDecimal.ZERO;
    private String modeRemboursement = "ESPECES";
    private String motif;
    private LocalDate dateRemboursement;
    private String statut = "VALIDE";
    private String accordePar;
    private long version = 1;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Remboursement() {}

    public String getIdRemboursement() { return idRemboursement; }
    public void setIdRemboursement(String v) { this.idRemboursement = v; }
    public String getIdEcole() { return idEcole; }
    public void setIdEcole(String v) { this.idEcole = v; }
    public String getIdPaiementOrigine() { return idPaiementOrigine; }
    public void setIdPaiementOrigine(String v) { this.idPaiementOrigine = v; }
    public String getIdEleve() { return idEleve; }
    public void setIdEleve(String v) { this.idEleve = v; }
    public String getIdAnnee() { return idAnnee; }
    public void setIdAnnee(String v) { this.idAnnee = v; }
    public String getNumeroRemboursement() { return numeroRemboursement; }
    public void setNumeroRemboursement(String v) { this.numeroRemboursement = v; }
    public BigDecimal getMontant() { return montant; }
    public void setMontant(BigDecimal v) { this.montant = v; }
    public String getModeRemboursement() { return modeRemboursement; }
    public void setModeRemboursement(String v) { this.modeRemboursement = v; }
    public String getMotif() { return motif; }
    public void setMotif(String v) { this.motif = v; }
    public LocalDate getDateRemboursement() { return dateRemboursement; }
    public void setDateRemboursement(LocalDate v) { this.dateRemboursement = v; }
    public String getStatut() { return statut; }
    public void setStatut(String v) { this.statut = v; }
    public String getAccordePar() { return accordePar; }
    public void setAccordePar(String v) { this.accordePar = v; }
    public long getVersion() { return version; }
    public void setVersion(long v) { this.version = v; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime v) { this.createdAt = v; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime v) { this.updatedAt = v; }
}