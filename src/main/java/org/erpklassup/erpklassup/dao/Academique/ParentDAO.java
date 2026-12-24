package org.erpklassup.erpklassup.dao.Academique;

import org.erpklassup.erpklassup.Database;
import org.erpklassup.erpklassup.models.Academique.Eleve;
import org.erpklassup.erpklassup.models.Academique.Parent;
import org.erpklassup.erpklassup.models.Academique.ParentEleve;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class ParentDAO {

    public boolean create(Parent p, Connection conn) throws SQLException {
        String sql = """
        INSERT INTO Parent
            (idParent, idEcole, idUtilisateur, nom, prenom, sexe,
             telephone, telephoneNormalise, whatsapp, email, profession, adresse, photo, estActif)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = 1;
            ps.setString(i++, p.getIdParent());
            ps.setString(i++, p.getIdEcole());
            ps.setString(i++, p.getIdUtilisateur());
            ps.setString(i++, p.getNom());
            ps.setString(i++, p.getPrenom());
            ps.setString(i++, p.getSexe());
            ps.setString(i++, p.getTelephone());
            ps.setString(i++, p.getTelephoneNormalise());
            ps.setString(i++, p.getWhatsapp());
            ps.setString(i++, p.getEmail());
            ps.setString(i++, p.getProfession());
            ps.setString(i++, p.getAdresse());
            ps.setString(i++, p.getPhoto());
            ps.setBoolean(i, p.isEstActif());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean insert(Parent p) {
        if (p.getIdParent() == null) {
            p.setIdParent(UUID.randomUUID().toString());
        }
        String sql = """
            INSERT INTO Parent
                (idParent, idEcole, idUtilisateur, nom, prenom, sexe,
                 telephone, email, profession, adresse, photo, estActif)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            int i = 1;
            ps.setString(i++, p.getIdParent());
            ps.setString(i++, p.getIdEcole());
            ps.setString(i++, p.getIdUtilisateur());
            ps.setString(i++, p.getNom());
            ps.setString(i++, p.getPrenom());
            ps.setString(i++, p.getSexe());
            ps.setString(i++, p.getTelephone());
            ps.setString(i++, p.getEmail());
            ps.setString(i++, p.getProfession());
            ps.setString(i++, p.getAdresse());
            ps.setString(i++, p.getPhoto());
            ps.setBoolean(i, p.isEstActif());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur insert parent : " + e.getMessage());
            return false;
        }
    }

    public boolean lierUtilisateur(String idParent, String idUtilisateur) {
        String sql = "UPDATE Parent SET idUtilisateur = ?, updated_at = NOW(3) WHERE idParent = ?";
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idUtilisateur);
            ps.setString(2, idParent);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur lierUtilisateur parent : " + e.getMessage());
            return false;
        }
    }

    public boolean lierEnfant(ParentEleve pe) {
        if (pe.getIdParentEleve() == null) {
            pe.setIdParentEleve(UUID.randomUUID().toString());
        }
        String sql = """
            INSERT INTO ParentEleve
                (idParentEleve, idEcole, idParent, idEleve, lienParente,
                 estContactPrincipal, estResponsableFinancier)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            int i = 1;
            ps.setString(i++, pe.getIdParentEleve());
            ps.setString(i++, pe.getIdEcole());
            ps.setString(i++, pe.getIdParent());
            ps.setString(i++, pe.getIdEleve());
            ps.setString(i++, pe.getLienParente());
            ps.setBoolean(i++, pe.isEstContactPrincipal());
            ps.setBoolean(i, pe.isEstResponsableFinancier());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur lierEnfant parent : " + e.getMessage());
            return false;
        }
    }

    // ========== READ ==========
    public Optional<Parent> findById(String idParent) {
        String sql = "SELECT * FROM Parent WHERE idParent = ? AND deleted_at IS NULL";
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idParent);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur findById parent : " + e.getMessage());
        }
        return Optional.empty();
    }

    public Optional<Parent> findById(String idParent, Connection conn) throws SQLException {
        if (idParent == null) return Optional.empty();
        String sql = "SELECT * FROM Parent WHERE idParent = ? AND deleted_at IS NULL";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idParent);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        }
        return Optional.empty();
    }

    public Optional<Parent> findByUtilisateurId(String idUtilisateur) {
        String sql = "SELECT * FROM Parent WHERE idUtilisateur = ? AND deleted_at IS NULL";
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idUtilisateur);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur findByUtilisateurId parent : " + e.getMessage());
        }
        return Optional.empty();
    }

    public List<Parent> findByEcole(String idEcole) {
        String sql = "SELECT * FROM Parent WHERE idEcole = ? AND deleted_at IS NULL ORDER BY nom, prenom";
        List<Parent> result = new ArrayList<>();
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur findByEcole parent : " + e.getMessage());
        }
        return result;
    }

    public List<Parent> findSansCompte(String idEcole) {
        String sql = "SELECT * FROM Parent WHERE idEcole = ? AND idUtilisateur IS NULL AND deleted_at IS NULL ORDER BY nom, prenom";
        List<Parent> result = new ArrayList<>();
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur findSansCompte parent : " + e.getMessage());
        }
        return result;
    }

    public List<Eleve> findEnfantsByParentId(String idParent) {
        String sql = """
            SELECT e.* FROM Eleve e
            INNER JOIN ParentEleve pe ON pe.idEleve = e.idEleve
            WHERE pe.idParent = ? AND pe.deleted_at IS NULL AND e.deleted_at IS NULL
            ORDER BY e.nom, e.prenom
            """;
        List<Eleve> result = new ArrayList<>();
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idParent);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(mapEleveRow(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur findEnfantsByParentId : " + e.getMessage());
        }
        return result;
    }

    public List<Parent> findParentsByEleveId(String idEleve) {
        String sql = """
            SELECT p.* FROM Parent p
            INNER JOIN ParentEleve pe ON pe.idParent = p.idParent
            WHERE pe.idEleve = ? AND pe.deleted_at IS NULL AND p.deleted_at IS NULL
            ORDER BY pe.estContactPrincipal DESC, p.nom
            """;
        List<Parent> result = new ArrayList<>();
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEleve);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur findParentsByEleveId : " + e.getMessage());
        }
        return result;
    }

    // ========== UPDATE ==========
    public boolean update(Parent p) {
        try (Connection conn = Database.getConnexion()) {
            return update(p, conn);
        } catch (SQLException e) {
            System.err.println("Erreur update parent : " + e.getMessage());
            return false;
        }
    }

    /**
     * UPDATE avec connexion externe (pour les transactions multi-tables).
     * Verrouillage optimiste : renvoie false si la version a changé ou si la ligne est supprimée.
     */
    public boolean update(Parent p, Connection conn) throws SQLException {
        String sql = """
            UPDATE Parent SET
                nom = ?, prenom = ?, sexe = ?, telephone = ?, telephoneNormalise = ?, whatsapp = ?,
                email = ?, profession = ?, adresse = ?, photo = ?, estActif = ?,
                version = version + 1, updated_at = NOW(3)
            WHERE idParent = ? AND idEcole = ? AND version = ? AND deleted_at IS NULL
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = 1;
            ps.setString(i++, p.getNom());
            ps.setString(i++, p.getPrenom());
            ps.setString(i++, p.getSexe());
            ps.setString(i++, p.getTelephone());
            ps.setString(i++, p.getTelephoneNormalise());
            ps.setString(i++, p.getWhatsapp());
            ps.setString(i++, p.getEmail());
            ps.setString(i++, p.getProfession());
            ps.setString(i++, p.getAdresse());
            ps.setString(i++, p.getPhoto());
            ps.setBoolean(i++, p.isEstActif());

            ps.setString(i++, p.getIdParent());
            ps.setString(i++, p.getIdEcole());
            Long versionLue = p.getVersion();
            long version = versionLue != null ? versionLue : 1L;
            ps.setLong(i, version);

            boolean ok = ps.executeUpdate() > 0;
            if (ok) p.setVersion(version + 1);
            return ok;
        }
    }

    // ========== DELETE (SOFT) ==========
    public boolean softDelete(String idParent) {
        String sql = "UPDATE Parent SET deleted_at = NOW(3), estActif = 0 WHERE idParent = ?";
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idParent);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur softDelete parent : " + e.getMessage());
            return false;
        }
    }

    public boolean delierEnfant(String idParent, String idEleve) {
        String sql = "UPDATE ParentEleve SET deleted_at = NOW(3) WHERE idParent = ? AND idEleve = ?";
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idParent);
            ps.setString(2, idEleve);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur delierEnfant parent : " + e.getMessage());
            return false;
        }
    }

    // ========== MAPPING ==========
    private Parent mapRow(ResultSet rs) throws SQLException {
        Parent p = new Parent();
        p.setIdParent(rs.getString("idParent"));
        p.setIdEcole(rs.getString("idEcole"));
        p.setIdUtilisateur(rs.getString("idUtilisateur"));
        p.setNom(rs.getString("nom"));
        p.setPrenom(rs.getString("prenom"));
        p.setSexe(rs.getString("sexe"));
        p.setTelephone(rs.getString("telephone"));
        p.setTelephoneNormalise(rs.getString("telephoneNormalise"));
        p.setWhatsapp(rs.getString("whatsapp"));
        p.setEmail(rs.getString("email"));
        p.setProfession(rs.getString("profession"));
        p.setAdresse(rs.getString("adresse"));
        p.setPhoto(rs.getString("photo"));
        p.setEstActif(rs.getBoolean("estActif"));
        p.setVersion(rs.getLong("version"));

        Timestamp createdAt = rs.getTimestamp("created_at");
        Timestamp updatedAt = rs.getTimestamp("updated_at");
        if (createdAt != null) p.setCreatedAt(createdAt.toLocalDateTime());
        if (updatedAt != null) p.setUpdatedAt(updatedAt.toLocalDateTime());
        return p;
    }

    private Eleve mapEleveRow(ResultSet rs) throws SQLException {
        Eleve e = new Eleve();
        e.setIdEleve(rs.getString("idEleve"));
        e.setIdEcole(rs.getString("idEcole"));
        e.setMatricule(rs.getString("matricule"));
        e.setNom(rs.getString("nom"));
        e.setPrenom(rs.getString("prenom"));
        return e;
    }

    public List<Parent> rechercher(String idEcole, String terme) {
        String sql = """
        SELECT * FROM Parent
        WHERE idEcole = ? AND deleted_at IS NULL AND estActif = 1
          AND (
              nom LIKE ? OR 
              prenom LIKE ? OR 
              telephone LIKE ? OR 
              telephoneNormalise LIKE ? OR
              CONCAT(prenom, ' ', nom) LIKE ? OR
              CONCAT(nom, ' ', prenom) LIKE ?
          )
        ORDER BY nom, prenom
        LIMIT 15
        """;
        List<Parent> result = new ArrayList<>();
        String motif = "%" + (terme == null ? "" : terme.trim()) + "%";

        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            ps.setString(2, motif); // nom
            ps.setString(3, motif); // prenom
            ps.setString(4, motif); // telephone
            ps.setString(5, motif); // telephoneNormalise
            ps.setString(6, motif); // prenom nom
            ps.setString(7, motif); // nom prenom

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(mapRow(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur rechercher parents : " + e.getMessage());
        }
        return result;
    }

    /** Recherche un parent par son numéro de téléphone normalisé. */
    /** Recherche un parent par son numéro de téléphone normalisé. */
    /** Recherche un parent par son numéro de téléphone normalisé (avec connexion externe). */
    public Optional<Parent> findByTelephoneNormalise(String idEcole, String telephoneNormalise,
                                                     Connection conn) throws SQLException {
        if (idEcole == null || telephoneNormalise == null) return Optional.empty();
        String sql = """
            SELECT * FROM Parent
            WHERE idEcole = ? AND telephoneNormalise = ? AND deleted_at IS NULL
            LIMIT 1
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            ps.setString(2, telephoneNormalise);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        }
        return Optional.empty();
    }
    /** Recherche un parent par son nom et prénom exacts (insensible à la casse). */
    public Optional<Parent> findByNomComplet(String idEcole, String nom, String prenom, Connection conn) throws SQLException {
        if (idEcole == null || nom == null || prenom == null) return Optional.empty();
        String sql = """
            SELECT * FROM Parent
            WHERE idEcole = ? AND LOWER(nom) = LOWER(?) AND LOWER(prenom) = LOWER(?) 
              AND deleted_at IS NULL
            LIMIT 1
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            ps.setString(2, nom.trim());
            ps.setString(3, prenom.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
            }
        }
        return Optional.empty();
    }

    public Optional<String> trouverIdParentParTelephone(Connection conn,
                                                        String idEcole,
                                                        String telephoneNormalise)
            throws SQLException {

        String sql = """
        SELECT idParent
        FROM Parent
        WHERE idEcole = ?
          AND telephoneNormalise = ?
          AND deleted_at IS NULL
        LIMIT 1
        """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            ps.setString(2, telephoneNormalise);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next()
                        ? Optional.of(rs.getString("idParent"))
                        : Optional.empty();
            }
        }
    }
}