package org.erpklassup.erpklassup.dao.Academique;

import org.erpklassup.erpklassup.Database;
import org.erpklassup.erpklassup.models.Academique.SanteEleve;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class SanteEleveDAO {

    public Optional<SanteEleve> findByEleve(String idEcole, String idEleve) {
        try (Connection conn = Database.getConnexion()) {
            return findByEleve(idEcole, idEleve, conn);
        } catch (SQLException e) {
            System.err.println("Erreur findByEleve santé : " + e.getMessage());
            return Optional.empty();
        }
    }

    public Optional<SanteEleve> findByEleve(String idEcole, String idEleve, Connection conn) throws SQLException {
        String sql = """
            SELECT idSante, idEcole, idEleve, groupeSanguin, allergies, maladiesChroniques,
                   urgenceNom, urgenceTelephone, version
            FROM SanteEleve
            WHERE idEcole = ? AND idEleve = ? AND deleted_at IS NULL
            LIMIT 1
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            ps.setString(2, idEleve);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return Optional.empty();
                SanteEleve s = new SanteEleve();
                s.setIdSante(rs.getString("idSante"));
                s.setIdEcole(rs.getString("idEcole"));
                s.setIdEleve(rs.getString("idEleve"));
                s.setGroupeSanguin(rs.getString("groupeSanguin"));
                s.setAllergies(rs.getString("allergies"));
                s.setMaladiesChroniques(rs.getString("maladiesChroniques"));
                s.setUrgenceNom(rs.getString("urgenceNom"));
                s.setUrgenceTelephone(rs.getString("urgenceTelephone"));
                s.setVersion(rs.getLong("version"));
                return Optional.of(s);
            }
        }
    }

    public boolean create(SanteEleve s, Connection conn) throws SQLException {
        String sql = """
            INSERT INTO SanteEleve
                (idSante, idEcole, idEleve, groupeSanguin, allergies, maladiesChroniques,
                 urgenceNom, urgenceTelephone)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = 1;
            ps.setString(i++, s.getIdSante());
            ps.setString(i++, s.getIdEcole());
            ps.setString(i++, s.getIdEleve());
            ps.setString(i++, s.getGroupeSanguin());
            ps.setString(i++, s.getAllergies());
            ps.setString(i++, s.getMaladiesChroniques());
            ps.setString(i++, s.getUrgenceNom());
            ps.setString(i, s.getUrgenceTelephone());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean update(SanteEleve s, Connection conn) throws SQLException {
        String sql = """
            UPDATE SanteEleve SET
                groupeSanguin = ?, allergies = ?, maladiesChroniques = ?,
                urgenceNom = ?, urgenceTelephone = ?,
                version = version + 1, updated_at = NOW(3)
            WHERE idSante = ? AND idEcole = ? AND deleted_at IS NULL
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = 1;
            ps.setString(i++, s.getGroupeSanguin());
            ps.setString(i++, s.getAllergies());
            ps.setString(i++, s.getMaladiesChroniques());
            ps.setString(i++, s.getUrgenceNom());
            ps.setString(i++, s.getUrgenceTelephone());
            ps.setString(i++, s.getIdSante());
            ps.setString(i, s.getIdEcole());
            return ps.executeUpdate() > 0;
        }
    }
}