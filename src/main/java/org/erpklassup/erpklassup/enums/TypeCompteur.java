// enums/TypeCompteur.java
package org.erpklassup.erpklassup.enums;

/** Préfixes de numérotation. Une séquence par (école, année, préfixe, poste). */
public enum TypeCompteur {
    RECU("REC"), FACTURE("FAC"), REMBOURSEMENT("RMB");

    private final String prefixe;
    TypeCompteur(String prefixe) { this.prefixe = prefixe; }
    public String prefixe() { return prefixe; }
}