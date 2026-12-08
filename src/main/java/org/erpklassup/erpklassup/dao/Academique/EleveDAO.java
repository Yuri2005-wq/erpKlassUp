package org.erpklassup.erpklassup.dao.Academique;

import org.erpklassup.erpklassup.Database;
import org.erpklassup.erpklassup.dto.EleveLigne;
import org.erpklassup.erpklassup.dto.FiltreEleve;
import org.erpklassup.erpklassup.dto.ResultatPagine;
import org.erpklassup.erpklassup.models.Academique.Eleve;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class EleveDAO {


    public boolean create(Eleve e, Connection conn) throws SQLException {
        String sql = """
        INSERT INTO Eleve
            (idEleve, idEcole, idUtilisateur, matricule, nom, prenom, sexe,
             dateNaissance, lieuNaissance, adresse, nationalite,
             numeroActeNaissance, centreEtatCivil, numeroJugementSupletif,
             situationFamiliale, ancienneEcole, noteBulletinAncienneEcole,
             statusEleve, dateInscription, dateSortie, typeSortie, motifSortie,
             photoPath)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = 1;
            ps.setString(i++, e.getIdEleve());
            ps.setString(i++, e.getIdEcole());
            ps.setString(i++, e.getIdUtilisateur());
            ps.setString(i++, e.getMatricule());
            ps.setString(i++, e.getNom());
            ps.setString(i++, e.getPrenom());
            ps.setString(i++, e.getSexe());
            ps.setObject(i++, e.getDateNaissance() != null ? Date.valueOf(e.getDateNaissance()) : null);
            ps.setString(i++, e.getLieuNaissance());
            ps.setString(i++, e.getAdresse());
            ps.setString(i++, e.getNationalite());
            ps.setString(i++, e.getNumeroActeNaissance());
            ps.setString(i++, e.getCentreEtatCivil());
            ps.setString(i++, e.getNumeroJugementSupletif());
            ps.setString(i++, e.getSituationFamiliale());
            ps.setString(i++, e.getAncienneEcole());
            if (e.getNoteBulletinAncienneEcole() != null) {
                ps.setBigDecimal(i++, BigDecimal.valueOf(e.getNoteBulletinAncienneEcole()));
            } else {
                ps.setNull(i++, Types.DECIMAL);
            }
            ps.setString(i++, e.getStatusEleve() != null ? e.getStatusEleve() : "Actif");
            ps.setObject(i++, e.getDateInscription() != null ? Date.valueOf(e.getDateInscription()) : null);
            ps.setObject(i++, e.getDateSortie() != null ? Date.valueOf(e.getDateSortie()) : null);
            ps.setString(i++, e.getTypeSortie());
            ps.setString(i++, e.getMotifSortie());
            ps.setString(i, e.getPhotoPath());
            return ps.executeUpdate() > 0;
        }
    }


    // ========== CREATE ==========
    public boolean create(Eleve e) {
        if (e.getIdEleve() == null || e.getIdEleve().isBlank()) {
            e.setIdEleve(UUID.randomUUID().toString());
        }

        String sql = """
            INSERT INTO Eleve
                (idEleve, idEcole, idUtilisateur, matricule, nom, prenom, sexe,
                 dateNaissance, lieuNaissance, adresse, nationalite,
                 numeroActeNaissance, centreEtatCivil, numeroJugementSupletif,
                 situationFamiliale,
                 ancienneEcole, noteBulletinAncienneEcole,
                 statusEleve, dateInscription, dateSortie, typeSortie, motifSortie,
                 photoPath)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            int i = 1;
            ps.setString(i++, e.getIdEleve());
            ps.setString(i++, e.getIdEcole());
            ps.setString(i++, e.getIdUtilisateur());
            ps.setString(i++, e.getMatricule());
            ps.setString(i++, e.getNom());
            ps.setString(i++, e.getPrenom());
            ps.setString(i++, e.getSexe());

            ps.setObject(i++, e.getDateNaissance() != null ? Date.valueOf(e.getDateNaissance()) : null);

            ps.setString(i++, e.getLieuNaissance());
            ps.setString(i++, e.getAdresse());
            ps.setString(i++, e.getNationalite());

            ps.setString(i++, e.getNumeroActeNaissance());
            ps.setString(i++, e.getCentreEtatCivil());
            ps.setString(i++, e.getNumeroJugementSupletif());

            ps.setString(i++, e.getSituationFamiliale());

            ps.setString(i++, e.getAncienneEcole());
            if (e.getNoteBulletinAncienneEcole() != null) {
                ps.setBigDecimal(i++, BigDecimal.valueOf(e.getNoteBulletinAncienneEcole()));
            } else {
                ps.setNull(i++, Types.DECIMAL);
            }

            ps.setString(i++, e.getStatusEleve() != null ? e.getStatusEleve() : "Actif");
            ps.setObject(i++, e.getDateInscription() != null ? Date.valueOf(e.getDateInscription()) : null);
            ps.setObject(i++, e.getDateSortie() != null ? Date.valueOf(e.getDateSortie()) : null);
            ps.setString(i++, e.getTypeSortie());
            ps.setString(i++, e.getMotifSortie());

            ps.setString(i, e.getPhotoPath());

            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            System.err.println("Erreur create eleve : " + ex.getMessage());
            return false;
        }
    }

    // ========== READ ==========
    public Optional<Eleve> findById(String idEcole, String idEleve) {
        String sql = "SELECT * FROM Eleve WHERE idEcole = ? AND idEleve = ? AND deleted_at IS NULL";
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            ps.setString(2, idEleve);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapToEleve(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur findById eleve : " + e.getMessage());
        }
        return Optional.empty();
    }

    public Optional<Eleve> findByUtilisateurId(String idUtilisateur) {
        String sql = "SELECT * FROM Eleve WHERE idUtilisateur = ? AND deleted_at IS NULL";
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idUtilisateur);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapToEleve(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur findByUtilisateurId eleve : " + e.getMessage());
        }
        return Optional.empty();
    }

    public Optional<Eleve> findByMatricule(String idEcole, String matricule) {
        String sql = "SELECT * FROM Eleve WHERE idEcole = ? AND matricule = ? AND deleted_at IS NULL";
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            ps.setString(2, matricule);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapToEleve(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur findByMatricule eleve : " + e.getMessage());
        }
        return Optional.empty();
    }

    public List<Eleve> findByEcole(String idEcole) {
        String sql = "SELECT * FROM Eleve WHERE idEcole = ? AND deleted_at IS NULL ORDER BY nom, prenom";
        List<Eleve> result = new ArrayList<>();
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(mapToEleve(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur findByEcole eleve : " + e.getMessage());
        }
        return result;
    }

    public List<Eleve> findSansCompte(String idEcole) {
        String sql = "SELECT * FROM Eleve WHERE idEcole = ? AND idUtilisateur IS NULL AND deleted_at IS NULL ORDER BY nom, prenom";
        List<Eleve> result = new ArrayList<>();
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(mapToEleve(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur findSansCompte eleve : " + e.getMessage());
        }
        return result;
    }

    public boolean existeMatricule(String idEcole, String matricule, String idExclu) {
        String sql = """
            SELECT COUNT(*) FROM Eleve
            WHERE idEcole = ? AND matricule = ? AND deleted_at IS NULL
            """ + (idExclu != null ? " AND idEleve <> ?" : "");
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            ps.setString(2, matricule);
            if (idExclu != null) ps.setString(3, idExclu);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            System.err.println("Erreur existeMatricule eleve : " + e.getMessage());
        }
        return false;
    }

    // ========== UPDATE ==========
    public boolean update(Eleve e) {
        try (Connection conn = Database.getConnexion()) {
            return update(e, conn);
        } catch (SQLException ex) {
            System.err.println("Erreur update eleve : " + ex.getMessage());
            return false;
        }
    }

    /**
     * UPDATE avec connexion externe (pour les transactions multi-tables).
     * Verrouillage optimiste : renvoie false si la version a changé ou si la ligne est supprimée.
     */
    public boolean update(Eleve e, Connection conn) throws SQLException {
        String sql = """
            UPDATE Eleve SET
                matricule = ?, nom = ?, prenom = ?, sexe = ?, dateNaissance = ?,
                lieuNaissance = ?, adresse = ?, nationalite = ?,
                numeroActeNaissance = ?, centreEtatCivil = ?, numeroJugementSupletif = ?,
                situationFamiliale = ?,
                ancienneEcole = ?, noteBulletinAncienneEcole = ?,
                statusEleve = ?, dateInscription = ?, dateSortie = ?, typeSortie = ?, motifSortie = ?,
                photoPath = ?,
                version = version + 1, updated_at = NOW(3)
            WHERE idEleve = ? AND idEcole = ? AND version = ? AND deleted_at IS NULL
            """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {

            int i = 1;
            ps.setString(i++, e.getMatricule());
            ps.setString(i++, e.getNom());
            ps.setString(i++, e.getPrenom());
            ps.setString(i++, e.getSexe());
            ps.setObject(i++, e.getDateNaissance() != null ? Date.valueOf(e.getDateNaissance()) : null);
            ps.setString(i++, e.getLieuNaissance());
            ps.setString(i++, e.getAdresse());
            ps.setString(i++, e.getNationalite());

            ps.setString(i++, e.getNumeroActeNaissance());
            ps.setString(i++, e.getCentreEtatCivil());
            ps.setString(i++, e.getNumeroJugementSupletif());

            ps.setString(i++, e.getSituationFamiliale());

            ps.setString(i++, e.getAncienneEcole());
            if (e.getNoteBulletinAncienneEcole() != null) {
                ps.setBigDecimal(i++, BigDecimal.valueOf(e.getNoteBulletinAncienneEcole()));
            } else {
                ps.setNull(i++, Types.DECIMAL);
            }

            ps.setString(i++, e.getStatusEleve());
            ps.setObject(i++, e.getDateInscription() != null ? Date.valueOf(e.getDateInscription()) : null);
            ps.setObject(i++, e.getDateSortie() != null ? Date.valueOf(e.getDateSortie()) : null);
            ps.setString(i++, e.getTypeSortie());
            ps.setString(i++, e.getMotifSortie());

            ps.setString(i++, e.getPhotoPath());

            // WHERE
            ps.setString(i++, e.getIdEleve());
            ps.setString(i++, e.getIdEcole());
            ps.setLong(i, e.getVersion() != null ? e.getVersion() : 1L);

            boolean misAJour = ps.executeUpdate() > 0;
            if (misAJour) e.setVersion((e.getVersion() != null ? e.getVersion() : 1L) + 1);
            return misAJour;
        }
    }

    public boolean lierUtilisateur(String idEcole, String idEleve, String idUtilisateur, long version) {
        String sql = """
            UPDATE Eleve
            SET idUtilisateur = ?, version = version + 1, updated_at = NOW(3)
            WHERE idEcole = ? AND idEleve = ? AND version = ? AND deleted_at IS NULL
            """;
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idUtilisateur);
            ps.setString(2, idEcole);
            ps.setString(3, idEleve);
            ps.setLong(4, version);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur lierUtilisateur eleve : " + e.getMessage());
            return false;
        }
    }

    // ========== DELETE (SOFT) ==========
    public boolean softDelete(String idEcole, String idEleve, long version) {
        String sql = """
            UPDATE Eleve
            SET deleted_at = NOW(3), version = version + 1, updated_at = NOW(3)
            WHERE idEcole = ? AND idEleve = ? AND version = ? AND deleted_at IS NULL
            """;
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            ps.setString(2, idEleve);
            ps.setLong(3, version);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur softDelete eleve : " + e.getMessage());
            return false;
        }
    }

    // ========== RECHERCHE PAGINÉE ==========
    public ResultatPagine<EleveLigne> rechercherPagine(FiltreEleve filtre) {
        StringBuilder clause = new StringBuilder("""
         FROM Eleve e
         LEFT JOIN Inscription i ON i.idEleve = e.idEleve AND i.deleted_at IS NULL
         WHERE e.deleted_at IS NULL
         AND e.idEcole = ?
        """);

        List<Object> parametres = new ArrayList<>();
        parametres.add(filtre.idEcole());

        // ✅ Filtre par Année (jointure sur Inscription)
        if (filtre.idAnnee() != null && !filtre.idAnnee().isBlank()) {
            clause.append(" AND i.idAnnee = ? ");
            parametres.add(filtre.idAnnee());
        }

        // ✅ Filtre par Niveau (via l'inscription ou la classe)
        if (filtre.idNiveau() != null && !filtre.idNiveau().isBlank()) {
            clause.append(" AND i.idNiveauDemande = ? ");
            parametres.add(filtre.idNiveau());
        }

        // ✅ Filtre par Classe
        if (filtre.idClasse() != null && !filtre.idClasse().isBlank()) {
            clause.append(" AND i.idClasse = ? ");
            parametres.add(filtre.idClasse());
        }

        // Filtre par Statut
        if (filtre.statut() != null) {
            clause.append(" AND e.statusEleve = ? ");
            parametres.add(filtre.statut().getLibelle());
        }

        // Filtre par Recherche (Nom, Prénom, Matricule)
        if (filtre.terme() != null && !filtre.terme().isBlank()) {
            clause.append(" AND (e.nom LIKE ? OR e.prenom LIKE ? OR e.matricule LIKE ?) ");
            String motif = "%" + filtre.terme().trim() + "%";
            for (int i = 0; i < 3; i++) parametres.add(motif);
        }

        long total = compterEleves(clause.toString(), parametres);

        // La requête sélectionne les infos de l'élève + les infos de l'inscription filtrée
        String sqlPage = """
        SELECT e.idEleve, e.matricule, e.nom, e.prenom, e.sexe, e.dateNaissance,
               e.photoPath, e.statusEleve,
               (SELECT c.nomClasse
                FROM Inscription i2
                JOIN Classe c ON c.idClasse = i2.idClasse
                WHERE i2.idEleve = e.idEleve AND i2.deleted_at IS NULL
                ORDER BY i2.dateInscription DESC
                LIMIT 1) AS nomClasse,
               (SELECT p.nom
                FROM ParentEleve pe
                JOIN Parent p ON p.idParent = pe.idParent
                WHERE pe.idEleve = e.idEleve
                  AND pe.deleted_at IS NULL
                  AND pe.estContactPrincipal = 1
                LIMIT 1) AS nomTuteur,
               (SELECT p.telephone
                FROM ParentEleve pe
                JOIN Parent p ON p.idParent = pe.idParent
                WHERE pe.idEleve = e.idEleve
                  AND pe.deleted_at IS NULL
                  AND pe.estContactPrincipal = 1
                LIMIT 1) AS telephoneTuteur,
               (SELECT p.adresse
                FROM ParentEleve pe
                JOIN Parent p ON p.idParent = pe.idParent
                WHERE pe.idEleve = e.idEleve
                  AND pe.deleted_at IS NULL
                  AND pe.estContactPrincipal = 1
                LIMIT 1) AS adresseParent
        """ + clause + " GROUP BY e.idEleve ORDER BY e.nom ASC, e.prenom ASC LIMIT ? OFFSET ?";

        List<EleveLigne> lignes = new ArrayList<>();

        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sqlPage)) {

            int index = 1;
            for (Object param : parametres) ps.setObject(index++, param);
            ps.setInt(index++, filtre.taillePage());
            ps.setInt(index, filtre.offset());

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lignes.add(mapToLigne(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur rechercherPagine eleves : " + e.getMessage());
        }

        return new ResultatPagine<>(lignes, total, filtre.page(), filtre.taillePage());
    }

    // ========== RECHERCHE PAGINÉE ==========
//    public ResultatPagine<EleveLigne> rechercherPagine(FiltreEleve filtre) {
//        StringBuilder clause = new StringBuilder("""
//             FROM Eleve e
//             LEFT JOIN Inscription i ON i.idEleve = e.idEleve AND i.deleted_at IS NULL
//             WHERE e.deleted_at IS NULL
//             AND e.idEcole = ?
//            """);
//
//        List<Object> parametres = new ArrayList<>();
//        parametres.add(filtre.idEcole());
//
//        if (filtre.idClasse() != null && !filtre.idClasse().isBlank()) {
//            clause.append(" AND i.idClasse = ? ");
//            parametres.add(filtre.idClasse());
//        }
//
//        if (filtre.statut() != null) {
//            clause.append(" AND e.statusEleve = ? ");
//            parametres.add(filtre.statut().getLibelle());
//        }
//
//        if (filtre.terme() != null && !filtre.terme().isBlank()) {
//            clause.append(" AND (e.nom LIKE ? OR e.prenom LIKE ? OR e.matricule LIKE ?) ");
//            String motif = "%" + filtre.terme().trim() + "%";
//            for (int i = 0; i < 3; i++) parametres.add(motif);
//        }
//
//        long total = compterEleves(clause.toString(), parametres);
//
//        String sqlPage = """
//            SELECT e.idEleve, e.matricule, e.nom, e.prenom, e.sexe, e.dateNaissance,
//                   e.photoPath, e.statusEleve,
//                   (SELECT c.nomClasse
//                    FROM Inscription i2
//                    JOIN Classe c ON c.idClasse = i2.idClasse
//                    WHERE i2.idEleve = e.idEleve AND i2.deleted_at IS NULL
//                    ORDER BY i2.dateInscription DESC
//                    LIMIT 1) AS nomClasse,
//                   (SELECT p.nom
//                    FROM ParentEleve pe
//                    JOIN Parent p ON p.idParent = pe.idParent
//                    WHERE pe.idEleve = e.idEleve
//                      AND pe.deleted_at IS NULL
//                      AND pe.estContactPrincipal = 1
//                    LIMIT 1) AS nomTuteur,
//                   (SELECT p.telephone
//                    FROM ParentEleve pe
//                    JOIN Parent p ON p.idParent = pe.idParent
//                    WHERE pe.idEleve = e.idEleve
//                      AND pe.deleted_at IS NULL
//                      AND pe.estContactPrincipal = 1
//                    LIMIT 1) AS telephoneTuteur
//            """ + clause + " ORDER BY e.nom ASC, e.prenom ASC LIMIT ? OFFSET ?";
//
//        List<EleveLigne> lignes = new ArrayList<>();
//
//        try (Connection conn = Database.getConnexion();
//             PreparedStatement ps = conn.prepareStatement(sqlPage)) {
//
//            int index = 1;
//            for (Object param : parametres) ps.setObject(index++, param);
//            ps.setInt(index++, filtre.taillePage());
//            ps.setInt(index, filtre.offset());
//
//            try (ResultSet rs = ps.executeQuery()) {
//                while (rs.next()) lignes.add(mapToLigne(rs));
//            }
//        } catch (SQLException e) {
//            System.err.println("Erreur rechercherPagine eleves : " + e.getMessage());
//        }
//
//        return new ResultatPagine<>(lignes, total, filtre.page(), filtre.taillePage());
//    }

    private long compterEleves(String clauseWhere, List<Object> parametres) {
        String sql = "SELECT COUNT(DISTINCT e.idEleve) AS total " + clauseWhere;
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            int index = 1;
            for (Object param : parametres) ps.setObject(index++, param);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getLong("total");
            }
        } catch (SQLException e) {
            System.err.println("Erreur comptage eleves : " + e.getMessage());
        }
        return 0;
    }

    // ========== HELPERS DE MAPPING ==========
    private Eleve mapToEleve(ResultSet rs) throws SQLException {
        Eleve e = new Eleve();
        e.setIdEleve(rs.getString("idEleve"));
        e.setIdEcole(rs.getString("idEcole"));
        e.setIdUtilisateur(rs.getString("idUtilisateur"));
        e.setMatricule(rs.getString("matricule"));
        e.setNom(rs.getString("nom"));
        e.setPrenom(rs.getString("prenom"));
        e.setSexe(rs.getString("sexe"));

        Date dNaiss = rs.getDate("dateNaissance");
        e.setDateNaissance(dNaiss != null ? dNaiss.toLocalDate() : null);

        e.setLieuNaissance(rs.getString("lieuNaissance"));
        e.setAdresse(rs.getString("adresse"));
        e.setNationalite(rs.getString("nationalite"));

        e.setNumeroActeNaissance(rs.getString("numeroActeNaissance"));
        e.setCentreEtatCivil(rs.getString("centreEtatCivil"));
        e.setNumeroJugementSupletif(rs.getString("numeroJugementSupletif"));

        e.setSituationFamiliale(rs.getString("situationFamiliale"));

        e.setAncienneEcole(rs.getString("ancienneEcole"));

        BigDecimal note = rs.getBigDecimal("noteBulletinAncienneEcole");
        e.setNoteBulletinAncienneEcole(note != null ? note.doubleValue() : null);

        e.setPhotoPath(rs.getString("photoPath"));
        e.setStatusEleve(rs.getString("statusEleve"));

        Date dInsc = rs.getDate("dateInscription");
        e.setDateInscription(dInsc != null ? dInsc.toLocalDate() : null);

        Date dSortie = rs.getDate("dateSortie");
        e.setDateSortie(dSortie != null ? dSortie.toLocalDate() : null);

        e.setTypeSortie(rs.getString("typeSortie"));
        e.setMotifSortie(rs.getString("motifSortie"));
        e.setVersion(rs.getLong("version"));

        Timestamp deletedAt = rs.getTimestamp("deleted_at");
        if (deletedAt != null) e.setDeletedAt(deletedAt.toLocalDateTime());
        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) e.setCreatedAt(createdAt.toLocalDateTime());
        Timestamp updatedAt = rs.getTimestamp("updated_at");
        if (updatedAt != null) e.setUpdatedAt(updatedAt.toLocalDateTime());

        return e;
    }

    private EleveLigne mapToLigne(ResultSet rs) throws SQLException {
        String prenom = rs.getString("prenom");
        String nom = rs.getString("nom");
        String nomComplet = (prenom != null && !prenom.isBlank()) ? prenom + " " + nom : nom;

        Date dNaiss = rs.getDate("dateNaissance");
        LocalDate dateNaissance = dNaiss != null ? dNaiss.toLocalDate() : null;

        String statusEleve = rs.getString("statusEleve");
        boolean estActif = "Actif".equalsIgnoreCase(statusEleve) || "Inscrit".equalsIgnoreCase(statusEleve);

        return new EleveLigne(
                rs.getString("idEleve"),
                rs.getString("matricule"),
                nom,
                prenom,
                nomComplet,
                rs.getString("sexe"),
                dateNaissance,
                rs.getString("photoPath"),
                rs.getString("nomClasse"),
                rs.getString("nomTuteur"),
                rs.getString("telephoneTuteur"),
                rs.getString("telephoneTuteur"), // ✅ Utilisé comme "Contact" principal
                rs.getString("adresseParent"),   // ✅ Utilisé comme "Adresse" sous le nom
                statusEleve,
                estActif,
                rs.getString("nomClasse") != null
        );
    }
}