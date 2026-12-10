// service/Finance/CompteurService.java
package org.erpklassup.erpklassup.service.Finance;

import org.erpklassup.erpklassup.Database;
import org.erpklassup.erpklassup.dao.Finance.CompteurDAO;
import org.erpklassup.erpklassup.enums.TypeCompteur;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Génère les numéros de documents financiers.
 *
 * Format : PREFIXE-ANNEE-POSTE-SEQUENCE   ex. REC-2026-K4M9-000125
 *  - POSTE    : 4 derniers caractères du clientId (Database.getClientId())
 *  - SEQUENCE : compteur propre à ce poste, donc sans collision hors ligne
 *
 * Toutes les méthodes sont transactionnelles : le numéro n'est consommé
 * que si le document est effectivement committé.
 */
public class CompteurService {

    private final CompteurDAO compteurDAO;

    /** Cache du code année (ex. "2026") par idAnnee, pour éviter une requête par reçu. */
    private final Map<String, String> cacheCodeAnnee = new ConcurrentHashMap<>();

    public CompteurService() {
        this(new CompteurDAO());
    }

    public CompteurService(CompteurDAO compteurDAO) {
        this.compteurDAO = compteurDAO;
    }

    public String genererNumero(Connection conn,
                                TypeCompteur type,
                                String idEcole,
                                String idAnnee) throws SQLException {

        String poste = codePoste();
        long sequence = compteurDAO.prochainNumero(
                conn, idEcole, idAnnee, type.prefixe(), poste);

        return String.format("%s-%s-%s-%06d",
                type.prefixe(), codeAnnee(conn, idAnnee), poste, sequence);
    }

    /** Identifiant court et stable du poste de caisse. */
    public String codePoste() {
        String clientId = Database.getClientId();

        String nettoye = clientId.replaceAll("[^A-Za-z0-9]", "").toUpperCase();

        if (nettoye.length() <= 4) {
            return String.format("%4s", nettoye).replace(' ', '0');
        }
        return nettoye.substring(nettoye.length() - 4);
    }

    /**
     * Année civile de début de l'année scolaire (ex. "2026" pour 2026-2027).
     * Tolérant : si le libellé n'est pas exploitable, on retombe sur l'année courante.
     */
    public String codeAnnee(Connection conn, String idAnnee) {
        String cache = cacheCodeAnnee.get(idAnnee);
        if (cache != null) return cache;

        String code = String.valueOf(LocalDate.now().getYear());

        String sql = "SELECT libelle, dateDebut FROM AnneeScolaire WHERE idAnnee = ?";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idAnnee);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    java.sql.Date debut = rs.getDate("dateDebut");

                    if (debut != null) {
                        code = String.valueOf(debut.toLocalDate().getYear());
                    } else {
                        String libelle = rs.getString("libelle");
                        if (libelle != null) {
                            var matcher = java.util.regex.Pattern
                                    .compile("(\\d{4})").matcher(libelle);
                            if (matcher.find()) code = matcher.group(1);
                        }
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("Code année non résolu, repli sur l'année civile : "
                    + e.getMessage());
        }

        cacheCodeAnnee.put(idAnnee, code);
        return code;
    }

    /** Dernier numéro consommé par ce poste (écran de contrôle des reçus). */
    public long dernierNumero(TypeCompteur type, String idEcole, String idAnnee) {
        try (Connection conn = Database.getConnexion()) {
            return compteurDAO.lireDernierNumero(
                    conn, idEcole, idAnnee, type.prefixe(), codePoste());
        } catch (SQLException e) {
            System.err.println("Erreur lecture compteur : " + e.getMessage());
            return 0L;
        }
    }
}