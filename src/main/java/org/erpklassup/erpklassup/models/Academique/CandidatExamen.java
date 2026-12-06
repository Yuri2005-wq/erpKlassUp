package org.erpklassup.erpklassup.models.Academique;

import org.erpklassup.erpklassup.models.RBAC.BaseEntity;

public class CandidatExamen extends BaseEntity {
    private String idEcole;
    private String idEleve;
    private String idAnnee;
    private String typeExamen; // CEP, FSLC, BEPC, GCE_OL, PROBATOIRE, GCE_AL, BAC
    private String numeroTable;
    private String resultat;   // ADMIS, AJOURNE
    private String mention;

    public String getIdCandidat() { return getId(); }
    public void setIdCandidat(String id) { setId(id); }

    public String getIdEcole() { return idEcole; }
    public void setIdEcole(String idEcole) { this.idEcole = idEcole; }

    public String getIdEleve() { return idEleve; }
    public void setIdEleve(String idEleve) { this.idEleve = idEleve; }

    public String getIdAnnee() { return idAnnee; }
    public void setIdAnnee(String idAnnee) { this.idAnnee = idAnnee; }

    public String getTypeExamen() { return typeExamen; }
    public void setTypeExamen(String v) { this.typeExamen = v; }

    public String getNumeroTable() { return numeroTable; }
    public void setNumeroTable(String v) { this.numeroTable = v; }

    public String getResultat() { return resultat; }
    public void setResultat(String v) { this.resultat = v; }

    public String getMention() { return mention; }
    public void setMention(String v) { this.mention = v; }
}