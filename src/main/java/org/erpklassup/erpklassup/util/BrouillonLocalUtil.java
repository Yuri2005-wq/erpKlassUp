package org.erpklassup.erpklassup.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.erpklassup.erpklassup.dto.BrouillonInscriptionDTO;

import java.io.File;
import java.io.IOException;

public class BrouillonLocalUtil {
    private static final String DOSSIER = System.getProperty("user.home") + "/.erpklassup/brouillons/";
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    public static void sauvegarder(BrouillonInscriptionDTO brouillon, String idEcole) {
        try {
            File dossier = new File(DOSSIER);
            if (!dossier.exists()) dossier.mkdirs();

            File fichier = new File(DOSSIER + "brouillon_" + idEcole + ".json");
            MAPPER.writeValue(fichier, brouillon);
        } catch (IOException e) {
            System.err.println("Erreur sauvegarde brouillon JSON : " + e.getMessage());
        }
    }

    public static BrouillonInscriptionDTO charger(String idEcole) {
        try {
            File fichier = new File(DOSSIER + "brouillon_" + idEcole + ".json");
            if (fichier.exists()) {
                return MAPPER.readValue(fichier, BrouillonInscriptionDTO.class);
            }
        } catch (IOException e) {
            System.err.println("Erreur lecture brouillon JSON : " + e.getMessage());
        }
        return null;
    }

    public static void supprimer(String idEcole) {
        File fichier = new File(DOSSIER + "brouillon_" + idEcole + ".json");
        if (fichier.exists()) fichier.delete();
    }
}