package org.erpklassup.erpklassup.dao.Academique;

import org.erpklassup.erpklassup.Database;
import org.erpklassup.erpklassup.models.Academique.ParentEleve;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class ParentEleveDAO {

    // ============================================================
    // CREATE
    // ============================================================

    public boolean create(ParentEleve pe) {
        try (Connection conn = Database.getConnexion()) {
            return create(pe, conn);
        } catch (SQLException e) {
            System.err.println("Erreur create parentEleve : " + e.getMessage());
            return false;
        }
    }

    /**
     * CREATE avec connexion externe (pour les transactions multi-tables).
     *
     * Vérifie AVANT l'insertion :
     *   - qu'il n'y a pas déjà un lien actif entre ce parent et cet élève (uq_parent_eleve_actif)
     *   - qu'il n'y a pas déjà un contact principal actif pour cet élève (uq_pe_principal_actif)
     *   - qu'il n'y a pas déjà un payeur principal actif pour cet élève (uq_pe_payeur_actif)
     *
     * Ces vérifications évitent les SQLIntegrityConstraintViolationException.
     */
    public boolean create(ParentEleve pe, Connection conn) throws SQLException {
        if (pe.getIdParentEleve() == null || pe.getIdParentEleve().isBlank()) {
            pe.setIdParentEleve(UUID.randomUUID().toString());
        }

        if (pe.getLienParente() == null || pe.getLienParente().isBlank()) {
            throw new IllegalArgumentException("Le lien de parenté est obligatoire.");
        }

        // Vérifier les conflits d'unicité avant insertion
        verifierConflits(pe, conn);

        String sql = """
            INSERT INTO ParentEleve
                (idParentEleve, idEcole, idParent, idEleve, lienParente,
                 estContactPrincipal, estResponsableFinancier, estResponsableLegal,
                 estContactUrgence, peutRecuperer)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = 1;
            ps.setString(i++, pe.getIdParentEleve());
            ps.setString(i++, pe.getIdEcole());
            ps.setString(i++, pe.getIdParent());
            ps.setString(i++, pe.getIdEleve());
            ps.setString(i++, pe.getLienParente());
            ps.setBoolean(i++, pe.isEstContactPrincipal());
            ps.setBoolean(i++, pe.isEstResponsableFinancier());
            ps.setBoolean(i++, pe.isEstResponsableLegal());
            ps.setBoolean(i++, pe.isEstContactUrgence());
            ps.setBoolean(i, pe.isPeutRecuperer());

            return ps.executeUpdate() > 0;
        }
    }

    // ============================================================
    // READ
    // ============================================================

    public Optional<ParentEleve> findById(String idEcole, String idParentEleve) {
        String sql = """
            SELECT * FROM ParentEleve
            WHERE idEcole = ? AND idParentEleve = ? AND deleted_at IS NULL
            """;
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            ps.setString(2, idParentEleve);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapToParentEleve(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur findById parentEleve : " + e.getMessage());
        }
        return Optional.empty();
    }

    /**
     * Récupère tous les liens actifs d'un élève (utile pour l'onglet Famille).
     */
    public List<ParentEleve> findByEleve(String idEcole, String idEleve) {
        String sql = """
            SELECT * FROM ParentEleve
            WHERE idEcole = ? AND idEleve = ? AND deleted_at IS NULL
            ORDER BY estContactPrincipal DESC, lienParente
            """;
        List<ParentEleve> result = new ArrayList<>();
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            ps.setString(2, idEleve);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(mapToParentEleve(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur findByEleve parentEleve : " + e.getMessage());
        }
        return result;
    }

    /**
     * Récupère tous les élèves liés à un parent (utile pour la vue "Parents").
     */
    public List<ParentEleve> findByParent(String idEcole, String idParent) {
        String sql = """
            SELECT * FROM ParentEleve
            WHERE idEcole = ? AND idParent = ? AND deleted_at IS NULL
            ORDER BY idEleve
            """;
        List<ParentEleve> result = new ArrayList<>();
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            ps.setString(2, idParent);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(mapToParentEleve(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur findByParent parentEleve : " + e.getMessage());
        }
        return result;
    }

    /**
     * Récupère le contact principal d'un élève (pour l'en-tête du dossier).
     */
    public Optional<ParentEleve> findContactPrincipal(String idEcole, String idEleve) {
        String sql = """
            SELECT * FROM ParentEleve
            WHERE idEcole = ? AND idEleve = ? AND estContactPrincipal = 1
              AND deleted_at IS NULL
            LIMIT 1
            """;
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            ps.setString(2, idEleve);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapToParentEleve(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur findContactPrincipal : " + e.getMessage());
        }
        return Optional.empty();
    }

    /**
     * Récupère le payeur principal d'un élève (pour le module Finance).
     */
    public Optional<ParentEleve> findPayeurPrincipal(String idEcole, String idEleve) {
        String sql = """
            SELECT * FROM ParentEleve
            WHERE idEcole = ? AND idEleve = ? AND estResponsableFinancier = 1
              AND deleted_at IS NULL
            LIMIT 1
            """;
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            ps.setString(2, idEleve);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapToParentEleve(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur findPayeurPrincipal : " + e.getMessage());
        }
        return Optional.empty();
    }

    public boolean lienExiste(String idEcole, String idParent, String idEleve) {
        String sql = """
            SELECT COUNT(*) FROM ParentEleve
            WHERE idEcole = ? AND idParent = ? AND idEleve = ? AND deleted_at IS NULL
            """;
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            ps.setString(2, idParent);
            ps.setString(3, idEleve);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            System.err.println("Erreur lienExiste : " + e.getMessage());
        }
        return false;
    }

    // ============================================================
    // UPDATE
    // ============================================================

    public boolean update(ParentEleve pe) {
        try (Connection conn = Database.getConnexion()) {
            return update(pe, conn);
        } catch (SQLException ex) {
            System.err.println("Erreur update parentEleve : " + ex.getMessage());
            return false;
        }
    }

    /**
     * UPDATE avec connexion externe (pour les transactions multi-tables).
     * Verrouillage optimiste : renvoie false si la version a changé ou si la ligne est supprimée.
     */
    public boolean update(ParentEleve pe, Connection conn) throws SQLException {
        String sql = """
            UPDATE ParentEleve SET
                lienParente = ?,
                estContactPrincipal = ?,
                estResponsableFinancier = ?,
                estResponsableLegal = ?,
                estContactUrgence = ?,
                peutRecuperer = ?,
                version = version + 1, updated_at = NOW(3)
            WHERE idEcole = ? AND idParentEleve = ? AND version = ? AND deleted_at IS NULL
            """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {

            int i = 1;
            ps.setString(i++, pe.getLienParente());
            ps.setBoolean(i++, pe.isEstContactPrincipal());
            ps.setBoolean(i++, pe.isEstResponsableFinancier());
            ps.setBoolean(i++, pe.isEstResponsableLegal());
            ps.setBoolean(i++, pe.isEstContactUrgence());
            ps.setBoolean(i++, pe.isPeutRecuperer());

            ps.setString(i++, pe.getIdEcole());
            ps.setString(i++, pe.getIdParentEleve());
            ps.setLong(i, pe.getVersion() != null ? pe.getVersion() : 1L);

            boolean ok = ps.executeUpdate() > 0;
            if (ok) pe.setVersion((pe.getVersion() != null ? pe.getVersion() : 1L) + 1);
            return ok;
        }
    }

    /**
     * Change le contact principal d'un élève.
     * Retire l'ancien flag puis l'attribue au nouveau lien.
     * À exécuter dans une transaction (2 UPDATE).
     */
    public boolean changerContactPrincipal(String idEcole, String idEleve,
                                           String idParentEleveNouveau) {
        String sqlRetirer = """
            UPDATE ParentEleve SET
                estContactPrincipal = 0,
                version = version + 1, updated_at = NOW(3)
            WHERE idEcole = ? AND idEleve = ? AND estContactPrincipal = 1
              AND deleted_at IS NULL
            """;

        String sqlAttribuer = """
            UPDATE ParentEleve SET
                estContactPrincipal = 1,
                version = version + 1, updated_at = NOW(3)
            WHERE idEcole = ? AND idParentEleve = ? AND deleted_at IS NULL
            """;

        Connection conn = null;
        try {
            conn = Database.getConnexion();
            conn.setAutoCommit(false);

            try (PreparedStatement ps = conn.prepareStatement(sqlRetirer)) {
                ps.setString(1, idEcole);
                ps.setString(2, idEleve);
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(sqlAttribuer)) {
                ps.setString(1, idEcole);
                ps.setString(2, idParentEleveNouveau);
                ps.executeUpdate();
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            System.err.println("Erreur changerContactPrincipal : " + e.getMessage());
            return false;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {}
            }
        }
    }

    /**
     * Change le payeur principal d'un élève.
     */
    public boolean changerPayeurPrincipal(String idEcole, String idEleve,
                                          String idParentEleveNouveau) {
        String sqlRetirer = """
            UPDATE ParentEleve SET
                estResponsableFinancier = 0,
                version = version + 1, updated_at = NOW(3)
            WHERE idEcole = ? AND idEleve = ? AND estResponsableFinancier = 1
              AND deleted_at IS NULL
            """;

        String sqlAttribuer = """
            UPDATE ParentEleve SET
                estResponsableFinancier = 1,
                version = version + 1, updated_at = NOW(3)
            WHERE idEcole = ? AND idParentEleve = ? AND deleted_at IS NULL
            """;

        Connection conn = null;
        try {
            conn = Database.getConnexion();
            conn.setAutoCommit(false);

            try (PreparedStatement ps = conn.prepareStatement(sqlRetirer)) {
                ps.setString(1, idEcole);
                ps.setString(2, idEleve);
                ps.executeUpdate();
            }

            try (PreparedStatement ps = conn.prepareStatement(sqlAttribuer)) {
                ps.setString(1, idEcole);
                ps.setString(2, idParentEleveNouveau);
                ps.executeUpdate();
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            System.err.println("Erreur changerPayeurPrincipal : " + e.getMessage());
            return false;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {}
            }
        }
    }

    // ============================================================
    // DELETE (SOFT)
    // ============================================================

    public boolean softDelete(String idEcole, String idParentEleve) {
        String sql = """
            UPDATE ParentEleve
            SET deleted_at = NOW(3), version = version + 1, updated_at = NOW(3)
            WHERE idEcole = ? AND idParentEleve = ? AND deleted_at IS NULL
            """;
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            ps.setString(2, idParentEleve);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur softDelete parentEleve : " + e.getMessage());
            return false;
        }
    }

    // ============================================================
    // VÉRIFICATION DES CONFLITS (avant INSERT)
    // ============================================================

    private void verifierConflits(ParentEleve pe, Connection conn) throws SQLException {
        // 1. Un parent ne peut être lié qu'une seule fois à un élève
        if (lienExisteAvecConnexion(pe.getIdEcole(), pe.getIdParent(), pe.getIdEleve(), conn)) {
            throw new SQLException("Ce parent est déjà lié à cet élève.");
        }

        // 2. Un seul contact principal par élève
        if (pe.isEstContactPrincipal()
                && contactPrincipalExisteAvecConnexion(pe.getIdEcole(), pe.getIdEleve(), conn)) {
            throw new SQLException("Un contact principal existe déjà pour cet élève. "
                    + "Utilisez changerContactPrincipal() pour le remplacer.");
        }

        // 3. Un seul payeur principal par élève
        if (pe.isEstResponsableFinancier()
                && payeurPrincipalExisteAvecConnexion(pe.getIdEcole(), pe.getIdEleve(), conn)) {
            throw new SQLException("Un payeur principal existe déjà pour cet élève. "
                    + "Utilisez changerPayeurPrincipal() pour le remplacer.");
        }
    }

    private boolean lienExisteAvecConnexion(String idEcole, String idParent, String idEleve,
                                            Connection conn) throws SQLException {
        String sql = """
            SELECT COUNT(*) FROM ParentEleve
            WHERE idEcole = ? AND idParent = ? AND idEleve = ? AND deleted_at IS NULL
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            ps.setString(2, idParent);
            ps.setString(3, idEleve);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private boolean contactPrincipalExisteAvecConnexion(String idEcole, String idEleve,
                                                        Connection conn) throws SQLException {
        String sql = """
            SELECT COUNT(*) FROM ParentEleve
            WHERE idEcole = ? AND idEleve = ? AND estContactPrincipal = 1
              AND deleted_at IS NULL
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            ps.setString(2, idEleve);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private boolean payeurPrincipalExisteAvecConnexion(String idEcole, String idEleve,
                                                       Connection conn) throws SQLException {
        String sql = """
            SELECT COUNT(*) FROM ParentEleve
            WHERE idEcole = ? AND idEleve = ? AND estResponsableFinancier = 1
              AND deleted_at IS NULL
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            ps.setString(2, idEleve);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    // ============================================================
    // MAPPING
    // ============================================================

    private ParentEleve mapToParentEleve(ResultSet rs) throws SQLException {
        ParentEleve pe = new ParentEleve();
        pe.setIdParentEleve(rs.getString("idParentEleve"));
        pe.setIdEcole(rs.getString("idEcole"));
        pe.setIdParent(rs.getString("idParent"));
        pe.setIdEleve(rs.getString("idEleve"));

        pe.setLienParente(rs.getString("lienParente"));
        pe.setEstContactPrincipal(rs.getBoolean("estContactPrincipal"));
        pe.setEstResponsableFinancier(rs.getBoolean("estResponsableFinancier"));
        pe.setEstResponsableLegal(rs.getBoolean("estResponsableLegal"));
        pe.setEstContactUrgence(rs.getBoolean("estContactUrgence"));
        pe.setPeutRecuperer(rs.getBoolean("peutRecuperer"));

        pe.setVersion(rs.getLong("version"));

        Timestamp deletedAt = rs.getTimestamp("deleted_at");
        if (deletedAt != null) pe.setDeletedAt(deletedAt.toLocalDateTime());
        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) pe.setCreatedAt(createdAt.toLocalDateTime());
        Timestamp updatedAt = rs.getTimestamp("updated_at");
        if (updatedAt != null) pe.setUpdatedAt(updatedAt.toLocalDateTime());

        return pe;
    }
}