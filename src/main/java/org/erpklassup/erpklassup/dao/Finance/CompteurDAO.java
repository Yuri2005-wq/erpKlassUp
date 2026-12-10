// dao/Finance/CompteurDAO.java
package org.erpklassup.erpklassup.dao.Finance;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

/**
 * Séquences de numérotation par (école, année, préfixe, poste de caisse).
 * Le poste (idClient) fait partie de la clé : deux caisses hors ligne ne
 * peuvent donc jamais produire le même numéro.
 *
 * Toutes les méthodes sont transactionnelles : le compteur doit être
 * incrémenté dans la MÊME transaction que le document qu'il numérote.
 */
public class CompteurDAO {

    /**
     * Incrémente et retourne le prochain numéro de séquence.
     * Verrouille la ligne (SELECT ... FOR UPDATE) jusqu'au commit.
     */
    public long prochainNumero(Connection conn,
                               String idEcole,
                               String idAnnee,
                               String prefixe,
                               String idClient) throws SQLException {

        // 1. Création paresseuse de la ligne de compteur (idempotente)
        String insert = "INSERT IGNORE INTO CompteurNumerotation "
                + "(idCompteur, idEcole, idAnnee, prefixe, idClient, dernierNumero) "
                + "VALUES (?, ?, ?, ?, ?, 0)";

        try (PreparedStatement ps = conn.prepareStatement(insert)) {
            ps.setString(1, "CPT-" + UUID.randomUUID());
            ps.setString(2, idEcole);
            ps.setString(3, idAnnee);
            ps.setString(4, prefixe);
            ps.setString(5, idClient);
            ps.executeUpdate();
        }

        // 2. Verrou exclusif sur la ligne
        String select = "SELECT idCompteur, dernierNumero FROM CompteurNumerotation "
                + "WHERE idEcole = ? AND idAnnee = ? AND prefixe = ? AND idClient = ? "
                + "FOR UPDATE";

        String idCompteur;
        long dernier;

        try (PreparedStatement ps = conn.prepareStatement(select)) {
            ps.setString(1, idEcole);
            ps.setString(2, idAnnee);
            ps.setString(3, prefixe);
            ps.setString(4, idClient);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Compteur introuvable après création : " + prefixe);
                }
                idCompteur = rs.getString("idCompteur");
                dernier = rs.getLong("dernierNumero");
            }
        }

        long suivant = dernier + 1;

        // 3. Incrément (version++ pour la synchronisation)
        String update = "UPDATE CompteurNumerotation SET dernierNumero = ?, "
                + "updated_at = NOW(3), version = version + 1 WHERE idCompteur = ?";

        try (PreparedStatement ps = conn.prepareStatement(update)) {
            ps.setLong(1, suivant);
            ps.setString(2, idCompteur);
            ps.executeUpdate();
        }

        return suivant;
    }

    /** Lecture seule, pour l'écran d'administration. */
    public long lireDernierNumero(Connection conn,
                                  String idEcole,
                                  String idAnnee,
                                  String prefixe,
                                  String idClient) throws SQLException {

        String sql = "SELECT dernierNumero FROM CompteurNumerotation "
                + "WHERE idEcole = ? AND idAnnee = ? AND prefixe = ? AND idClient = ?";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            ps.setString(2, idAnnee);
            ps.setString(3, prefixe);
            ps.setString(4, idClient);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }
}