// models/Finance/TypeFrais.java
package org.erpklassup.erpklassup.models.Finance;

import java.time.LocalDateTime;

public class TypeFrais {
    private String idTypeFrais;
    private String idEcole;
    private String codeFrais;
    private String libelle;
    private String description;
    private String categorie;       // CategorieFrais.name()
    private String beneficiaire;    // Beneficiaire.name()
    private boolean estObligatoireInscription = true;
    private int ordreAffichage = 1;
    private long version = 1;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public TypeFrais() {}

    public String getIdTypeFrais() { return idTypeFrais; }
    public void setIdTypeFrais(String v) { this.idTypeFrais = v; }
    public String getIdEcole() { return idEcole; }
    public void setIdEcole(String v) { this.idEcole = v; }
    public String getCodeFrais() { return codeFrais; }
    public void setCodeFrais(String v) { this.codeFrais = v; }
    public String getLibelle() { return libelle; }
    public void setLibelle(String v) { this.libelle = v; }
    public String getDescription() { return description; }
    public void setDescription(String v) { this.description = v; }
    public String getCategorie() { return categorie; }
    public void setCategorie(String v) { this.categorie = v; }
    public String getBeneficiaire() { return beneficiaire; }
    public void setBeneficiaire(String v) { this.beneficiaire = v; }
    public boolean isEstObligatoireInscription() { return estObligatoireInscription; }
    public void setEstObligatoireInscription(boolean v) { this.estObligatoireInscription = v; }
    public int getOrdreAffichage() { return ordreAffichage; }
    public void setOrdreAffichage(int v) { this.ordreAffichage = v; }
    public long getVersion() { return version; }
    public void setVersion(long v) { this.version = v; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime v) { this.createdAt = v; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime v) { this.updatedAt = v; }
}