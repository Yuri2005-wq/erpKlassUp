// dao/Finance/PaiementDAO.java
package org.erpklassup.erpklassup.dao.Finance;

import org.erpklassup.erpklassup.Database;
import org.erpklassup.erpklassup.models.Finance.LignePaiement;
import org.erpklassup.erpklassup.models.Finance.Paiement;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PaiementDAO {

    private static final String COLONNES =
            "idPaiement, idEcole, idEleve, idParentPayeur, idAnnee, numeroRecu, "
                    + "montantTotal, modePaiement, operateurMobile, referencePaiement, "
                    + "datePaiement, encaissePar, statut, dateAnnulation, annulePar, "
                    + "motifAnnulation, version";

    // ==========================================
    // ÉCRITURES TRANSACTIONNELLES
    // ==========================================

    public void inserer(Connection conn, Paiement p) throws SQLException {
        String sql = "INSERT INTO Paiement (idPaiement, idEcole, idEleve, idParentPayeur, "
                + "idAnnee, numeroRecu, montantTotal, modePaiement, operateurMobile, "
                + "referencePaiement, datePaiement, encaissePar, statut) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getIdPaiement());
            ps.setString(2, p.getIdEcole());
            ps.setString(3, p.getIdEleve());
            ps.setString(4, p.getIdParentPayeur());
            ps.setString(5, p.getIdAnnee());
            ps.setString(6, p.getNumeroRecu());
            ps.setBigDecimal(7, p.getMontantTotal());
            ps.setString(8, p.getModePaiement());
            ps.setString(9, p.getOperateurMobile());
            ps.setString(10, p.getReferencePaiement());
            ps.setTimestamp(11, Timestamp.valueOf(p.getDatePaiement()));
            ps.setString(12, p.getEncaissePar());
            ps.setString(13, p.getStatut());

            ps.executeUpdate();
        }
    }

    public void insererLignes(Connection conn, List<LignePaiement> lignes) throws SQLException {
        if (lignes.isEmpty()) return;

        String sql = "INSERT INTO LignePaiement (idLignePaiement, idEcole, idPaiement, "
                + "idLigneFacture, idTypeFrais, montant) VALUES (?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (LignePaiement l : lignes) {
                ps.setString(1, l.getIdLignePaiement());
                ps.setString(2, l.getIdEcole());
                ps.setString(3, l.getIdPaiement());
                ps.setString(4, l.getIdLigneFacture());
                ps.setString(5, l.getIdTypeFrais());
                ps.setBigDecimal(6, l.getMontant());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public Optional<Paiement> verrouiller(Connection conn, String idPaiement) throws SQLException {
        String sql = "SELECT " + COLONNES + " FROM Paiement "
                + "WHERE idPaiement = ? AND deleted_at IS NULL FOR UPDATE";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idPaiement);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapper(rs));
            }
        }
        return Optional.empty();
    }

    public void annuler(Connection conn, String idPaiement, String motif, String idUtilisateur)
            throws SQLException {

        String sql = "UPDATE Paiement SET statut = 'ANNULE', dateAnnulation = NOW(3), "
                + "annulePar = ?, motifAnnulation = ?, "
                + "updated_at = NOW(3), version = version + 1 "
                + "WHERE idPaiement = ? AND statut = 'VALIDE' AND deleted_at IS NULL";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idUtilisateur);
            ps.setString(2, motif);
            ps.setString(3, idPaiement);
            ps.executeUpdate();
        }
    }

    /** Rattache une avance (idLigneFacture NULL) à une ligne de facture. */
    public void imputerAvance(Connection conn, String idLignePaiement, String idLigneFacture)
            throws SQLException {

        String sql = "UPDATE LignePaiement SET idLigneFacture = ?, "
                + "updated_at = NOW(3), version = version + 1 "
                + "WHERE idLignePaiement = ? AND idLigneFacture IS NULL AND deleted_at IS NULL";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idLigneFacture);
            ps.setString(2, idLignePaiement);

            if (ps.executeUpdate() == 0) {
                throw new SQLException("Avance introuvable ou déjà imputée : " + idLignePaiement);
            }
        }
    }

    public Optional<LignePaiement> verrouillerLigne(Connection conn, String idLignePaiement)
            throws SQLException {

        String sql = "SELECT idLignePaiement, idEcole, idPaiement, idLigneFacture, "
                + "idTypeFrais, montant, version FROM LignePaiement "
                + "WHERE idLignePaiement = ? AND deleted_at IS NULL FOR UPDATE";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idLignePaiement);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapperLigne(rs));
            }
        }
        return Optional.empty();
    }

    // ==========================================
    // LECTURES AUTONOMES
    // ==========================================

    public Optional<Paiement> findById(String idPaiement) {
        String sql = "SELECT " + COLONNES + " FROM Paiement "
                + "WHERE idPaiement = ? AND deleted_at IS NULL";

        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, idPaiement);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Paiement p = mapper(rs);
                    p.getLignes().addAll(findLignes(conn, idPaiement));
                    return Optional.of(p);
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur findById Paiement : " + e.getMessage());
        }
        return Optional.empty();
    }

    public Optional<Paiement> findByNumeroRecu(String idEcole, String numeroRecu) {
        String sql = "SELECT " + COLONNES + " FROM Paiement "
                + "WHERE idEcole = ? AND numeroRecu = ? AND deleted_at IS NULL";

        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, idEcole);
            ps.setString(2, numeroRecu);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Paiement p = mapper(rs);
                    p.getLignes().addAll(findLignes(conn, p.getIdPaiement()));
                    return Optional.of(p);
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur findByNumeroRecu : " + e.getMessage());
        }
        return Optional.empty();
    }

    public List<LignePaiement> findLignes(Connection conn, String idPaiement) throws SQLException {
        String sql = "SELECT idLignePaiement, idEcole, idPaiement, idLigneFacture, "
                + "idTypeFrais, montant, version FROM LignePaiement "
                + "WHERE idPaiement = ? AND deleted_at IS NULL";

        List<LignePaiement> lignes = new ArrayList<>();

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idPaiement);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lignes.add(mapperLigne(rs));
            }
        }
        return lignes;
    }

    public List<Paiement> findByEleve(String idEcole, String idEleve, String idAnnee) {
        String sql = "SELECT " + COLONNES + " FROM Paiement "
                + "WHERE idEcole = ? AND idEleve = ? AND idAnnee = ? AND deleted_at IS NULL "
                + "ORDER BY datePaiement DESC";

        List<Paiement> paiements = new ArrayList<>();

        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, idEcole);
            ps.setString(2, idEleve);
            ps.setString(3, idAnnee);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) paiements.add(mapper(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur findByEleve Paiement : " + e.getMessage());
        }
        return paiements;
    }

    /** Journal de caisse d'une journée, filtrable par caissier. */
    public List<Paiement> journal(String idEcole, LocalDate jour, String idCaissier) {
        String sql = "SELECT " + COLONNES + " FROM Paiement "
                + "WHERE idEcole = ? AND DATE(datePaiement) = ? AND deleted_at IS NULL "
                + "AND (? IS NULL OR encaissePar = ?) "
                + "ORDER BY datePaiement";

        List<Paiement> paiements = new ArrayList<>();

        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, idEcole);
            ps.setDate(2, Date.valueOf(jour));
            ps.setString(3, idCaissier);
            ps.setString(4, idCaissier);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) paiements.add(mapper(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur journal de caisse : " + e.getMessage());
        }
        return paiements;
    }

    /** Avances non encore imputées d'un élève (idLigneFacture NULL, paiement valide). */
    public List<LignePaiement> avancesDisponibles(String idEcole, String idEleve, String idAnnee) {
        String sql = "SELECT lp.idLignePaiement, lp.idEcole, lp.idPaiement, lp.idLigneFacture, "
                + "lp.idTypeFrais, lp.montant, lp.version FROM LignePaiement lp "
                + "JOIN Paiement p ON p.idPaiement = lp.idPaiement "
                + "WHERE p.idEcole = ? AND p.idEleve = ? AND p.idAnnee = ? "
                + "  AND lp.idLigneFacture IS NULL AND lp.deleted_at IS NULL "
                + "  AND p.statut = 'VALIDE' AND p.deleted_at IS NULL "
                + "ORDER BY p.datePaiement";

        List<LignePaiement> avances = new ArrayList<>();

        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, idEcole);
            ps.setString(2, idEleve);
            ps.setString(3, idAnnee);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) avances.add(mapperLigne(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur avancesDisponibles : " + e.getMessage());
        }
        return avances;
    }

    /** Détecte une référence Mobile Money déjà saisie (avertissement, pas blocage). */
    public boolean referenceDejaUtilisee(String idEcole, String modePaiement, String reference) {
        if (reference == null || reference.isBlank()) return false;

        String sql = "SELECT 1 FROM Paiement WHERE idEcole = ? AND modePaiement = ? "
                + "AND referencePaiement = ? AND statut = 'VALIDE' AND deleted_at IS NULL LIMIT 1";

        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, idEcole);
            ps.setString(2, modePaiement);
            ps.setString(3, reference.trim());

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            System.err.println("Erreur referenceDejaUtilisee : " + e.getMessage());
            return false;
        }
    }

    /** Total encaissé par mode de paiement sur une journée (rapprochement de caisse). */
    public List<Object[]> totauxParMode(String idEcole, LocalDate jour, String idCaissier) {
        String sql = "SELECT modePaiement, COALESCE(operateurMobile, ''), "
                + "COUNT(*), COALESCE(SUM(montantTotal), 0) FROM Paiement "
                + "WHERE idEcole = ? AND DATE(datePaiement) = ? AND statut = 'VALIDE' "
                + "AND deleted_at IS NULL AND (? IS NULL OR encaissePar = ?) "
                + "GROUP BY modePaiement, operateurMobile ORDER BY modePaiement";

        List<Object[]> totaux = new ArrayList<>();

        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, idEcole);
            ps.setDate(2, Date.valueOf(jour));
            ps.setString(3, idCaissier);
            ps.setString(4, idCaissier);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    totaux.add(new Object[]{
                            rs.getString(1), rs.getString(2),
                            rs.getInt(3), rs.getBigDecimal(4)
                    });
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur totauxParMode : " + e.getMessage());
        }
        return totaux;
    }

    // ==========================================
    // MAPPING
    // ==========================================

    private Paiement mapper(ResultSet rs) throws SQLException {
        Paiement p = new Paiement();
        p.setIdPaiement(rs.getString("idPaiement"));
        p.setIdEcole(rs.getString("idEcole"));
        p.setIdEleve(rs.getString("idEleve"));
        p.setIdParentPayeur(rs.getString("idParentPayeur"));
        p.setIdAnnee(rs.getString("idAnnee"));
        p.setNumeroRecu(rs.getString("numeroRecu"));
        p.setMontantTotal(rs.getBigDecimal("montantTotal"));
        p.setModePaiement(rs.getString("modePaiement"));
        p.setOperateurMobile(rs.getString("operateurMobile"));
        p.setReferencePaiement(rs.getString("referencePaiement"));

        Timestamp date = rs.getTimestamp("datePaiement");
        if (date != null) p.setDatePaiement(date.toLocalDateTime());

        p.setEncaissePar(rs.getString("encaissePar"));
        p.setStatut(rs.getString("statut"));

        Timestamp annulation = rs.getTimestamp("dateAnnulation");
        if (annulation != null) p.setDateAnnulation(annulation.toLocalDateTime());

        p.setAnnulePar(rs.getString("annulePar"));
        p.setMotifAnnulation(rs.getString("motifAnnulation"));
        p.setVersion(rs.getLong("version"));
        return p;
    }

    private LignePaiement mapperLigne(ResultSet rs) throws SQLException {
        LignePaiement l = new LignePaiement();
        l.setIdLignePaiement(rs.getString("idLignePaiement"));
        l.setIdEcole(rs.getString("idEcole"));
        l.setIdPaiement(rs.getString("idPaiement"));
        l.setIdLigneFacture(rs.getString("idLigneFacture"));
        l.setIdTypeFrais(rs.getString("idTypeFrais"));
        l.setMontant(rs.getBigDecimal("montant"));
        l.setVersion(rs.getLong("version"));
        return l;
    }
    // ====== AJOUTS PaiementDAO : consommation d'avances par remboursement ======

    /** Avances actives d'un paiement, VERROUILLÉES, les plus anciennes d'abord. */
    public List<LignePaiement> verrouillerAvancesActives(Connection conn, String idPaiement)
            throws SQLException {

        String sql = "SELECT idLignePaiement, idEcole, idPaiement, idLigneFacture, "
                + "idTypeFrais, montant, version FROM LignePaiement "
                + "WHERE idPaiement = ? AND idLigneFacture IS NULL AND deleted_at IS NULL "
                + "ORDER BY created_at FOR UPDATE";

        List<LignePaiement> avances = new ArrayList<>();

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idPaiement);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) avances.add(mapperLigne(rs));
            }
        }
        return avances;
    }

    /** Somme des avances encore actives d'un paiement (dans la transaction). */
    public BigDecimal sommeAvancesActives(Connection conn, String idPaiement) throws SQLException {
        String sql = "SELECT COALESCE(SUM(montant), 0) FROM LignePaiement "
                + "WHERE idPaiement = ? AND idLigneFacture IS NULL AND deleted_at IS NULL";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idPaiement);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            }
        }
    }

    /** Réduit le montant d'une ligne d'avance (remboursement partiel de cette avance). */
    public void reduireMontantLigne(Connection conn, String idLignePaiement, BigDecimal nouveauMontant)
            throws SQLException {

        String sql = "UPDATE LignePaiement SET montant = ?, updated_at = NOW(3), "
                + "version = version + 1 WHERE idLignePaiement = ? AND deleted_at IS NULL";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, nouveauMontant);
            ps.setString(2, idLignePaiement);
            ps.executeUpdate();
        }
    }

    /** Soft-delete d'une ligne d'avance entièrement remboursée. */
    public void supprimerLigne(Connection conn, String idLignePaiement) throws SQLException {
        String sql = "UPDATE LignePaiement SET deleted_at = NOW(3), updated_at = NOW(3), "
                + "version = version + 1 WHERE idLignePaiement = ? AND deleted_at IS NULL";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idLignePaiement);
            ps.executeUpdate();
        }
    }
}