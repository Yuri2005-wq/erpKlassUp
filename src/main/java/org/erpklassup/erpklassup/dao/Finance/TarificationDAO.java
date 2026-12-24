// dao/Finance/TarificationDAO.java
package org.erpklassup.erpklassup.dao.Finance;

import org.erpklassup.erpklassup.Database;
import org.erpklassup.erpklassup.models.Finance.Tarification;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class TarificationDAO {

    private static final String COLONNES =
            "idTarification, idEcole, idNiveau, idFiliere, idAnnee, idTypeFrais, "
                    + "typeInscriptionCible, montant, dateEcheance, version, "
                    + "deleted_at, created_at, updated_at";

    // ========== CREATE (connexion externe — transactions) ==========
    public boolean create(Tarification t, Connection conn) throws SQLException {
        if (t.getIdTarification() == null || t.getIdTarification().isBlank()) {
            t.setIdTarification(UUID.randomUUID().toString());
        }
        String sql = "INSERT INTO Tarification (idTarification, idEcole, idNiveau, idFiliere, "
                + "idAnnee, idTypeFrais, typeInscriptionCible, montant, dateEcheance) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = 1;
            ps.setString(i++, t.getIdTarification());
            ps.setString(i++, t.getIdEcole());
            ps.setString(i++, t.getIdNiveau());
            ps.setString(i++, t.getIdFiliere());                 // null accepté
            ps.setString(i++, t.getIdAnnee());
            ps.setString(i++, t.getIdTypeFrais());
            ps.setString(i++, t.getTypeInscriptionCible() != null
                    ? t.getTypeInscriptionCible() : "TOUS");
            ps.setBigDecimal(i++, t.getMontant());
            setDate(ps, i, t.getDateEcheance());

            return ps.executeUpdate() > 0;
        }
    }

    // ========== CREATE (autonome) ==========
    public boolean create(Tarification t) {
        if (t.getIdTarification() == null || t.getIdTarification().isBlank()) {
            t.setIdTarification(UUID.randomUUID().toString());
        }
        try (Connection conn = Database.getConnexion()) {
            return create(t, conn);
        } catch (SQLException e) {
            System.err.println("Erreur create Tarification : " + e.getMessage());
            return false;
        }
    }

    // ========== READ ==========
    public Optional<Tarification> findById(String idTarification) {
        String sql = "SELECT " + COLONNES + " FROM Tarification "
                + "WHERE idTarification = ? AND deleted_at IS NULL";

        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, idTarification);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapToTarification(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur findById Tarification : " + e.getMessage());
        }
        return Optional.empty();
    }

    public List<Tarification> findByEcole(String idEcole) {
        String sql = "SELECT " + COLONNES + " FROM Tarification "
                + "WHERE idEcole = ? AND deleted_at IS NULL "
                + "ORDER BY idAnnee, idNiveau, idTypeFrais";

        return lister(sql, idEcole);
    }

    public List<Tarification> findByAnnee(String idEcole, String idAnnee) {
        String sql = "SELECT " + COLONNES + " FROM Tarification "
                + "WHERE idEcole = ? AND idAnnee = ? AND deleted_at IS NULL "
                + "ORDER BY idNiveau, idTypeFrais";

        List<Tarification> resultats = new ArrayList<>();
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, idEcole);
            ps.setString(2, idAnnee);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) resultats.add(mapToTarification(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur findByAnnee Tarification : " + e.getMessage());
        }
        return resultats;
    }

    public List<Tarification> findByNiveau(String idEcole, String idNiveau, String idAnnee) {
        String sql = "SELECT " + COLONNES + " FROM Tarification "
                + "WHERE idEcole = ? AND idNiveau = ? AND idAnnee = ? AND deleted_at IS NULL "
                + "ORDER BY idTypeFrais, idFiliere";

        List<Tarification> resultats = new ArrayList<>();
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, idEcole);
            ps.setString(2, idNiveau);
            ps.setString(3, idAnnee);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) resultats.add(mapToTarification(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur findByNiveau Tarification : " + e.getMessage());
        }
        return resultats;
    }

    /**
     * Recherche le tarif applicable à un contexte précis.
     * Priorité : filière spécifique > fallback @ALL (idFiliere NULL).
     * Priorité : typeInscriptionCible exact > TOUS.
     */
    public Optional<Tarification> findTarifApplicable(String idEcole,
                                                      String idNiveau,
                                                      String idFiliere,
                                                      String idAnnee,
                                                      String idTypeFrais,
                                                      String typeInscription) {
        String sql = "SELECT " + COLONNES + " FROM Tarification "
                + "WHERE idEcole = ? AND idNiveau = ? AND idAnnee = ? "
                + "AND idTypeFrais = ? AND deleted_at IS NULL "
                + "AND (typeInscriptionCible = 'TOUS' OR typeInscriptionCible = ?) "
                + "AND (idFiliere = ? OR idFiliere IS NULL) "
                + "ORDER BY (idFiliere IS NULL) ASC, (typeInscriptionCible = 'TOUS') ASC "
                + "LIMIT 1";

        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, idEcole);
            ps.setString(2, idNiveau);
            ps.setString(3, idAnnee);
            ps.setString(4, idTypeFrais);
            ps.setString(5, typeInscription);
            ps.setString(6, idFiliere);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapToTarification(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur findTarifApplicable : " + e.getMessage());
        }
        return Optional.empty();
    }

    /**
     * Unicité fonctionnelle : (niveau, filière, année, typeFrais, cible).
     * ⚠️ Suppose que la colonne générée tarif_actif inclut typeInscriptionCible
     * (voir correctif SQL en fin de réponse).
     */
    public boolean existeTarif(String idEcole,
                               String idNiveau,
                               String idFiliere,
                               String idAnnee,
                               String idTypeFrais,
                               String typeInscriptionCible,
                               String idAExclure) {
        String sql = "SELECT 1 FROM Tarification "
                + "WHERE idEcole = ? AND idNiveau = ? AND idAnnee = ? "
                + "AND idTypeFrais = ? AND deleted_at IS NULL "
                + "AND (idFiliere = ? OR (idFiliere IS NULL AND ? IS NULL)) "
                + "AND typeInscriptionCible = ? "
                + "AND (? IS NULL OR idTarification <> ?) "
                + "LIMIT 1";

        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, idEcole);
            ps.setString(2, idNiveau);
            ps.setString(3, idAnnee);
            ps.setString(4, idTypeFrais);
            ps.setString(5, idFiliere);
            ps.setString(6, idFiliere);
            ps.setString(7, typeInscriptionCible);
            ps.setString(8, idAExclure);
            ps.setString(9, idAExclure);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            System.err.println("Erreur existeTarif : " + e.getMessage());
            return true; // en cas de doute, on bloque
        }
    }

    private List<Tarification> lister(String sql, String parametre) {
        List<Tarification> resultats = new ArrayList<>();
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, parametre);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) resultats.add(mapToTarification(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur liste Tarification : " + e.getMessage());
        }
        return resultats;
    }

    // ========== UPDATE (connexion externe — transactions) ==========
    public boolean update(Tarification t, Connection conn) throws SQLException {
        String sql = "UPDATE Tarification SET idNiveau = ?, idFiliere = ?, idAnnee = ?, "
                + "idTypeFrais = ?, typeInscriptionCible = ?, montant = ?, dateEcheance = ?, "
                + "version = version + 1, updated_at = NOW(3) "
                + "WHERE idTarification = ? AND idEcole = ? AND version = ? AND deleted_at IS NULL";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = 1;
            ps.setString(i++, t.getIdNiveau());
            ps.setString(i++, t.getIdFiliere());
            ps.setString(i++, t.getIdAnnee());
            ps.setString(i++, t.getIdTypeFrais());
            ps.setString(i++, t.getTypeInscriptionCible());
            ps.setBigDecimal(i++, t.getMontant());
            setDate(ps, i++, t.getDateEcheance());
            ps.setString(i++, t.getIdTarification());
            ps.setString(i++, t.getIdEcole());
            ps.setLong(i, t.getVersion() != null ? t.getVersion() : 1L);

            boolean ok = ps.executeUpdate() > 0;
            if (ok) t.incrementerVersion();
            return ok;
        }
    }

    // ========== UPDATE (autonome) ==========
    public boolean update(Tarification t) {
        try (Connection conn = Database.getConnexion()) {
            return update(t, conn);
        } catch (SQLException e) {
            System.err.println("Erreur update Tarification : " + e.getMessage());
            return false;
        }
    }

    // ========== DELETE (soft) ==========
    public boolean softDelete(String idEcole, String idTarification, long version) {
        String sql = "UPDATE Tarification SET deleted_at = NOW(3), "
                + "version = version + 1, updated_at = NOW(3) "
                + "WHERE idEcole = ? AND idTarification = ? AND version = ? AND deleted_at IS NULL";

        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, idEcole);
            ps.setString(2, idTarification);
            ps.setLong(3, version);
            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("Erreur suppression Tarification : " + e.getMessage());
            return false;
        }
    }

    /**
     * Un tarif déjà utilisé par une facture ou une échéance ne doit plus être supprimé.
     * ⚠️ Adapte les tables référencées à ton schéma réel.
     */
    public boolean estUtilise(String idTarification) {
        String sql = "SELECT 1 FROM LigneFacture WHERE idTarification = ? AND deleted_at IS NULL "
                + "UNION ALL "
                + "SELECT 1 FROM Echeance WHERE idTarification = ? AND deleted_at IS NULL "
                + "LIMIT 1";

        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, idTarification);
            ps.setString(2, idTarification);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            System.err.println("Erreur estUtilise Tarification : " + e.getMessage());
            return true;
        }
    }

    // ========== MAPPING ==========
    private Tarification mapToTarification(ResultSet rs) throws SQLException {
        Tarification t = new Tarification();
        t.setIdTarification(rs.getString("idTarification"));
        t.setIdEcole(rs.getString("idEcole"));
        t.setIdNiveau(rs.getString("idNiveau"));
        t.setIdFiliere(rs.getString("idFiliere"));
        t.setIdAnnee(rs.getString("idAnnee"));
        t.setIdTypeFrais(rs.getString("idTypeFrais"));
        t.setTypeInscriptionCible(rs.getString("typeInscriptionCible"));
        t.setMontant(rs.getBigDecimal("montant"));

        Date d = rs.getDate("dateEcheance");
        if (d != null) t.setDateEcheance(d.toLocalDate());

        t.setVersion(rs.getLong("version"));

        Timestamp deleted = rs.getTimestamp("deleted_at");
        if (deleted != null) t.setDeletedAt(deleted.toLocalDateTime());

        Timestamp cree = rs.getTimestamp("created_at");
        if (cree != null) t.setCreatedAt(cree.toLocalDateTime());

        Timestamp maj = rs.getTimestamp("updated_at");
        if (maj != null) t.setUpdatedAt(maj.toLocalDateTime());

        return t;
    }

    // ========== HELPERS ==========
    private void setDate(PreparedStatement ps, int index, LocalDate date) throws SQLException {
        if (date == null) {
            ps.setNull(index, Types.DATE);
        } else {
            ps.setDate(index, Date.valueOf(date));
        }
    }
}