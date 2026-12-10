// models/Finance/Facture.java
package org.erpklassup.erpklassup.models.Finance;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Facture {
    private String idFacture;
    private String idEcole;
    private String idEleve;
    private String idAnnee;
    private String idInscription;
    private String numeroFacture;
    private LocalDate dateEmission;
    private LocalDate dateEcheance;
    private BigDecimal montantBrut = BigDecimal.ZERO;
    private BigDecimal montantRemise = BigDecimal.ZERO;
    private BigDecimal montantNet = BigDecimal.ZERO;
    private BigDecimal montantPaye = BigDecimal.ZERO;
    private String statut = "NON_PAYEE";
    private String emisPar;
    private String motifRemise;
    private String motifAnnulation;
    private LocalDateTime dateAnnulation;
    private String annulePar;
    private long version = 1;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    private final List<LigneFacture> lignes = new ArrayList<>();

    public Facture() {}

    public BigDecimal getReste() { return montantNet.subtract(montantPaye); }

    public String getIdFacture() { return idFacture; }
    public void setIdFacture(String v) { this.idFacture = v; }
    public String getIdEcole() { return idEcole; }
    public void setIdEcole(String v) { this.idEcole = v; }
    public String getIdEleve() { return idEleve; }
    public void setIdEleve(String v) { this.idEleve = v; }
    public String getIdAnnee() { return idAnnee; }
    public void setIdAnnee(String v) { this.idAnnee = v; }
    public String getIdInscription() { return idInscription; }
    public void setIdInscription(String v) { this.idInscription = v; }
    public String getNumeroFacture() { return numeroFacture; }
    public void setNumeroFacture(String v) { this.numeroFacture = v; }
    public LocalDate getDateEmission() { return dateEmission; }
    public void setDateEmission(LocalDate v) { this.dateEmission = v; }
    public LocalDate getDateEcheance() { return dateEcheance; }
    public void setDateEcheance(LocalDate v) { this.dateEcheance = v; }
    public BigDecimal getMontantBrut() { return montantBrut; }
    public void setMontantBrut(BigDecimal v) { this.montantBrut = v; }
    public BigDecimal getMontantRemise() { return montantRemise; }
    public void setMontantRemise(BigDecimal v) { this.montantRemise = v; }
    public BigDecimal getMontantNet() { return montantNet; }
    public void setMontantNet(BigDecimal v) { this.montantNet = v; }
    public BigDecimal getMontantPaye() { return montantPaye; }
    public void setMontantPaye(BigDecimal v) { this.montantPaye = v; }
    public String getStatut() { return statut; }
    public void setStatut(String v) { this.statut = v; }
    public String getEmisPar() { return emisPar; }
    public void setEmisPar(String v) { this.emisPar = v; }
    public String getMotifRemise() { return motifRemise; }
    public void setMotifRemise(String v) { this.motifRemise = v; }
    public String getMotifAnnulation() { return motifAnnulation; }
    public void setMotifAnnulation(String v) { this.motifAnnulation = v; }
    public LocalDateTime getDateAnnulation() { return dateAnnulation; }
    public void setDateAnnulation(LocalDateTime v) { this.dateAnnulation = v; }
    public String getAnnulePar() { return annulePar; }
    public void setAnnulePar(String v) { this.annulePar = v; }
    public long getVersion() { return version; }
    public void setVersion(long v) { this.version = v; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime v) { this.createdAt = v; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime v) { this.updatedAt = v; }
    public List<LigneFacture> getLignes() { return lignes; }
}