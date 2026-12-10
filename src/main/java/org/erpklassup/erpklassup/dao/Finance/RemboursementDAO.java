// dao/Finance/RemboursementDAO.java
package org.erpklassup.erpklassup.dao.Finance;

import org.erpklassup.erpklassup.Database;
import org.erpklassup.erpklassup.models.Finance.Remboursement;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class RemboursementDAO {

    private static final String COLONNES =
            "idRemboursement, idEcole, idPaiementOrigine, idEleve, idAnnee, "
                    + "numeroRemboursement, montant, modeRemboursement, motif, "
                    + "dateRemboursement, statut, accordePar, version, created_at, updated_at";

    // ==========================================
    // ÉCRITURES TRANSACTIONNELLES
    // ==========================================

    public void inserer(Connection conn, Remboursement r) throws SQLException {
        String sql = "INSERT INTO Remboursement (idRemboursement, idEcole, idPaiementOrigine, "
                + "idEleve, idAnnee, numeroRemboursement, montant, modeRemboursement, "
                + "motif, dateRemboursement, statut, accordePar) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, r.getIdRemboursement());
            ps.setString(2, r.getIdEcole());
            ps.setString(3, r.getIdPaiementOrigine());
            ps.setString(4, r.getIdEleve());
            ps.setString(5, r.getIdAnnee());
            ps.setString(6, r.getNumeroRemboursement());
            ps.setBigDecimal(7, r.getMontant());
            ps.setString(8, r.getModeRemboursement());
            ps.setString(9, r.getMotif());
            ps.setDate(10, Date.valueOf(r.getDateRemboursement()));
            ps.setString(11, r.getStatut());
            ps.setString(12, r.getAccordePar());
            ps.executeUpdate();
        }
    }

    public Optional<Remboursement> verrouiller(Connection conn, String idRemboursement)
            throws SQLException {

        String sql = "SELECT " + COLONNES + " FROM Remboursement "
                + "WHERE idRemboursement = ? AND deleted_at IS NULL FOR UPDATE";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idRemboursement);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapper(rs));
            }
        }
        return Optional.empty();
    }

    public void annuler(Connection conn, String idRemboursement, String idUtilisateur)
            throws SQLException {

        // Pas de colonne d'annulation dédiée : on trace via l'audit, statut seul.
        String sql = "UPDATE Remboursement SET statut = 'ANNULE', accordePar = ?, "
                + "updated_at = NOW(3), version = version + 1 "
                + "WHERE idRemboursement = ? AND statut = 'VALIDE' AND deleted_at IS NULL";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idUtilisateur);
            ps.setString(2, idRemboursement);
            ps.executeUpdate();
        }
    }

    /** Total déjà remboursé (VALIDE) contre un paiement, verrou de lecture dans la transaction. */
    public BigDecimal totalRembourseValide(Connection conn, String idPaiement) throws SQLException {
        String sql = "SELECT COALESCE(SUM(montant), 0) FROM Remboursement "
                + "WHERE idPaiementOrigine = ? AND statut = 'VALIDE' AND deleted_at IS NULL";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idPaiement);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            }
        }
    }

    // ==========================================
    // LECTURES AUTONOMES
    // ==========================================

    public Optional<Remboursement> findById(String idRemboursement) {
        String sql = "SELECT " + COLONNES + " FROM Remboursement "
                + "WHERE idRemboursement = ? AND deleted_at IS NULL";

        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, idRemboursement);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapper(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur findById Remboursement : " + e.getMessage());
        }
        return Optional.empty();
    }

    public List<Remboursement> findByEleve(String idEcole, String idEleve, String idAnnee) {
        String sql = "SELECT " + COLONNES + " FROM Remboursement "
                + "WHERE idEcole = ? AND idEleve = ? AND idAnnee = ? AND deleted_at IS NULL "
                + "ORDER BY dateRemboursement DESC, created_at DESC";

        return lister(sql, idEcole, idEleve, idAnnee);
    }

    public List<Remboursement> findByPaiement(String idEcole, String idPaiement) {
        String sql = "SELECT " + COLONNES + " FROM Remboursement "
                + "WHERE idEcole = ? AND idPaiementOrigine = ? AND deleted_at IS NULL "
                + "ORDER BY created_at DESC";

        List<Remboursement> resultats = new ArrayList<>();

        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, idEcole);
            ps.setString(2, idPaiement);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) resultats.add(mapper(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur findByPaiement Remboursement : " + e.getMessage());
        }
        return resultats;
    }

    /** Journal des remboursements d'une journée (sortie de caisse). */
    public List<Remboursement> journal(String idEcole, LocalDate jour, String idAgent) {
        String sql = "SELECT " + COLONNES + " FROM Remboursement "
                + "WHERE idEcole = ? AND dateRemboursement = ? AND deleted_at IS NULL "
                + "AND (? IS NULL OR accordePar = ?) ORDER BY created_at";

        List<Remboursement> resultats = new ArrayList<>();

        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, idEcole);
            ps.setDate(2, Date.valueOf(jour));
            ps.setString(3, idAgent);
            ps.setString(4, idAgent);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) resultats.add(mapper(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur journal Remboursement : " + e.getMessage());
        }
        return resultats;
    }

    private List<Remboursement> lister(String sql, String p1, String p2, String p3) {
        List<Remboursement> resultats = new ArrayList<>();

        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, p1);
            ps.setString(2, p2);
            ps.setString(3, p3);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) resultats.add(mapper(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur liste Remboursement : " + e.getMessage());
        }
        return resultats;
    }

    // ==========================================
    // MAPPING
    // ==========================================

    private Remboursement mapper(ResultSet rs) throws SQLException {
        Remboursement r = new Remboursement();
        r.setIdRemboursement(rs.getString("idRemboursement"));
        r.setIdEcole(rs.getString("idEcole"));
        r.setIdPaiementOrigine(rs.getString("idPaiementOrigine"));
        r.setIdEleve(rs.getString("idEleve"));
        r.setIdAnnee(rs.getString("idAnnee"));
        r.setNumeroRemboursement(rs.getString("numeroRemboursement"));
        r.setMontant(rs.getBigDecimal("montant"));
        r.setModeRemboursement(rs.getString("modeRemboursement"));
        r.setMotif(rs.getString("motif"));

        Date date = rs.getDate("dateRemboursement");
        if (date != null) r.setDateRemboursement(date.toLocalDate());

        r.setStatut(rs.getString("statut"));
        r.setAccordePar(rs.getString("accordePar"));
        r.setVersion(rs.getLong("version"));

        Timestamp cree = rs.getTimestamp("created_at");
        if (cree != null) r.setCreatedAt(cree.toLocalDateTime());
        Timestamp maj = rs.getTimestamp("updated_at");
        if (maj != null) r.setUpdatedAt(maj.toLocalDateTime());

        return r;
    }
}