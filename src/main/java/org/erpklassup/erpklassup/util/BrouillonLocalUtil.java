package org.erpklassup.erpklassup.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.erpklassup.erpklassup.dto.BrouillonInscriptionDTO;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class BrouillonLocalUtil {

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private BrouillonLocalUtil() {}

    public static Path fichier(String idEcole) {
        String nom = "brouillon_" + safe(idEcole) + ".json";
        return AppStorage.dossierBrouillons().resolve(nom);
    }

    public static void sauvegarder(BrouillonInscriptionDTO brouillon, String idEcole) {
        try {
            Path fichier = fichier(idEcole);
            Files.createDirectories(fichier.getParent());
            MAPPER.writeValue(fichier.toFile(), brouillon);
        } catch (IOException e) {
            System.err.println("Erreur sauvegarde brouillon JSON : " + e.getMessage());
        }
    }

    public static BrouillonInscriptionDTO charger(String idEcole) {
        try {
            Path fichier = fichier(idEcole);
            if (Files.exists(fichier)) {
                return MAPPER.readValue(fichier.toFile(), BrouillonInscriptionDTO.class);
            }
        } catch (IOException e) {
            System.err.println("Erreur lecture brouillon JSON : " + e.getMessage());
        }
        return null;
    }

    public static void supprimer(String idEcole) {
        try {
            Files.deleteIfExists(fichier(idEcole));
        } catch (IOException e) {
            System.err.println("Erreur suppression brouillon JSON : " + e.getMessage());
        }
    }

    private static String safe(String id) {
        if (id == null || id.isBlank()) return "INCONNU";
        return id.replaceAll("[^A-Za-z0-9._-]", "_");
    }
}