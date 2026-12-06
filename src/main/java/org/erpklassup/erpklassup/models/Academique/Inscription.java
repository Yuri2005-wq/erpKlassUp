package org.erpklassup.erpklassup.models.Academique;

import org.erpklassup.erpklassup.models.RBAC.BaseEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class Inscription extends BaseEntity {

    private String idEcole;
    private String idEleve;
    private String idAnnee;

    // --- Vœux ---
    private String idNiveauDemande;
    private String idFiliereDemandee;
    private String idClasse;

    // --- Identification & Typologie ---
    private String numeroInscription;
    private String typeInscription;
    private String canalInscription;
    private boolean estRedoublant;

    // --- NOUVEAUX CHAMPS (Ex-Inscription & Élève) ---
    private String regime;
    private boolean transportScolaire;
    private boolean cantine;
    private String numeroExeat;
    private String motifTransfert;
    private LocalDate dateDelivranceActe;

    // --- Cycle de vie ---
    private LocalDateTime dateInscription;
    private String statut;
    private boolean estDossierComplet;
    private String piecesManquantes;
    private String motifRejetOuAnnulation;

    // --- Suivi financier ---
    private BigDecimal remiseAccordee;
    private String motifRemise;
    private String idParentDemandeur;
    private String validePar;
    private LocalDateTime dateValidation;

    // ============================================================
    // GETTERS / SETTERS
    // ============================================================

    public String getIdInscription() { return getId(); }
    public void setIdInscription(String id) { setId(id); }

    public String getIdEcole() { return idEcole; }
    public void setIdEcole(String idEcole) { this.idEcole = idEcole; }

    public String getIdEleve() { return idEleve; }
    public void setIdEleve(String idEleve) { this.idEleve = idEleve; }

    public String getIdAnnee() { return idAnnee; }
    public void setIdAnnee(String idAnnee) { this.idAnnee = idAnnee; }

    public String getIdNiveauDemande() { return idNiveauDemande; }
    public void setIdNiveauDemande(String idNiveauDemande) { this.idNiveauDemande = idNiveauDemande; }

    public String getIdFiliereDemandee() { return idFiliereDemandee; }
    public void setIdFiliereDemandee(String idFiliereDemandee) { this.idFiliereDemandee = idFiliereDemandee; }

    public String getIdClasse() { return idClasse; }
    public void setIdClasse(String idClasse) { this.idClasse = idClasse; }

    public String getNumeroInscription() { return numeroInscription; }
    public void setNumeroInscription(String numeroInscription) { this.numeroInscription = numeroInscription; }

    public String getTypeInscription() { return typeInscription; }
    public void setTypeInscription(String typeInscription) { this.typeInscription = typeInscription; }

    public String getCanalInscription() { return canalInscription; }
    public void setCanalInscription(String canalInscription) { this.canalInscription = canalInscription; }

    public boolean isEstRedoublant() { return estRedoublant; }
    public void setEstRedoublant(boolean estRedoublant) { this.estRedoublant = estRedoublant; }

    // --- NOUVEAUX CHAMPS ---
    public String getRegime() { return regime; }
    public void setRegime(String regime) { this.regime = regime; }

    public boolean isTransportScolaire() { return transportScolaire; }
    public void setTransportScolaire(boolean transportScolaire) { this.transportScolaire = transportScolaire; }

    public boolean isCantine() { return cantine; }
    public void setCantine(boolean cantine) { this.cantine = cantine; }

    public String getNumeroExeat() { return numeroExeat; }
    public void setNumeroExeat(String numeroExeat) { this.numeroExeat = numeroExeat; }

    public String getMotifTransfert() { return motifTransfert; }
    public void setMotifTransfert(String motifTransfert) { this.motifTransfert = motifTransfert; }

    public LocalDate getDateDelivranceActe() { return dateDelivranceActe; }
    public void setDateDelivranceActe(LocalDate dateDelivranceActe) { this.dateDelivranceActe = dateDelivranceActe; }

    // --- Cycle de vie ---
    public LocalDateTime getDateInscription() { return dateInscription; }
    public void setDateInscription(LocalDateTime dateInscription) { this.dateInscription = dateInscription; }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }

    public boolean isEstDossierComplet() { return estDossierComplet; }
    public void setEstDossierComplet(boolean estDossierComplet) { this.estDossierComplet = estDossierComplet; }

    public String getPiecesManquantes() { return piecesManquantes; }
    public void setPiecesManquantes(String piecesManquantes) { this.piecesManquantes = piecesManquantes; }

    public String getMotifRejetOuAnnulation() { return motifRejetOuAnnulation; }
    public void setMotifRejetOuAnnulation(String motifRejetOuAnnulation) { this.motifRejetOuAnnulation = motifRejetOuAnnulation; }

    // --- Suivi financier ---
    public BigDecimal getRemiseAccordee() { return remiseAccordee; }
    public void setRemiseAccordee(BigDecimal remiseAccordee) { this.remiseAccordee = remiseAccordee; }

    public String getMotifRemise() { return motifRemise; }
    public void setMotifRemise(String motifRemise) { this.motifRemise = motifRemise; }

    public String getIdParentDemandeur() { return idParentDemandeur; }
    public void setIdParentDemandeur(String idParentDemandeur) { this.idParentDemandeur = idParentDemandeur; }

    public String getValidePar() { return validePar; }
    public void setValidePar(String validePar) { this.validePar = validePar; }

    public LocalDateTime getDateValidation() { return dateValidation; }
    public void setDateValidation(LocalDateTime dateValidation) { this.dateValidation = dateValidation; }
}