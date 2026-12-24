package org.erpklassup.erpklassup.enums;

/** Statuts possibles d'une facture. La valeur stockée en base est name(). */
public enum StatutFacture {
    BROUILLON,
    NON_PAYEE,
    PARTIELLE,
    PAYEE,
    ANNULEE;

    public static StatutFacture depuis(String valeur) {
        if (valeur == null) return NON_PAYEE;
        return StatutFacture.valueOf(valeur.trim().toUpperCase());
    }
}