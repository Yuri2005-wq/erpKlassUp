package org.erpklassup.erpklassup.models.Academique;

import org.erpklassup.erpklassup.models.RBAC.BaseEntity;
import java.time.LocalDate;

public class DocumentEleve extends BaseEntity {
    private String idEcole;
    private String idEleve;
    private String typeDocument;  // ACTE_NAISSANCE, PHOTO, BULLETIN_TRANSFERT, CERTIFICAT_MEDICAL, PIECE_TUTEUR...
    private String cheminFichier;
    private LocalDate dateDepot;

    public String getIdDocument() { return getId(); }
    public void setIdDocument(String id) { setId(id); }

    public String getIdEcole() { return idEcole; }
    public void setIdEcole(String idEcole) { this.idEcole = idEcole; }

    public String getIdEleve() { return idEleve; }
    public void setIdEleve(String idEleve) { this.idEleve = idEleve; }

    public String getTypeDocument() { return typeDocument; }
    public void setTypeDocument(String v) { this.typeDocument = v; }

    public String getCheminFichier() { return cheminFichier; }
    public void setCheminFichier(String v) { this.cheminFichier = v; }

    public LocalDate getDateDepot() { return dateDepot; }
    public void setDateDepot(LocalDate v) { this.dateDepot = v; }
}