// models/Finance/Paiement.java
package org.erpklassup.erpklassup.models.Finance;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Paiement {
    private String idPaiement;
    private String idEcole;
    private String idEleve;
    private String idParentPayeur;
    private String idAnnee;
    private String numeroRecu;
    private BigDecimal montantTotal = BigDecimal.ZERO;
    private String modePaiement = "ESPECES";
    private String operateurMobile;
    private String referencePaiement;
    private LocalDateTime datePaiement;
    private String encaissePar;
    private String statut = "VALIDE";
    private LocalDateTime dateAnnulation;
    private String annulePar;
    private String motifAnnulation;
    private long version = 1;

    private final List<LignePaiement> lignes = new ArrayList<>();

    public Paiement() {}

    public String getIdPaiement() { return idPaiement; }
    public void setIdPaiement(String v) { this.idPaiement = v; }
    public String getIdEcole() { return idEcole; }
    public void setIdEcole(String v) { this.idEcole = v; }
    public String getIdEleve() { return idEleve; }
    public void setIdEleve(String v) { this.idEleve = v; }
    public String getIdParentPayeur() { return idParentPayeur; }
    public void setIdParentPayeur(String v) { this.idParentPayeur = v; }
    public String getIdAnnee() { return idAnnee; }
    public void setIdAnnee(String v) { this.idAnnee = v; }
    public String getNumeroRecu() { return numeroRecu; }
    public void setNumeroRecu(String v) { this.numeroRecu = v; }
    public BigDecimal getMontantTotal() { return montantTotal; }
    public void setMontantTotal(BigDecimal v) { this.montantTotal = v; }
    public String getModePaiement() { return modePaiement; }
    public void setModePaiement(String v) { this.modePaiement = v; }
    public String getOperateurMobile() { return operateurMobile; }
    public void setOperateurMobile(String v) { this.operateurMobile = v; }
    public String getReferencePaiement() { return referencePaiement; }
    public void setReferencePaiement(String v) { this.referencePaiement = v; }
    public LocalDateTime getDatePaiement() { return datePaiement; }
    public void setDatePaiement(LocalDateTime v) { this.datePaiement = v; }
    public String getEncaissePar() { return encaissePar; }
    public void setEncaissePar(String v) { this.encaissePar = v; }
    public String getStatut() { return statut; }
    public void setStatut(String v) { this.statut = v; }
    public LocalDateTime getDateAnnulation() { return dateAnnulation; }
    public void setDateAnnulation(LocalDateTime v) { this.dateAnnulation = v; }
    public String getAnnulePar() { return annulePar; }
    public void setAnnulePar(String v) { this.annulePar = v; }
    public String getMotifAnnulation() { return motifAnnulation; }
    public void setMotifAnnulation(String v) { this.motifAnnulation = v; }
    public long getVersion() { return version; }
    public void setVersion(long v) { this.version = v; }
    public List<LignePaiement> getLignes() { return lignes; }
}