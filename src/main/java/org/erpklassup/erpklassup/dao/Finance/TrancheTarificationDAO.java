// dao/Finance/TrancheTarificationDAO.java
package org.erpklassup.erpklassup.dao.Finance;

import org.erpklassup.erpklassup.models.Finance.TrancheTarification;

import java.sql.*;
import java.util.*;

/** Toutes les méthodes utilisent la connexion de l'appelant (transaction du tarif). */
public class TrancheTarificationDAO {

    private static final String COLONNES =
            "idTrancheTarification, idEcole, idTarification, ordre, libelle, montant, "
                    + "dateEcheance, version, deleted_at, created_at, updated_at";

    public boolean create(TrancheTarification tr, Connection conn) throws SQLException {
        if (tr.getIdTrancheTarification() == null || tr.getIdTrancheTarification().isBlank()) {
            tr.setIdTrancheTarification(UUID.randomUUID().toString());
        }
        String sql = "INSERT INTO TrancheTarification (idTrancheTarification, idEcole, "
                + "idTarification, ordre, libelle, montant, dateEcheance) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tr.getIdTrancheTarification());
            ps.setString(2, tr.getIdEcole());
            ps.setString(3, tr.getIdTarification());
            ps.setInt(4, tr.getOrdre());
            ps.setString(5, tr.getLibelle());
            ps.setBigDecimal(6, tr.getMontant());
            setDate(ps, 7, tr);
            return ps.executeUpdate() > 0;
        }
    }

    /** La version du tarif parent protège déjà contre les modifications concurrentes. */
    public boolean update(TrancheTarification tr, Connection conn) throws SQLException {
        String sql = "UPDATE TrancheTarification SET ordre = ?, libelle = ?, montant = ?, "
                + "dateEcheance = ?, version = version + 1, updated_at = NOW(3) "
                + "WHERE idTrancheTarification = ? AND idTarification = ? AND deleted_at IS NULL";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, tr.getOrdre());
            ps.setString(2, tr.getLibelle());
            ps.setBigDecimal(3, tr.getMontant());
            setDate(ps, 4, tr);
            ps.setString(5, tr.getIdTrancheTarification());
            ps.setString(6, tr.getIdTarification());
            return ps.executeUpdate() > 0;
        }
    }

    /** Rend les ordres négatifs pour permettre une réorganisation sans doublon. */
    public void libererOrdres(String idTarification, Connection conn) throws SQLException {
        executer("UPDATE TrancheTarification SET ordre = -ordre "
                + "WHERE idTarification = ? AND deleted_at IS NULL", idTarification, conn);
    }

    public void softDelete(String idTranche, Connection conn) throws SQLException {
        executer("UPDATE TrancheTarification SET deleted_at = NOW(3), version = version + 1, "
                        + "updated_at = NOW(3) WHERE idTrancheTarification = ? AND deleted_at IS NULL",
                idTranche, conn);
    }

    public void softDeleteParTarification(String idTarification, Connection conn) throws SQLException {
        executer("UPDATE TrancheTarification SET deleted_at = NOW(3), version = version + 1, "
                        + "updated_at = NOW(3) WHERE idTarification = ? AND deleted_at IS NULL",
                idTarification, conn);
    }

    /** Charge en une seule requête les tranches d'une liste de tarifs. */
    public Map<String, List<TrancheTarification>> findByTarifications(
            Collection<String> idsTarification, Connection conn) throws SQLException {
        Map<String, List<TrancheTarification>> resultats = new HashMap<>();
        if (idsTarification.isEmpty()) return resultats;

        String marqueurs = String.join(",", Collections.nCopies(idsTarification.size(), "?"));
        String sql = "SELECT " + COLONNES + " FROM TrancheTarification "
                + "WHERE idTarification IN (" + marqueurs + ") AND deleted_at IS NULL "
                + "ORDER BY idTarification, ordre";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = 1;
            for (String id : idsTarification) ps.setString(i++, id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    TrancheTarification tr = map(rs);
                    resultats.computeIfAbsent(tr.getIdTarification(), k -> new ArrayList<>()).add(tr);
                }
            }
        }
        return resultats;
    }

    private void executer(String sql, String parametre, Connection conn) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, parametre);
            ps.executeUpdate();
        }
    }

    private void setDate(PreparedStatement ps, int index, TrancheTarification tr) throws SQLException {
        if (tr.getDateEcheance() == null) ps.setNull(index, Types.DATE);
        else ps.setDate(index, java.sql.Date.valueOf(tr.getDateEcheance()));
    }

    private TrancheTarification map(ResultSet rs) throws SQLException {
        TrancheTarification tr = new TrancheTarification();
        tr.setIdTrancheTarification(rs.getString("idTrancheTarification"));
        tr.setIdEcole(rs.getString("idEcole"));
        tr.setIdTarification(rs.getString("idTarification"));
        tr.setOrdre(rs.getInt("ordre"));
        tr.setLibelle(rs.getString("libelle"));
        tr.setMontant(rs.getBigDecimal("montant"));

        java.sql.Date echeance = rs.getDate("dateEcheance");
        if (echeance != null) tr.setDateEcheance(echeance.toLocalDate());

        tr.setVersion(rs.getLong("version"));

        Timestamp deleted = rs.getTimestamp("deleted_at");
        if (deleted != null) tr.setDeletedAt(deleted.toLocalDateTime());
        Timestamp cree = rs.getTimestamp("created_at");
        if (cree != null) tr.setCreatedAt(cree.toLocalDateTime());
        Timestamp maj = rs.getTimestamp("updated_at");
        if (maj != null) tr.setUpdatedAt(maj.toLocalDateTime());
        return tr;
    }
}