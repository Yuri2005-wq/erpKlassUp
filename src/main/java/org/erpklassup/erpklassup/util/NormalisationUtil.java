// util/NormalisationUtil.java
package org.erpklassup.erpklassup.util;

import java.text.Normalizer;

public final class NormalisationUtil {

    private NormalisationUtil() {}

    public static String texteRecherche(String valeur) {
        if (valeur == null) return null;

        String nettoye = Normalizer.normalize(valeur.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toUpperCase()
                .replaceAll("[^A-Z0-9 ]", " ")
                .replaceAll("\\s+", " ")
                .trim();

        return nettoye.isBlank() ? null : nettoye;
    }

    public static String telephone(String valeur) {
        if (valeur == null) return null;

        String brut = valeur.trim();
        if (brut.isBlank()) return null;

        String digits = brut.replaceAll("[^0-9+]", "");

        if (digits.startsWith("00")) {
            digits = "+" + digits.substring(2);
        }

        if (digits.startsWith("+")) {
            return digits;
        }

        String chiffres = digits.replaceAll("[^0-9]", "");

        if (chiffres.length() == 9 && (chiffres.startsWith("6") || chiffres.startsWith("2"))) {
            return "+237" + chiffres;
        }

        if (chiffres.length() == 12 && chiffres.startsWith("237")) {
            return "+" + chiffres;
        }

        return chiffres.isBlank() ? null : "+" + chiffres;
    }
}