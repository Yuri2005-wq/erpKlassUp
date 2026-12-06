package org.erpklassup.erpklassup.dto;

import org.erpklassup.erpklassup.enums.StatutEleve;

public record FiltreEleve(
        String idEcole,
        String idAnnee,            // ✅ Nouveau : Filtre par année scolaire
        String idNiveau,           // ✅ Filtre par niveau
        String idClasse,           // ✅ Filtre par classe
        StatutEleve statutEleve,
        String recherche,
        int page,
        int taillePage
) {
    public static final int TAILLE_PAGE_DEFAUT = 20;

    // Constructeur compact pour valider les valeurs par défaut
    public FiltreEleve {
        if (page < 1) page = 1;
        if (taillePage < 1) taillePage = TAILLE_PAGE_DEFAUT;
    }

    // ========== ACCESSOIRS ALIAS (pour compatibilité avec le DAO) ==========

    public StatutEleve statut() {
        return statutEleve;
    }

    public String terme() {
        return recherche;
    }

    public int offset() {
        return (page - 1) * taillePage;
    }
}