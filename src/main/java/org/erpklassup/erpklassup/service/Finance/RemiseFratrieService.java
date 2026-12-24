package org.erpklassup.erpklassup.service.Finance;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public final class RemiseFratrieService {

    public record Remise(int rang, BigDecimal montant) {
    }

    private static final String VERROU_PARENTS = """
        SELECT p.idParent FROM ParentEleve pe
        JOIN Parent p ON p.idParent = pe.idParent
        WHERE pe.idEcole = ? AND pe.idEleve = ?
          AND pe.lienParente IN ('PERE','MERE') AND pe.deleted_at IS NULL
        FOR UPDATE
        """;

    private static final String RANG = """
        SELECT COUNT(*) + 1 FROM (
            SELECT f.idEleve, MIN(f.created_at) AS premiere
            FROM Facture f
            JOIN LigneFacture lf ON lf.idFacture = f.idFacture AND lf.deleted_at IS NULL
            JOIN TypeFrais tf ON tf.idTypeFrais = lf.idTypeFrais AND tf.categorie = 'SCOLARITE'
            JOIN (
                SELECT DISTINCT autre.idEleve
                FROM ParentEleve moi
                JOIN ParentEleve autre ON autre.idParent = moi.idParent
                     AND autre.lienParente IN ('PERE','MERE') AND autre.deleted_at IS NULL
                WHERE moi.idEleve = ?
                  AND moi.lienParente IN ('PERE','MERE') AND moi.deleted_at IS NULL
            ) fratrie ON fratrie.idEleve = f.idEleve
            WHERE f.idEcole = ? AND f.idAnnee = ? AND f.deleted_at IS NULL
              AND f.statut NOT IN ('ANNULEE','BROUILLON')
            GROUP BY f.idEleve
        ) x
        WHERE x.idEleve <> ?
          AND x.premiere < COALESCE((
              SELECT MIN(f2.created_at) FROM Facture f2
              JOIN LigneFacture l2 ON l2.idFacture = f2.idFacture AND l2.deleted_at IS NULL
              JOIN TypeFrais t2 ON t2.idTypeFrais = l2.idTypeFrais AND t2.categorie = 'SCOLARITE'
              WHERE f2.idEleve = ? AND f2.idAnnee = ? AND f2.deleted_at IS NULL
                AND f2.statut NOT IN ('ANNULEE','BROUILLON')
          ), CURRENT_TIMESTAMP(3))
        """;

    private static final String TAUX = """
        SELECT taux FROM RegleRemiseFratrie
        WHERE idEcole = ? AND idAnnee = ? AND rang <= ? AND deleted_at IS NULL
        ORDER BY rang DESC LIMIT 1
        """;

    public Remise calculer(Connection cx, String idEcole, String idEleve,
                           String idAnnee, BigDecimal scolarite) throws SQLException {
        try (PreparedStatement ps = preparer(cx, VERROU_PARENTS, idEcole, idEleve);
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) return new Remise(1, BigDecimal.ZERO);
        }

        int rang;
        try (PreparedStatement ps = preparer(cx, RANG,
                idEleve, idEcole, idAnnee, idEleve, idEleve, idAnnee);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            rang = rs.getInt(1);
        }

        try (PreparedStatement ps = preparer(cx, TAUX, idEcole, idAnnee, rang);
             ResultSet rs = ps.executeQuery()) {
            BigDecimal montant = rs.next()
                    ? scolarite.multiply(rs.getBigDecimal(1))
                    .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
            return new Remise(rang, montant);
        }
    }

    private static PreparedStatement preparer(Connection cx, String sql, Object... params)
            throws SQLException {
        PreparedStatement ps = cx.prepareStatement(sql);
        for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
        return ps;
    }
}