// models/Finance/TypeFrais.java
package org.erpklassup.erpklassup.models.Finance;

import org.erpklassup.erpklassup.models.RBAC.BaseEntity;

public class TypeFrais extends BaseEntity {

    private String idEcole;
    private String codeFrais;
    private String libelle;
    private String description;
    private String categorie;       // CategorieFrais.name()
    private String beneficiaire;    // Beneficiaire.name()
    private boolean estObligatoireInscription = true;
    private int ordreAffichage = 1;

    public TypeFrais() {
        super();
        this.estObligatoireInscription = true;
        this.ordreAffichage = 1;
    }

    // --- Accesseurs id (héritage BaseEntity) ---
    public String getIdTypeFrais() { return getId(); }
    public void setIdTypeFrais(String idTypeFrais) { setId(idTypeFrais); }

    public String getIdEcole() { return idEcole; }
    public void setIdEcole(String idEcole) { this.idEcole = idEcole; }

    public String getCodeFrais() { return codeFrais; }
    public void setCodeFrais(String codeFrais) { this.codeFrais = codeFrais; }

    public String getLibelle() { return libelle; }
    public void setLibelle(String libelle) { this.libelle = libelle; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCategorie() { return categorie; }
    public void setCategorie(String categorie) { this.categorie = categorie; }

    public String getBeneficiaire() { return beneficiaire; }
    public void setBeneficiaire(String beneficiaire) { this.beneficiaire = beneficiaire; }

    public boolean isEstObligatoireInscription() { return estObligatoireInscription; }
    public void setEstObligatoireInscription(boolean estObligatoireInscription) {
        this.estObligatoireInscription = estObligatoireInscription;
    }

    public int getOrdreAffichage() { return ordreAffichage; }
    public void setOrdreAffichage(int ordreAffichage) { this.ordreAffichage = ordreAffichage; }

    @Override
    public String toString() {
        return libelle != null ? libelle : codeFrais;
    }
}