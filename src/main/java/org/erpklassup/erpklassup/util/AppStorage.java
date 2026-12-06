package org.erpklassup.erpklassup.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.Locale;

/**
 * Racine unique du stockage local de l'application : {@code ~/ERPKlassUp}.
 *
 * <pre>
 * ~/ERPKlassUp/
 * ├── eleves/&lt;idEcole&gt;/{photos,documents}/
 * ├── personnels/&lt;idEcole&gt;/{photos,documents}/
 * ├── brouillons/
 * └── exports/
 * </pre>
 *
 * Toutes les chemins enregistrés en base sont <b>relatifs</b> à {@link #RACINE}.
 */
public final class AppStorage {

    /** Racine absolue du stockage. */
    public static final Path RACINE =
            Path.of(System.getProperty("user.home"), "ERPKlassUp")
                    .toAbsolutePath().normalize();

    private static final String PHOTOS = "photos";
    private static final String DOCUMENTS = "documents";

    private AppStorage() {}

    /* ============================================================
       DOSSIERS PAR TYPE D'ENTITÉ
       ============================================================ */

    /** Dossier photos d'un élève : {@code eleves/<idEcole>/photos}. */
    public static Path dossierPhotosEleve(String idEcole) {
        return RACINE.resolve("eleves").resolve(safe(idEcole)).resolve(PHOTOS);
    }

    /** Dossier documents d'un élève : {@code eleves/<idEcole>/documents}. */
    public static Path dossierDocumentsEleve(String idEcole) {
        return RACINE.resolve("eleves").resolve(safe(idEcole)).resolve(DOCUMENTS);
    }

    /** Dossier photos d'un personnel : {@code personnels/<idEcole>/photos}. */
    public static Path dossierPhotosPersonnel(String idEcole) {
        return RACINE.resolve("personnels").resolve(safe(idEcole)).resolve(PHOTOS);
    }

    /** Dossier documents d'un personnel : {@code personnels/<idEcole>/documents}. */
    public static Path dossierDocumentsPersonnel(String idEcole) {
        return RACINE.resolve("personnels").resolve(safe(idEcole)).resolve(DOCUMENTS);
    }

    /** Dossier des brouillons JSON : {@code brouillons}. */
    public static Path dossierBrouillons() {
        return RACINE.resolve("brouillons");
    }

    /** Dossier des exports : {@code exports}. */
    public static Path dossierExports() {
        return RACINE.resolve("exports");
    }

    /* ============================================================
       CRÉATION / RÉSOLUTION
       ============================================================ */

    /** Crée le dossier (récursivement) et le renvoie. */
    public static Path creerDossier(Path dossier) throws IOException {
        Files.createDirectories(dossier);
        return dossier;
    }

    /**
     * Résout un chemin relatif en chemin absolu, en refusant tout ce qui sortirait de la racine
     * (protection contre les {@code ../} malveillants ou les chemins absolus erronés).
     *
     * @return le chemin absolu, ou {@code null} si {@code relatif} est vide/invalide
     */
    public static Path resoudre(String relatif) {
        if (relatif == null || relatif.isBlank()) return null;
        Path p = RACINE.resolve(relatif).normalize();
        return p.startsWith(RACINE) ? p : null;
    }

    /**
     * Construit un chemin relatif à la racine à partir d'un chemin absolu.
     * Renvoie {@code null} si le chemin n'est pas sous la racine.
     */
    public static String relativiser(Path absolu) {
        if (absolu == null) return null;
        Path a = absolu.toAbsolutePath().normalize();
        if (!a.startsWith(RACINE)) return null;
        return RACINE.relativize(a).toString().replace('\\', '/');
    }

    /* ============================================================
       CONSTRUCTION DE NOM DE FICHIER
       ============================================================ */

    /**
     * Construit un nom de fichier normalisé :
     * {@code <id>_<Nom>_<Prenom>_<timestamp>.<ext>}
     *
     * <p>Exemple : {@code 7d0e8145-..._NGONGANG_Francelle_1733491200000.jpg}
     *
     * @param id       identifiant unique (UUID élève/personnel)
     * @param nom      nom de famille
     * @param prenom   prénom(s)
     * @param source   fichier source (pour récupérer l'extension)
     */
    public static String nomFichier(String id, String nom, String prenom, Path source) {
        String ext = extension(source);
        String idSafe = safe(id);
        String nomSafe = normaliserPourFichier(nom, true);   // MAJUSCULES
        String prenomSafe = normaliserPourFichier(prenom, false); // Title Case
        long ts = System.currentTimeMillis();
        return idSafe + "_" + nomSafe + "_" + prenomSafe + "_" + ts + "." + ext;
    }

    /** Variante pour un document (suffixe descriptif). */
    public static String nomFichierDocument(String id, String nom, String prenom,
                                            String typeDoc, Path source) {
        String ext = extension(source);
        String idSafe = safe(id);
        String nomSafe = normaliserPourFichier(nom, true);
        String prenomSafe = normaliserPourFichier(prenom, false);
        String typeSafe = normaliserPourFichier(typeDoc, true);
        long ts = System.currentTimeMillis();
        return idSafe + "_" + nomSafe + "_" + prenomSafe + "_" + ts + "_" + typeSafe + "." + ext;
    }

    /* ============================================================
       HELPERS
       ============================================================ */

    /** Extension en minuscules, sans le point. */
    public static String extension(Path source) {
        String nom = source.getFileName().toString().toLowerCase(Locale.ROOT);
        int p = nom.lastIndexOf('.');
        return p >= 0 ? nom.substring(p + 1) : "";
    }

    /** Retire accents, remplace tout caractère non alphanumérique par {@code _}, supprime les {@code _} multiples. */
    public static String normaliserPourFichier(String valeur, boolean majuscules) {
        if (valeur == null || valeur.isBlank()) return "INCONNU";
        String s = Normalizer.normalize(valeur, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")              // accents
                .replaceAll("[^A-Za-z0-9]+", "_")      // tout le reste → _
                .replaceAll("_+", "_")                 // __ → _
                .replaceAll("^_|_$", "");              // trim _
        if (s.isEmpty()) return "INCONNU";
        return majuscules ? s.toUpperCase(Locale.ROOT) : s;
    }

    /** Nettoie un identifiant pour un nom de dossier (pas de {@code /}, {@code \}, {@code :}...). */
    private static String safe(String id) {
        if (id == null || id.isBlank()) return "INCONNU";
        return id.replaceAll("[^A-Za-z0-9._-]", "_");
    }
}