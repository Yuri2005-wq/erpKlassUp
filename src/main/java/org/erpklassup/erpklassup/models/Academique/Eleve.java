package org.erpklassup.erpklassup.models.Academique;

import org.erpklassup.erpklassup.models.RBAC.BaseEntity;
import java.time.LocalDate;

public class Eleve extends BaseEntity {
    private String idEcole;
    private String idUtilisateur; // Peut être null
    private String matricule;
    private String nom;
    private String prenom;
    private String sexe;
    private LocalDate dateNaissance;
    private String lieuNaissance;
    private String nationalite;
    private String adresse;
    private String photoPath;

    // --- État civil ---
    private String numeroActeNaissance;
    private String centreEtatCivil;
    private String numeroJugementSupletif;

    // --- Famille ---
    // DEUX_PARENTS, PERE_SEUL, MERE_SEULE, ORPHELIN_PERE, ORPHELIN_MERE, ORPHELIN_DOUBLE, TUTEUR
    private String situationFamiliale;

    // --- Provenance ---
    private String ancienneEcole;
    private Double noteBulletinAncienneEcole;

    // --- Cycle de vie ---
    private String statusEleve;    // Actif, Sorti, Suspendu...
    private LocalDate dateInscription;
    private LocalDate dateSortie;
    private String typeSortie;     // TRANSFERT, ABANDON, EXCLUSION, DECES, FIN_CYCLE
    private String motifSortie;

    public Eleve() {
        super();
        this.nationalite = "Camerounaise";
        this.statusEleve = "Actif";
    }

    // --- Accesseurs de base (héritage BaseEntity) ---
    public String getIdEleve() { return getId(); }
    public void setIdEleve(String idEleve) { setId(idEleve); }

    public String getIdEcole() { return idEcole; }
    public void setIdEcole(String idEcole) { this.idEcole = idEcole; }

    public String getIdUtilisateur() { return idUtilisateur; }
    public void setIdUtilisateur(String idUtilisateur) { this.idUtilisateur = idUtilisateur; }

    public String getMatricule() { return matricule; }
    public void setMatricule(String matricule) { this.matricule = matricule; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }

    public String getSexe() { return sexe; }
    public void setSexe(String sexe) { this.sexe = sexe; }

    public LocalDate getDateNaissance() { return dateNaissance; }
    public void setDateNaissance(LocalDate dateNaissance) { this.dateNaissance = dateNaissance; }

    public String getLieuNaissance() { return lieuNaissance; }
    public void setLieuNaissance(String lieuNaissance) { this.lieuNaissance = lieuNaissance; }

    public String getNationalite() { return nationalite; }
    public void setNationalite(String nationalite) { this.nationalite = nationalite; }

    public String getAdresse() { return adresse; }
    public void setAdresse(String adresse) { this.adresse = adresse; }

    public String getPhotoPath() { return photoPath; }
    public void setPhotoPath(String photoPath) { this.photoPath = photoPath; }

    // --- État civil ---
    public String getNumeroActeNaissance() { return numeroActeNaissance; }
    public void setNumeroActeNaissance(String numeroActeNaissance) { this.numeroActeNaissance = numeroActeNaissance; }

    public String getCentreEtatCivil() { return centreEtatCivil; }
    public void setCentreEtatCivil(String centreEtatCivil) { this.centreEtatCivil = centreEtatCivil; }

    public String getNumeroJugementSupletif() { return numeroJugementSupletif; }
    public void setNumeroJugementSupletif(String numeroJugementSupletif) { this.numeroJugementSupletif = numeroJugementSupletif; }

    // --- Famille ---
    public String getSituationFamiliale() { return situationFamiliale; }
    public void setSituationFamiliale(String situationFamiliale) { this.situationFamiliale = situationFamiliale; }

    // --- Provenance ---
    public String getAncienneEcole() { return ancienneEcole; }
    public void setAncienneEcole(String ancienneEcole) { this.ancienneEcole = ancienneEcole; }

    public Double getNoteBulletinAncienneEcole() { return noteBulletinAncienneEcole; }
    public void setNoteBulletinAncienneEcole(Double note) { this.noteBulletinAncienneEcole = note; }

    // --- Cycle de vie ---
    public String getStatusEleve() { return statusEleve; }
    public void setStatusEleve(String statusEleve) { this.statusEleve = statusEleve; }

    public LocalDate getDateInscription() { return dateInscription; }
    public void setDateInscription(LocalDate dateInscription) { this.dateInscription = dateInscription; }

    public LocalDate getDateSortie() { return dateSortie; }
    public void setDateSortie(LocalDate dateSortie) { this.dateSortie = dateSortie; }

    public String getTypeSortie() { return typeSortie; }
    public void setTypeSortie(String typeSortie) { this.typeSortie = typeSortie; }

    public String getMotifSortie() { return motifSortie; }
    public void setMotifSortie(String motifSortie) { this.motifSortie = motifSortie; }

    public String getNomComplet() {
        return (prenom != null ? prenom : "") + " " + (nom != null ? nom : "");
    }

    public String getNomTuteur(){
        return "";
    }


    @Override
    public String toString() { return getNomComplet().trim(); }
}