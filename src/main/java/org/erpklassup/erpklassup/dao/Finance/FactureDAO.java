// dao/Finance/FactureDAO.java
package org.erpklassup.erpklassup.dao.Finance;

import org.erpklassup.erpklassup.Database;
import org.erpklassup.erpklassup.models.Finance.Facture;
import org.erpklassup.erpklassup.models.Finance.LigneFacture;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FactureDAO {

    private static final String COLONNES =
            "idFacture, idEcole, idEleve, idAnnee, idInscription, numeroFacture, "
                    + "dateEmission, dateEcheance, montantBrut, montantRemise, montantNet, "
                    + "montantPaye, statut, emisPar, motifRemise, motifAnnulation, "
                    + "dateAnnulation, annulePar, version";

    // ==========================================
    // ÉCRITURES TRANSACTIONNELLES
    // ==========================================

    public void inserer(Connection conn, Facture f) throws SQLException {
        String sql = "INSERT INTO Facture (idFacture, idEcole, idEleve, idAnnee, "
                + "idInscription, numeroFacture, dateEmission, dateEcheance, montantBrut, "
                + "montantRemise, montantNet, montantPaye, statut, emisPar, motifRemise) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, f.getIdFacture());
            ps.setString(2, f.getIdEcole());
            ps.setString(3, f.getIdEleve());
            ps.setString(4, f.getIdAnnee());
            ps.setString(5, f.getIdInscription());
            ps.setString(6, f.getNumeroFacture());
            ps.setDate(7, Date.valueOf(f.getDateEmission()));
            ps.setDate(8, f.getDateEcheance() == null ? null : Date.valueOf(f.getDateEcheance()));
            ps.setBigDecimal(9, f.getMontantBrut());
            ps.setBigDecimal(10, f.getMontantRemise());
            ps.setBigDecimal(11, f.getMontantNet());
            ps.setBigDecimal(12, f.getMontantPaye());
            ps.setString(13, f.getStatut());
            ps.setString(14, f.getEmisPar());
            ps.setString(15, f.getMotifRemise());

            ps.executeUpdate();
        }
    }

    public void insererLignes(Connection conn, List<LigneFacture> lignes) throws SQLException {
        if (lignes.isEmpty()) return;

        String sql = "INSERT INTO LigneFacture (idLigneFacture, idEcole, idFacture, "
                + "idTypeFrais, libelle, montant, dateEcheance) VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (LigneFacture l : lignes) {
                ps.setString(1, l.getIdLigneFacture());
                ps.setString(2, l.getIdEcole());
                ps.setString(3, l.getIdFacture());
                ps.setString(4, l.getIdTypeFrais());
                ps.setString(5, l.getLibelle());
                ps.setBigDecimal(6, l.getMontant());
                ps.setDate(7, l.getDateEcheance() == null ? null : Date.valueOf(l.getDateEcheance()));
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    /** Charge une facture EN LA VERROUILLANT jusqu'au commit. */
    public Optional<Facture> verrouiller(Connection conn, String idFacture) throws SQLException {
        String sql = "SELECT " + COLONNES + " FROM Facture "
                + "WHERE idFacture = ? AND deleted_at IS NULL FOR UPDATE";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idFacture);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapper(rs));
            }
        }
        return Optional.empty();
    }

    /** Charge une ligne de facture verrouillée, avec son montant déjà imputé. */
    public Optional<LigneFacture> verrouillerLigne(Connection conn, String idLigneFacture)
            throws SQLException {

        String sql = "SELECT idLigneFacture, idEcole, idFacture, idTypeFrais, libelle, "
                + "montant, dateEcheance, version FROM LigneFacture "
                + "WHERE idLigneFacture = ? AND deleted_at IS NULL FOR UPDATE";

        LigneFacture ligne = null;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idLigneFacture);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) ligne = mapperLigne(rs);
            }
        }

        if (ligne != null) {
            ligne.setMontantImpute(montantImpute(conn, idLigneFacture));
        }
        return Optional.ofNullable(ligne);
    }

    /** Somme des imputations VALIDES sur une ligne de facture. */
    public BigDecimal montantImpute(Connection conn, String idLigneFacture) throws SQLException {
        String sql = "SELECT COALESCE(SUM(lp.montant), 0) FROM LignePaiement lp "
                + "JOIN Paiement p ON p.idPaiement = lp.idPaiement "
                + "WHERE lp.idLigneFacture = ? AND lp.deleted_at IS NULL "
                + "AND p.statut = 'VALIDE' AND p.deleted_at IS NULL";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idLigneFacture);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            }
        }
    }

    /**
     * Recalcule montantPaye + statut d'une facture à partir des imputations réelles.
     * Appelée après chaque encaissement et chaque annulation : aucune dérive possible.
     */
    public void recalculerEtatPaiement(Connection conn, String idFacture) throws SQLException {
        String somme = "SELECT COALESCE(SUM(lp.montant), 0) FROM LignePaiement lp "
                + "JOIN LigneFacture lf ON lf.idLigneFacture = lp.idLigneFacture "
                + "JOIN Paiement p ON p.idPaiement = lp.idPaiement "
                + "WHERE lf.idFacture = ? AND lp.deleted_at IS NULL "
                + "AND p.statut = 'VALIDE' AND p.deleted_at IS NULL";

        BigDecimal paye;

        try (PreparedStatement ps = conn.prepareStatement(somme)) {
            ps.setString(1, idFacture);
            try (ResultSet rs = ps.executeQuery()) {
                paye = rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            }
        }

        String sql = "UPDATE Facture SET montantPaye = ?, statut = CASE "
                + "  WHEN statut = 'ANNULEE' THEN 'ANNULEE' "
                + "  WHEN ? >= montantNet AND montantNet > 0 THEN 'PAYEE' "
                + "  WHEN ? > 0 THEN 'PARTIELLE' "
                + "  ELSE 'NON_PAYEE' END, "
                + "updated_at = NOW(3), version = version + 1 "
                + "WHERE idFacture = ? AND deleted_at IS NULL";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, paye);
            ps.setBigDecimal(2, paye);
            ps.setBigDecimal(3, paye);
            ps.setString(4, idFacture);
            ps.executeUpdate();
        }
    }

    public void annuler(Connection conn, String idFacture, String motif, String idUtilisateur)
            throws SQLException {

        String sql = "UPDATE Facture SET statut = 'ANNULEE', motifAnnulation = ?, "
                + "dateAnnulation = NOW(3), annulePar = ?, "
                + "updated_at = NOW(3), version = version + 1 "
                + "WHERE idFacture = ? AND deleted_at IS NULL";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, motif);
            ps.setString(2, idUtilisateur);
            ps.setString(3, idFacture);
            ps.executeUpdate();
        }
    }

    /** Factures touchées par un paiement (pour recalcul après annulation). */
    public List<String> idFacturesDuPaiement(Connection conn, String idPaiement)
            throws SQLException {

        String sql = "SELECT DISTINCT lf.idFacture FROM LignePaiement lp "
                + "JOIN LigneFacture lf ON lf.idLigneFacture = lp.idLigneFacture "
                + "WHERE lp.idPaiement = ? AND lp.deleted_at IS NULL";

        List<String> ids = new ArrayList<>();

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idPaiement);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) ids.add(rs.getString(1));
            }
        }
        return ids;
    }

    // ==========================================
    // LECTURES AUTONOMES
    // ==========================================

    public Optional<Facture> findById(String idFacture) {
        String sql = "SELECT " + COLONNES + " FROM Facture "
                + "WHERE idFacture = ? AND deleted_at IS NULL";

        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, idFacture);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Facture f = mapper(rs);
                    f.getLignes().addAll(findLignes(conn, idFacture));
                    return Optional.of(f);
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur findById Facture : " + e.getMessage());
        }
        return Optional.empty();
    }

    public List<LigneFacture> findLignes(Connection conn, String idFacture) throws SQLException {
        String sql = "SELECT lf.idLigneFacture, lf.idEcole, lf.idFacture, lf.idTypeFrais, "
                + "lf.libelle, lf.montant, lf.dateEcheance, lf.version, "
                + "COALESCE((SELECT SUM(lp.montant) FROM LignePaiement lp "
                + "          JOIN Paiement p ON p.idPaiement = lp.idPaiement "
                + "          WHERE lp.idLigneFacture = lf.idLigneFacture "
                + "            AND lp.deleted_at IS NULL "
                + "            AND p.statut = 'VALIDE' AND p.deleted_at IS NULL), 0) AS impute "
                + "FROM LigneFacture lf "
                + "WHERE lf.idFacture = ? AND lf.deleted_at IS NULL "
                + "ORDER BY lf.dateEcheance IS NULL, lf.dateEcheance, lf.libelle";

        List<LigneFacture> lignes = new ArrayList<>();

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idFacture);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LigneFacture l = mapperLigne(rs);
                    l.setMontantImpute(rs.getBigDecimal("impute"));
                    lignes.add(l);
                }
            }
        }
        return lignes;
    }

    public List<Facture> findByEleve(String idEcole, String idEleve, String idAnnee) {
        String sql = "SELECT " + COLONNES + " FROM Facture "
                + "WHERE idEcole = ? AND idEleve = ? AND idAnnee = ? AND deleted_at IS NULL "
                + "ORDER BY dateEmission DESC";

        List<Facture> factures = new ArrayList<>();

        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, idEcole);
            ps.setString(2, idEleve);
            ps.setString(3, idAnnee);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) factures.add(mapper(rs));
            }

            for (Facture f : factures) {
                f.getLignes().addAll(findLignes(conn, f.getIdFacture()));
            }

        } catch (SQLException e) {
            System.err.println("Erreur findByEleve Facture : " + e.getMessage());
        }
        return factures;
    }

    /** Vrai si une facture non annulée existe déjà pour cette inscription. */
    public boolean existePourInscription(Connection conn, String idInscription)
            throws SQLException {

        String sql = "SELECT 1 FROM Facture WHERE idInscription = ? "
                + "AND statut <> 'ANNULEE' AND deleted_at IS NULL LIMIT 1";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idInscription);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Lignes impayées d'un élève, échéance la plus ancienne d'abord. */
    public List<LigneFacture> lignesImpayees(String idEcole, String idEleve, String idAnnee) {
        String sql = "SELECT lf.idLigneFacture, lf.idEcole, lf.idFacture, lf.idTypeFrais, "
                + "lf.libelle, lf.montant, lf.dateEcheance, lf.version, "
                + "COALESCE((SELECT SUM(lp.montant) FROM LignePaiement lp "
                + "          JOIN Paiement p ON p.idPaiement = lp.idPaiement "
                + "          WHERE lp.idLigneFacture = lf.idLigneFacture "
                + "            AND lp.deleted_at IS NULL "
                + "            AND p.statut = 'VALIDE' AND p.deleted_at IS NULL), 0) AS impute "
                + "FROM LigneFacture lf "
                + "JOIN Facture f ON f.idFacture = lf.idFacture "
                + "WHERE f.idEcole = ? AND f.idEleve = ? AND f.idAnnee = ? "
                + "  AND f.statut <> 'ANNULEE' AND f.deleted_at IS NULL "
                + "  AND lf.deleted_at IS NULL "
                + "HAVING lf.montant > impute "
                + "ORDER BY lf.dateEcheance IS NULL, lf.dateEcheance, lf.libelle";

        List<LigneFacture> lignes = new ArrayList<>();

        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, idEcole);
            ps.setString(2, idEleve);
            ps.setString(3, idAnnee);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    LigneFacture l = mapperLigne(rs);
                    l.setMontantImpute(rs.getBigDecimal("impute"));
                    lignes.add(l);
                }
            }
        } catch (SQLException e) {
            System.err.println("Erreur lignesImpayees : " + e.getMessage());
        }
        return lignes;
    }

    // ==========================================
    // MAPPING
    // ==========================================

    private Facture mapper(ResultSet rs) throws SQLException {
        Facture f = new Facture();
        f.setIdFacture(rs.getString("idFacture"));
        f.setIdEcole(rs.getString("idEcole"));
        f.setIdEleve(rs.getString("idEleve"));
        f.setIdAnnee(rs.getString("idAnnee"));
        f.setIdInscription(rs.getString("idInscription"));
        f.setNumeroFacture(rs.getString("numeroFacture"));

        Date emission = rs.getDate("dateEmission");
        if (emission != null) f.setDateEmission(emission.toLocalDate());

        Date echeance = rs.getDate("dateEcheance");
        if (echeance != null) f.setDateEcheance(echeance.toLocalDate());

        f.setMontantBrut(rs.getBigDecimal("montantBrut"));
        f.setMontantRemise(rs.getBigDecimal("montantRemise"));
        f.setMontantNet(rs.getBigDecimal("montantNet"));
        f.setMontantPaye(rs.getBigDecimal("montantPaye"));
        f.setStatut(rs.getString("statut"));
        f.setEmisPar(rs.getString("emisPar"));
        f.setMotifRemise(rs.getString("motifRemise"));
        f.setMotifAnnulation(rs.getString("motifAnnulation"));

        Timestamp annulation = rs.getTimestamp("dateAnnulation");
        if (annulation != null) f.setDateAnnulation(annulation.toLocalDateTime());

        f.setAnnulePar(rs.getString("annulePar"));
        f.setVersion(rs.getLong("version"));
        return f;
    }

    private LigneFacture mapperLigne(ResultSet rs) throws SQLException {
        LigneFacture l = new LigneFacture();
        l.setIdLigneFacture(rs.getString("idLigneFacture"));
        l.setIdEcole(rs.getString("idEcole"));
        l.setIdFacture(rs.getString("idFacture"));
        l.setIdTypeFrais(rs.getString("idTypeFrais"));
        l.setLibelle(rs.getString("libelle"));
        l.setMontant(rs.getBigDecimal("montant"));

        Date echeance = rs.getDate("dateEcheance");
        if (echeance != null) l.setDateEcheance(echeance.toLocalDate());

        l.setVersion(rs.getLong("version"));
        return l;
    }
}