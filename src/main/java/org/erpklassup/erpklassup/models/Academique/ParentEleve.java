package org.erpklassup.erpklassup.models.Academique;

import org.erpklassup.erpklassup.models.RBAC.BaseEntity;

public class ParentEleve extends BaseEntity {
    private String idEcole;
    private String idParent;
    private String idEleve;

    private String lienParente;               // PERE, MERE, TUTEUR, ONCLE, TANTE, GRAND_PARENT, EMPLOYEUR, AUTRE
    private boolean estContactPrincipal;
    private boolean estResponsableFinancier;  // payeur principal
    private boolean estResponsableLegal;
    private boolean estContactUrgence;
    private boolean peutRecuperer;            // autorisé à récupérer l'élève

    public String getIdParentEleve() { return getId(); }
    public void setIdParentEleve(String id) { setId(id); }

    public String getIdEcole() { return idEcole; }
    public void setIdEcole(String idEcole) { this.idEcole = idEcole; }

    public String getIdParent() { return idParent; }
    public void setIdParent(String idParent) { this.idParent = idParent; }

    public String getIdEleve() { return idEleve; }
    public void setIdEleve(String idEleve) { this.idEleve = idEleve; }

    public String getLienParente() { return lienParente; }
    public void setLienParente(String lienParente) { this.lienParente = lienParente; }

    public boolean isEstContactPrincipal() { return estContactPrincipal; }
    public void setEstContactPrincipal(boolean v) { this.estContactPrincipal = v; }

    public boolean isEstResponsableFinancier() { return estResponsableFinancier; }
    public void setEstResponsableFinancier(boolean v) { this.estResponsableFinancier = v; }

    public boolean isEstResponsableLegal() { return estResponsableLegal; }
    public void setEstResponsableLegal(boolean v) { this.estResponsableLegal = v; }

    public boolean isEstContactUrgence() { return estContactUrgence; }
    public void setEstContactUrgence(boolean v) { this.estContactUrgence = v; }

    public boolean isPeutRecuperer() { return peutRecuperer; }
    public void setPeutRecuperer(boolean v) { this.peutRecuperer = v; }
}