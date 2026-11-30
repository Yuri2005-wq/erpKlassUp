package org.erpklassup.erpklassup.dto;

import java.time.LocalDate;

public record EleveLigne(
        String idEleve,
        String matricule,
        String nom,
        String prenom,
        String nomComplet,
        String sexe,
        LocalDate dateNaissance,
        String photoPath,
        String nomClasse,
        String nomTuteur,
        String telephoneTuteur,
        String telephoneEleve,
        String email,
        String statusEleve,
        boolean estActif,
        boolean estInscrit
) {
    /**
     * Méthode de secours pour l'affichage.
     * Utilise le nom complet s'il est fourni, sinon concatène nom + prénom.
     */
    public String nomCompletAffiche() {
        if (nomComplet != null && !nomComplet.isBlank()) {
            return nomComplet;
        }
        return (prenom != null ? prenom + " " : "") + (nom != null ? nom : "");
    }
}