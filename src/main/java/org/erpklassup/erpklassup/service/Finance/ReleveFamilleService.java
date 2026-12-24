package org.erpklassup.erpklassup.service.Finance;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;

public final class ReleveFamilleService {

    private static final String CREER_RELEVES = """
        INSERT INTO ReleveFamille (idReleve, idEcole, idAnnee, idParent, dateEmission)
        SELECT UUID(), x.idEcole, x.idAnnee, x.idParent, ?
        FROM (
            SELECT DISTINCT f.idEcole, f.idAnnee, pe.idParent
            FROM Facture f
            JOIN ParentEleve pe ON pe.idEleve = f.idEleve
                 AND pe.estResponsableFinancier = 1 AND pe.deleted_at IS NULL
            JOIN Parent p ON p.idParent = pe.idParent AND p.deleted_at IS NULL
            WHERE f.idEcole = ? AND f.idAnnee = ? AND f.deleted_at IS NULL
              AND f.statut IN ('NON_PAYEE','PARTIELLE')
        ) x
        ON DUPLICATE KEY UPDATE idReleve = ReleveFamille.idReleve
        """;

    private static final String RATTACHER_FACTURES = """
        INSERT INTO ReleveFamilleFacture (idReleveFacture, idEcole, idReleve, idFacture)
        SELECT UUID(), r.idEcole, r.idReleve, f.idFacture
        FROM ReleveFamille r
        JOIN ParentEleve pe ON pe.idParent = r.idParent
             AND pe.estResponsableFinancier = 1 AND pe.deleted_at IS NULL
        JOIN Facture f ON f.idEleve = pe.idEleve AND f.idAnnee = r.idAnnee
             AND f.idEcole = r.idEcole AND f.deleted_at IS NULL
             AND f.statut IN ('NON_PAYEE','PARTIELLE')
        WHERE r.dateEmission = ? AND r.idEcole = ? AND r.idAnnee = ?
          AND r.deleted_at IS NULL
        ON DUPLICATE KEY UPDATE idReleveFacture = ReleveFamilleFacture.idReleveFacture
        """;

    private static final String NOTIFIER = """
        INSERT INTO Notification (idNotification, idEcole, idParent, idReleve, typeMessage,
                                  canal, destinataire, message, cleDedup)
        SELECT UUID(), t.idEcole, t.idParent, t.idReleve, 'RELEVE_FAMILLE',
               CASE WHEN NULLIF(p.whatsapp,'') IS NOT NULL THEN 'WHATSAPP'
                    WHEN NULLIF(p.telephone,'') IS NOT NULL THEN 'SMS'
                    ELSE 'EMAIL' END,
               COALESCE(NULLIF(p.whatsapp,''), NULLIF(p.telephone,''), p.email),
               CONCAT(ec.details, '. Total restant : ', REPLACE(FORMAT(ec.total, 0), ',', ' '), ' FCFA.'),
               CONCAT('RELEVE:', t.idReleve)
        FROM ReleveFamille t
        JOIN Parent p ON p.idParent = t.idParent
        JOIN (
            SELECT s.idReleve,
                   GROUP_CONCAT(CONCAT(s.prenom, ' : ', REPLACE(FORMAT(s.reste, 0), ',', ' '), ' FCFA')
                                ORDER BY s.prenom SEPARATOR ', ') AS details,
                   SUM(s.reste) AS total
            FROM (
                SELECT rf.idReleve, e.idEleve, e.prenom,
                       SUM(f.montantNet - f.montantPaye) AS reste
                FROM ReleveFamilleFacture rf
                JOIN Facture f ON f.idFacture = rf.idFacture
                     AND f.statut IN ('NON_PAYEE','PARTIELLE') AND f.deleted_at IS NULL
                JOIN Eleve e ON e.idEleve = f.idEleve
                WHERE rf.deleted_at IS NULL AND rf.idEcole = ?
                GROUP BY rf.idReleve, e.idEleve, e.prenom
            ) s
            GROUP BY s.idReleve
        ) ec ON ec.idReleve = t.idReleve
        WHERE t.dateEmission = ? AND t.idEcole = ? AND t.idAnnee = ?
          AND t.deleted_at IS NULL AND ec.total > 0
          AND COALESCE(NULLIF(p.whatsapp,''), NULLIF(p.telephone,''), NULLIF(p.email,'')) IS NOT NULL
        ON DUPLICATE KEY UPDATE idNotification = Notification.idNotification
        """;

    public void generer(Connection cx, String idEcole, String idAnnee, LocalDate emission)
            throws SQLException {
        Date date = Date.valueOf(emission);
        cx.setAutoCommit(false);
        try {
            executer(cx, CREER_RELEVES, date, idEcole, idAnnee);
            executer(cx, RATTACHER_FACTURES, date, idEcole, idAnnee);
            executer(cx, NOTIFIER, idEcole, date, idEcole, idAnnee);
            cx.commit();
        } catch (SQLException | RuntimeException e) {
            cx.rollback();
            throw e;
        }
    }

    private static void executer(Connection cx, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = cx.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            ps.executeUpdate();
        }
    }
}