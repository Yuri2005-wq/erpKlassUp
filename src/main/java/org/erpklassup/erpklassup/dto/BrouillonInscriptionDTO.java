package org.erpklassup.erpklassup.dto;

import java.util.ArrayList;
import java.util.List;

public class BrouillonInscriptionDTO {

    // --- Élève : Identité ---
    public String nom;
    public String prenom;
    public String sexe;
    public String dateNaissance;
    public String lieuNaissance;
    public String matricule;
    public String nationalite;
    public String quartier;
    public String situationFamiliale;

    // --- Élève : État civil ---
    public String numeroActeNaissance;
    public String centreEtatCivil;
    public boolean jugementSuppletif;
    public String numeroJugementSuppletif;
    public String dateDelivranceActe;

    // --- Élève : Santé ---
    public String groupeSanguin;
    public String urgenceNom;
    public String urgenceTel;
    public String allergies;
    public String maladiesChroniques;
    public boolean alerteSante;

    // --- Inscription ---
    public String idAnnee;
    public String idNiveauDemande;
    public String idClasse;
    public String typeInscription;
    public String idFiliere;
    public String regime;
    public String dateInscription;
    public boolean transportScolaire;
    public boolean cantine;

    // --- Responsables ---
    public List<ResponsableBrouillonDTO> responsables = new ArrayList<>();

    // --- État du wizard ---
    public int etapeCourante = 1;
    public String idInscriptionBrouillon;
    public boolean estAncienEleve;
    public String idEleveSelectionne;
}