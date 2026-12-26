// models/Finance/Tarification.java
package org.erpklassup.erpklassup.models.Finance;

import org.erpklassup.erpklassup.models.RBAC.BaseEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class Tarification extends BaseEntity {

    private String idEcole;
    private String idNiveau;
    private String idFiliere;              // nullable : null = toutes filières
    private String idAnnee;
    private String idTypeFrais;
    private String typeInscriptionCible;   // TOUS | NOUVELLE | REINSCRIPTION | TRANSFERT
    private BigDecimal montant;
    private List<TrancheTarification> tranches = new ArrayList<>();

    public Tarification() {
        super();
        this.typeInscriptionCible = "TOUS";
    }

    // --- Accesseurs id (héritage BaseEntity) ---
    public String getIdTarification() { return getId(); }
    public void setIdTarification(String idTarification) { setId(idTarification); }

    public String getIdEcole() { return idEcole; }
    public void setIdEcole(String idEcole) { this.idEcole = idEcole; }

    public String getIdNiveau() { return idNiveau; }
    public void setIdNiveau(String idNiveau) { this.idNiveau = idNiveau; }

    public String getIdFiliere() { return idFiliere; }
    public void setIdFiliere(String idFiliere) { this.idFiliere = idFiliere; }

    public String getIdAnnee() { return idAnnee; }
    public void setIdAnnee(String idAnnee) { this.idAnnee = idAnnee; }

    public String getIdTypeFrais() { return idTypeFrais; }
    public void setIdTypeFrais(String idTypeFrais) { this.idTypeFrais = idTypeFrais; }

    public String getTypeInscriptionCible() { return typeInscriptionCible; }
    public void setTypeInscriptionCible(String typeInscriptionCible) {
        this.typeInscriptionCible = typeInscriptionCible;
    }

    public BigDecimal getMontant() { return montant; }
    public void setMontant(BigDecimal montant) { this.montant = montant; }

    public List<TrancheTarification> getTranches() { return tranches; }
    public void setTranches(List<TrancheTarification> tranches) {
        this.tranches = tranches != null ? new ArrayList<>(tranches) : new ArrayList<>();
    }

    public boolean estPaiementUnique() { return tranches.size() == 1; }

    /** Paiement unique : conserve la première tranche existante (et son identifiant). */
    public void definirPaiementUnique(LocalDate dateEcheance) {
        TrancheTarification tr = tranches.isEmpty()
                ? new TrancheTarification() : tranches.get(0);
        tr.setLibelle("Paiement unique");
        tr.setMontant(montant);
        tr.setDateEcheance(dateEcheance);
        tranches = new ArrayList<>(List.of(tr));
    }

    /** Texte court pour les tableaux et les fiches. */
    public String resumeEcheance() {
        if (tranches.isEmpty()) return "—";
        LocalDate date = tranches.get(0).getDateEcheance();
        String texte = date != null
                ? date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) : null;
        if (estPaiementUnique()) return texte != null ? texte : "—";
        return tranches.size() + " tranches" + (texte != null ? ", dès le " + texte : "");
    }

    @Override
    public String toString() {
        return "Tarification{id=" + getId() + ", montant=" + montant + "}";
    }
}