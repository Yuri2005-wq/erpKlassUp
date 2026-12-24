// models/Finance/Tarification.java
package org.erpklassup.erpklassup.models.Finance;

import org.erpklassup.erpklassup.models.RBAC.BaseEntity;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Tarification extends BaseEntity {

    private String idEcole;
    private String idNiveau;
    private String idFiliere;              // nullable : null = toutes filières
    private String idAnnee;
    private String idTypeFrais;
    private String typeInscriptionCible;   // TOUS | NOUVELLE | REINSCRIPTION | TRANSFERT
    private BigDecimal montant;
    private LocalDate dateEcheance;        // nullable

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

    public LocalDate getDateEcheance() { return dateEcheance; }
    public void setDateEcheance(LocalDate dateEcheance) { this.dateEcheance = dateEcheance; }

    @Override
    public String toString() {
        return "Tarification{id=" + getId() + ", montant=" + montant + "}";
    }
}