package org.erpklassup.erpklassup.util;

import javafx.scene.image.Image;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Set;

/**
 * Stockage local des photos (élèves et personnels).
 *
 * <p>Les chemins enregistrés en base sont <b>relatifs</b> à {@link AppStorage#RACINE}.
 * Exemple : {@code eleves/ECO_001/photos/<id>_<NOM>_<Prenom>_<ts>.jpg}.
 */
public final class PhotoStorage {

    public static final long TAILLE_MAX_OCTETS = 2L * 1024 * 1024;
    private static final Set<String> EXTENSIONS = Set.of("png", "jpg", "jpeg");

    private PhotoStorage() {}

    /* ============================================================
       ENREGISTREMENT
       ============================================================ */

    /** Enregistre la photo d'un élève. */
    public static String enregistrerPhotoEleve(String idEcole, String idEleve,
                                               String nom, String prenom, Path source)
            throws IOException {
        return enregistrer(
                AppStorage.dossierPhotosEleve(idEcole),
                "eleves", idEcole, "photos",
                idEleve, nom, prenom, source);
    }

    /** Enregistre la photo d'un personnel. */
    public static String enregistrerPhotoPersonnel(String idEcole, String idPersonnel,
                                                   String nom, String prenom, Path source)
            throws IOException {
        return enregistrer(
                AppStorage.dossierPhotosPersonnel(idEcole),
                "personnels", idEcole, "photos",
                idPersonnel, nom, prenom, source);
    }

    /* ============================================================
       CHARGEMENT
       ============================================================ */

    /** Charge l'aperçu d'une photo (élève ou personnel), ou {@code null} si absente/illisible. */
    public static Image charger(String relatif) {
        Path p = AppStorage.resoudre(relatif);
        if (p == null || !Files.isRegularFile(p)) return null;
        Image image = new Image(p.toUri().toString(), 400, 400, true, true);
        return image.isError() ? null : image;
    }

    /** Résout un chemin relatif de photo en chemin absolu, ou {@code null} si invalide/hors racine. */
    public static Path resoudre(String relatif) {
        return AppStorage.resoudre(relatif);
    }

    /* ============================================================
       SUPPRESSION
       ============================================================ */

    /** Supprime physiquement la photo (à appeler quand on remplace/efface l'image d'un élève/personnel). */
    public static boolean supprimer(String relatif) {
        Path p = AppStorage.resoudre(relatif);
        if (p == null) return false;
        try {
            return Files.deleteIfExists(p);
        } catch (IOException e) {
            System.err.println("Impossible de supprimer la photo " + p + " : " + e.getMessage());
            return false;
        }
    }

    /* ============================================================
       IMPLÉMENTATION COMMUNE
       ============================================================ */

    private static String enregistrer(Path dossier, String typeEntite, String idEcole,
                                      String sousDossier, String id, String nom, String prenom,
                                      Path source) throws IOException {
        if (id == null || id.isBlank()) throw new IOException("Identifiant manquant.");
        if (idEcole == null || idEcole.isBlank()) throw new IOException("École manquante.");
        if (source == null || !Files.isRegularFile(source)) {
            throw new IOException("Fichier source introuvable.");
        }

        String ext = AppStorage.extension(source);
        if (!EXTENSIONS.contains(ext)) {
            throw new IOException("Format non pris en charge (png, jpg, jpeg).");
        }
        if (Files.size(source) > TAILLE_MAX_OCTETS) {
            throw new IOException("La photo dépasse 2 Mo.");
        }

        String nomFichier = AppStorage.nomFichier(id, nom, prenom, source);
        Path cible = AppStorage.creerDossier(dossier).resolve(nomFichier).normalize();
        if (!cible.startsWith(AppStorage.RACINE)) {
            throw new IOException("Chemin de destination invalide.");
        }

        Files.copy(source, cible, StandardCopyOption.REPLACE_EXISTING);
        return AppStorage.relativiser(cible);   // "eleves/ECO_001/photos/xxx.jpg"
    }
}