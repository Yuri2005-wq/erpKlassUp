package org.erpklassup.erpklassup.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Stockage local des documents (actes de naissance, bulletins, contrats, CNI...). */
public final class DocumentStorage {

    public static final long TAILLE_MAX_OCTETS = 10L * 1024 * 1024;  // 10 Mo

    private DocumentStorage() {}

    /** Enregistre un document d'élève. */
    public static String enregistrerEleve(String idEcole, String idEleve,
                                          String nom, String prenom,
                                          String typeDoc, Path source) throws IOException {
        return enregistrer(
                AppStorage.dossierDocumentsEleve(idEcole),
                idEleve, nom, prenom, typeDoc, source);
    }

    /** Enregistre un document de personnel. */
    public static String enregistrerPersonnel(String idEcole, String idPersonnel,
                                              String nom, String prenom,
                                              String typeDoc, Path source) throws IOException {
        return enregistrer(
                AppStorage.dossierDocumentsPersonnel(idEcole),
                idPersonnel, nom, prenom, typeDoc, source);
    }

    public static Path resoudre(String relatif) {
        return AppStorage.resoudre(relatif);
    }

    public static boolean supprimer(String relatif) {
        Path p = resoudre(relatif);
        if (p == null) return false;
        try { return Files.deleteIfExists(p); }
        catch (IOException e) { return false; }
    }

    private static String enregistrer(Path dossier, String id, String nom, String prenom,
                                      String typeDoc, Path source) throws IOException {
        if (source == null || !Files.isRegularFile(source))
            throw new IOException("Fichier source introuvable.");
        if (Files.size(source) > TAILLE_MAX_OCTETS)
            throw new IOException("Le document dépasse 10 Mo.");

        String nomFichier = AppStorage.nomFichierDocument(id, nom, prenom, typeDoc, source);
        Path cible = AppStorage.creerDossier(dossier).resolve(nomFichier).normalize();
        if (!cible.startsWith(AppStorage.RACINE))
            throw new IOException("Chemin de destination invalide.");

        Files.copy(source, cible, StandardCopyOption.REPLACE_EXISTING);
        return AppStorage.relativiser(cible);
    }
}