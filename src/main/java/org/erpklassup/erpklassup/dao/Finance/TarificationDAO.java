// dao/Finance/TarificationDAO.java
package org.erpklassup.erpklassup.dao.Finance;

import org.erpklassup.erpklassup.Database;
import org.erpklassup.erpklassup.models.Finance.Tarification;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class TarificationDAO {

    private static final String COLONNES =
            "idTarification, idEcole, idNiveau, idFiliere, idAnnee, idTypeFrais, "
                    + "typeInscriptionCible, montant, version, deleted_at, created_at, updated_at";

    private final TrancheTarificationDAO trancheDAO = new TrancheTarificationDAO();

    // ========== CREATE (dans la transaction du service) ==========
    public boolean create(Tarification t, Connection conn) throws SQLException {
        if (t.getIdTarification() == null || t.getIdTarification().isBlank()) {
            t.setIdTarification(UUID.randomUUID().toString());
        }
        String sql = "INSERT INTO Tarification (idTarification, idEcole, idNiveau, idFiliere, "
                + "idAnnee, idTypeFrais, typeInscriptionCible, montant) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, t.getIdTarification());
            ps.setString(2, t.getIdEcole());
            ps.setString(3, t.getIdNiveau());
            ps.setString(4, t.getIdFiliere());                 // null accepté
            ps.setString(5, t.getIdAnnee());
            ps.setString(6, t.getIdTypeFrais());
            ps.setString(7, t.getTypeInscriptionCible() != null
                    ? t.getTypeInscriptionCible() : "TOUS");
            ps.setBigDecimal(8, t.getMontant());
            return ps.executeUpdate() > 0;
        }
    }

    // ========== READ ==========
    public Optional<Tarification> findById(String idTarification) {
        return lister("WHERE idTarification = ? AND deleted_at IS NULL", idTarification)
                .stream().findFirst();
    }

    public List<Tarification> findByEcole(String idEcole) {
        return lister("WHERE idEcole = ? AND deleted_at IS NULL "
                + "ORDER BY idAnnee, idNiveau, idTypeFrais", idEcole);
    }

    public List<Tarification> findByAnnee(String idEcole, String idAnnee) {
        return lister("WHERE idEcole = ? AND idAnnee = ? AND deleted_at IS NULL "
                + "ORDER BY idNiveau, idTypeFrais", idEcole, idAnnee);
    }

    public List<Tarification> findByNiveau(String idEcole, String idNiveau, String idAnnee) {
        return lister("WHERE idEcole = ? AND idNiveau = ? AND idAnnee = ? AND deleted_at IS NULL "
                + "ORDER BY idTypeFrais, idFiliere", idEcole, idNiveau, idAnnee);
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
        return lister("WHERE idEcole = ? AND idNiveau = ? AND idAnnee = ? "
                        + "AND idTypeFrais = ? AND deleted_at IS NULL "
                        + "AND (typeInscriptionCible = 'TOUS' OR typeInscriptionCible = ?) "
                        + "AND (idFiliere = ? OR idFiliere IS NULL) "
                        + "ORDER BY (idFiliere IS NULL) ASC, (typeInscriptionCible = 'TOUS') ASC "
                        + "LIMIT 1",
                idEcole, idNiveau, idAnnee, idTypeFrais, typeInscription, idFiliere)
                .stream().findFirst();
    }

    /** Un tarif TOUS est incompatible avec un tarif ciblé du même contexte. */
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
                + "AND (typeInscriptionCible = ? OR typeInscriptionCible = 'TOUS' OR ? = 'TOUS') "
                + "AND (? IS NULL OR idTarification <> ?) "
                + "LIMIT 1";

        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            lier(ps, idEcole, idNiveau, idAnnee, idTypeFrais, idFiliere, idFiliere,
                    typeInscriptionCible, typeInscriptionCible, idAExclure, idAExclure);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            System.err.println("Erreur existeTarif : " + e.getMessage());
            return true; // en cas de doute, on bloque
        }
    }

    /** Charge les tarifs et leurs tranches. Renvoie une liste vide en cas d'erreur. */
    private List<Tarification> lister(String clause, String... parametres) {
        String sql = "SELECT " + COLONNES + " FROM Tarification " + clause;

        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            lier(ps, parametres);
            List<Tarification> resultats = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) resultats.add(mapToTarification(rs));
            }

            var parTarif = trancheDAO.findByTarifications(
                    resultats.stream().map(Tarification::getIdTarification).toList(), conn);
            for (Tarification t : resultats) {
                t.setTranches(parTarif.get(t.getIdTarification()));
            }
            return resultats;
        } catch (SQLException e) {
            System.err.println("Erreur lecture Tarification : " + e.getMessage());
            return new ArrayList<>();
        }
    }

    // ========== UPDATE (dans la transaction du service) ==========
    public boolean update(Tarification t, Connection conn) throws SQLException {
        String sql = "UPDATE Tarification SET idNiveau = ?, idFiliere = ?, idAnnee = ?, "
                + "idTypeFrais = ?, typeInscriptionCible = ?, montant = ?, "
                + "version = version + 1, updated_at = NOW(3) "
                + "WHERE idTarification = ? AND idEcole = ? AND version = ? AND deleted_at IS NULL";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, t.getIdNiveau());
            ps.setString(2, t.getIdFiliere());
            ps.setString(3, t.getIdAnnee());
            ps.setString(4, t.getIdTypeFrais());
            ps.setString(5, t.getTypeInscriptionCible());
            ps.setBigDecimal(6, t.getMontant());
            ps.setString(7, t.getIdTarification());
            ps.setString(8, t.getIdEcole());
            ps.setLong(9, t.getVersion() != null ? t.getVersion() : 1L);
            return ps.executeUpdate() > 0;
        }
    }

    // ========== DELETE (soft, dans la transaction du service) ==========
    public boolean softDelete(String idEcole, String idTarification, long version,
                              Connection conn) throws SQLException {
        String sql = "UPDATE Tarification SET deleted_at = NOW(3), "
                + "version = version + 1, updated_at = NOW(3) "
                + "WHERE idEcole = ? AND idTarification = ? AND version = ? AND deleted_at IS NULL";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            ps.setString(2, idTarification);
            ps.setLong(3, version);
            return ps.executeUpdate() > 0;
        }
    }

    /** Un tarif dont une tranche a été facturée ne doit plus être supprimé. */
    public boolean estUtilise(String idTarification) {
        String sql = "SELECT 1 FROM LigneFacture lf "
                + "JOIN TrancheTarification tr "
                + "ON tr.idTrancheTarification = lf.idTrancheTarification "
                + "WHERE tr.idTarification = ? AND lf.deleted_at IS NULL LIMIT 1";

        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, idTarification);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            System.err.println("Erreur estUtilise Tarification : " + e.getMessage());
            return true;
        }
    }

    public long compterParTypeFrais(String idTypeFrais) {
        String sql = "SELECT COUNT(*) FROM Tarification "
                + "WHERE idTypeFrais = ? AND deleted_at IS NULL";

        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, idTypeFrais);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        } catch (SQLException e) {
            System.err.println("Erreur compterParTypeFrais : " + e.getMessage());
            return 0;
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
    private void lier(PreparedStatement ps, String... parametres) throws SQLException {
        for (int i = 0; i < parametres.length; i++) {
            ps.setString(i + 1, parametres[i]);
        }
    }
}