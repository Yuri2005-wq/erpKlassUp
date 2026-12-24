// dao/Finance/TypeFraisDAO.java
package org.erpklassup.erpklassup.dao.Finance;

import org.erpklassup.erpklassup.Database;
import org.erpklassup.erpklassup.models.Finance.TypeFrais;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class TypeFraisDAO {

    private static final String COLONNES =
            "idTypeFrais, idEcole, codeFrais, libelle, description, categorie, "
                    + "beneficiaire, estObligatoireInscription, ordreAffichage, version, "
                    + "deleted_at, created_at, updated_at";

    // ========== CREATE (connexion externe — transactions) ==========
    public boolean create(TypeFrais tf, Connection conn) throws SQLException {
        if (tf.getIdTypeFrais() == null || tf.getIdTypeFrais().isBlank()) {
            tf.setIdTypeFrais(UUID.randomUUID().toString());
        }
        String sql = "INSERT INTO TypeFrais (idTypeFrais, idEcole, codeFrais, libelle, "
                + "description, categorie, beneficiaire, estObligatoireInscription, ordreAffichage) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = 1;
            ps.setString(i++, tf.getIdTypeFrais());
            ps.setString(i++, tf.getIdEcole());
            ps.setString(i++, tf.getCodeFrais());
            ps.setString(i++, tf.getLibelle());
            ps.setString(i++, tf.getDescription());
            ps.setString(i++, tf.getCategorie());
            ps.setString(i++, tf.getBeneficiaire());
            ps.setBoolean(i++, tf.isEstObligatoireInscription());
            ps.setInt(i, tf.getOrdreAffichage());

            return ps.executeUpdate() > 0;
        }
    }

    // ========== CREATE (autonome) ==========
    public boolean create(TypeFrais tf) {
        if (tf.getIdTypeFrais() == null || tf.getIdTypeFrais().isBlank()) {
            tf.setIdTypeFrais(UUID.randomUUID().toString());
        }
        try (Connection conn = Database.getConnexion()) {
            return create(tf, conn);
        } catch (SQLException e) {
            System.err.println("Erreur create TypeFrais : " + e.getMessage());
            return false;
        }
    }

    // ========== READ ==========
    public Optional<TypeFrais> findById(String idTypeFrais) {
        String sql = "SELECT " + COLONNES + " FROM TypeFrais "
                + "WHERE idTypeFrais = ? AND deleted_at IS NULL";

        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, idTypeFrais);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapToTypeFrais(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur findById TypeFrais : " + e.getMessage());
        }
        return Optional.empty();
    }

    public List<TypeFrais> findByEcole(String idEcole) {
        String sql = "SELECT " + COLONNES + " FROM TypeFrais "
                + "WHERE idEcole = ? AND deleted_at IS NULL "
                + "ORDER BY ordreAffichage, libelle";

        return lister(sql, idEcole);
    }

    public List<TypeFrais> findByCategorie(String idEcole, String categorie) {
        String sql = "SELECT " + COLONNES + " FROM TypeFrais "
                + "WHERE idEcole = ? AND categorie = ? AND deleted_at IS NULL "
                + "ORDER BY ordreAffichage, libelle";

        List<TypeFrais> resultats = new ArrayList<>();
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, idEcole);
            ps.setString(2, categorie);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) resultats.add(mapToTypeFrais(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur findByCategorie TypeFrais : " + e.getMessage());
        }
        return resultats;
    }

    private List<TypeFrais> lister(String sql, String parametre) {
        List<TypeFrais> resultats = new ArrayList<>();
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, parametre);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) resultats.add(mapToTypeFrais(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur liste TypeFrais : " + e.getMessage());
        }
        return resultats;
    }

    public boolean existeCode(String idEcole, String codeFrais, String idAExclure) {
        String sql = "SELECT 1 FROM TypeFrais WHERE idEcole = ? AND codeFrais = ? "
                + "AND deleted_at IS NULL AND (? IS NULL OR idTypeFrais <> ?) LIMIT 1";

        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, idEcole);
            ps.setString(2, codeFrais);
            ps.setString(3, idAExclure);
            ps.setString(4, idAExclure);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            System.err.println("Erreur existeCode TypeFrais : " + e.getMessage());
            return true; // en cas de doute, on bloque
        }
    }

    // ========== UPDATE (connexion externe — transactions) ==========
    public boolean update(TypeFrais tf, Connection conn) throws SQLException {
        String sql = "UPDATE TypeFrais SET libelle = ?, description = ?, categorie = ?, "
                + "beneficiaire = ?, estObligatoireInscription = ?, ordreAffichage = ?, "
                + "version = version + 1, updated_at = NOW(3) "
                + "WHERE idTypeFrais = ? AND idEcole = ? AND version = ? AND deleted_at IS NULL";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = 1;
            ps.setString(i++, tf.getLibelle());
            ps.setString(i++, tf.getDescription());
            ps.setString(i++, tf.getCategorie());
            ps.setString(i++, tf.getBeneficiaire());
            ps.setBoolean(i++, tf.isEstObligatoireInscription());
            ps.setInt(i++, tf.getOrdreAffichage());
            ps.setString(i++, tf.getIdTypeFrais());
            ps.setString(i++, tf.getIdEcole());
            ps.setLong(i, tf.getVersion() != null ? tf.getVersion() : 1L);

            boolean ok = ps.executeUpdate() > 0;
            if (ok) tf.incrementerVersion();
            return ok;
        }
    }

    // ========== UPDATE (autonome) ==========
    public boolean update(TypeFrais tf) {
        try (Connection conn = Database.getConnexion()) {
            return update(tf, conn);
        } catch (SQLException e) {
            System.err.println("Erreur update TypeFrais : " + e.getMessage());
            return false;
        }
    }

    // ========== DELETE (soft) ==========
    public boolean softDelete(String idEcole, String idTypeFrais, long version) {
        String sql = "UPDATE TypeFrais SET deleted_at = NOW(3), "
                + "version = version + 1, updated_at = NOW(3) "
                + "WHERE idEcole = ? AND idTypeFrais = ? AND version = ? AND deleted_at IS NULL";

        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, idEcole);
            ps.setString(2, idTypeFrais);
            ps.setLong(3, version);
            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("Erreur suppression TypeFrais : " + e.getMessage());
            return false;
        }
    }

    /** Un type de frais déjà utilisé sur une facture ne doit plus être supprimé. */
    public boolean estUtilise(String idTypeFrais) {
        String sql = "SELECT 1 FROM LigneFacture WHERE idTypeFrais = ? AND deleted_at IS NULL "
                + "UNION ALL "
                + "SELECT 1 FROM Tarification WHERE idTypeFrais = ? AND deleted_at IS NULL "
                + "LIMIT 1";

        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, idTypeFrais);
            ps.setString(2, idTypeFrais);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            System.err.println("Erreur estUtilise TypeFrais : " + e.getMessage());
            return true;
        }
    }

    // ========== MAPPING ==========
    private TypeFrais mapToTypeFrais(ResultSet rs) throws SQLException {
        TypeFrais tf = new TypeFrais();
        tf.setIdTypeFrais(rs.getString("idTypeFrais"));
        tf.setIdEcole(rs.getString("idEcole"));
        tf.setCodeFrais(rs.getString("codeFrais"));
        tf.setLibelle(rs.getString("libelle"));
        tf.setDescription(rs.getString("description"));
        tf.setCategorie(rs.getString("categorie"));
        tf.setBeneficiaire(rs.getString("beneficiaire"));
        tf.setEstObligatoireInscription(rs.getBoolean("estObligatoireInscription"));
        tf.setOrdreAffichage(rs.getInt("ordreAffichage"));
        tf.setVersion(rs.getLong("version"));

        Timestamp deleted = rs.getTimestamp("deleted_at");
        if (deleted != null) tf.setDeletedAt(deleted.toLocalDateTime());

        Timestamp cree = rs.getTimestamp("created_at");
        if (cree != null) tf.setCreatedAt(cree.toLocalDateTime());

        Timestamp maj = rs.getTimestamp("updated_at");
        if (maj != null) tf.setUpdatedAt(maj.toLocalDateTime());

        return tf;
    }
}