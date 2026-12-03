package org.erpklassup.erpklassup.models.Academique;

import org.erpklassup.erpklassup.models.BaseEntity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Représente une inscription d'un élève dans une classe pour une année scolaire donnée.
 *
 * Cette entité couvre les deux canaux :
 *   - PRESENTIEL : saisie par la secrétaire (canal par défaut)
 *   - EN_LIGNE_PARENT : pré-inscription soumise par le parent (à valider par l'école)
 *
 * Cycle de vie (colonne statut) :
 *   PRE_INSCRIT → DOSSIER_INCOMPLET → EN_ATTENTE_PAIEMENT → INSCRIT
 *                                  ↘ REJETEE / ABANDON / TRANSFERE
 */
public class Inscription extends BaseEntity {

    private String idEcole;
    private String idEleve;
    private String idAnnee;

    // --- Vœux (pré-inscription) ---
    private String idNiveauDemande;
    private String idFiliereDemandee;
    private String idClasse; // NULL tant que la pré-inscription n'est pas validée

    // --- Identification & typologie ---
    private String numeroInscription;
    private String typeInscription;   // NOUVELLE, REINSCRIPTION, TRANSFERT
    private String canalInscription;  // PRESENTIEL, EN_LIGNE_PARENT
    private boolean estRedoublant;

    // --- Cycle de vie ---
    private LocalDateTime dateInscription;
    private String statut; // PRE_INSCRIT, DOSSIER_INCOMPLET, EN_ATTENTE_PAIEMENT, INSCRIT, REJETEE, ABANDON, TRANSFERE
    private boolean estDossierComplet;
    private String piecesManquantes;
    private String motifRejetOuAnnulation;

    // --- Suivi financier & validation ---
    private BigDecimal remiseAccordee;
    private String motifRemise;
    private String idParentDemandeur; // Renseigné si canal = EN_LIGNE_PARENT
    private String validePar;         // Utilisateur (secrétaire/censeur) ayant validé
    private LocalDateTime dateValidation;

    // ============================================================
    // Getters / Setters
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

    // ============================================================
    // Helpers métier
    // ============================================================

    /** Vrai si l'inscription est validée et active. */
    public boolean estActive() {
        return "INSCRIT".equals(statut) || "DOSSIER_INCOMPLET".equals(statut);
    }

    /** Vrai si la pré-inscription attend la validation de l'école. */
    public boolean estEnAttenteValidation() {
        return "PRE_INSCRIT".equals(statut) || "EN_ATTENTE_PAIEMENT".equals(statut);
    }

    /** Vrai si le dossier est rejeté ou abandonné. */
    public boolean estTerminee() {
        return "REJETEE".equals(statut) || "ABANDON".equals(statut) || "TRANSFERE".equals(statut);
    }

    @Override
    public String toString() {
        return "Inscription{" +
                "numero='" + numeroInscription + '\'' +
                ", statut='" + statut + '\'' +
                ", type='" + typeInscription + '\'' +
                '}';
    }
}