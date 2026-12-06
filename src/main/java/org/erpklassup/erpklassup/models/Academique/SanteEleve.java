package org.erpklassup.erpklassup.models.Academique;

import org.erpklassup.erpklassup.models.RBAC.BaseEntity;

public class SanteEleve extends BaseEntity {
    private String idEcole;
    private String idEleve;
    private String groupeSanguin;
    private String allergies;
    private String maladiesChroniques;
    private String urgenceNom;
    private String urgenceTelephone;

    public String getIdSante() { return getId(); }
    public void setIdSante(String id) { setId(id); }

    public String getIdEcole() { return idEcole; }
    public void setIdEcole(String idEcole) { this.idEcole = idEcole; }

    public String getIdEleve() { return idEleve; }
    public void setIdEleve(String idEleve) { this.idEleve = idEleve; }

    public String getGroupeSanguin() { return groupeSanguin; }
    public void setGroupeSanguin(String v) { this.groupeSanguin = v; }

    public String getAllergies() { return allergies; }
    public void setAllergies(String v) { this.allergies = v; }

    public String getMaladiesChroniques() { return maladiesChroniques; }
    public void setMaladiesChroniques(String v) { this.maladiesChroniques = v; }

    public String getUrgenceNom() { return urgenceNom; }
    public void setUrgenceNom(String v) { this.urgenceNom = v; }

    public String getUrgenceTelephone() { return urgenceTelephone; }
    public void setUrgenceTelephone(String v) { this.urgenceTelephone = v; }
}