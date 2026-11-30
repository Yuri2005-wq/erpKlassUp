package org.erpklassup.erpklassup.dto;

import org.erpklassup.erpklassup.enums.StatutEleve;

public record FiltreEleve(
        String idEcole,
        String idDepartement,      // Conservé pour cohérence avec FiltrePersonnel
        String idClasse,
        String idNiveau,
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

    /** Alias de statutEleve() pour simplifier les appels dans le DAO. */
    public StatutEleve statut() {
        return statutEleve;
    }

    /** Alias de recherche() pour simplifier les appels dans le DAO. */
    public String terme() {
        return recherche;
    }

    /** Calcule l'offset SQL à partir de la page et de la taille de page. */
    public int offset() {
        return (page - 1) * taillePage;
    }
}