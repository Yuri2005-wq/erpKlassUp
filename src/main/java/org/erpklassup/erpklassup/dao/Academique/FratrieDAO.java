package org.erpklassup.erpklassup.dao.Academique;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class FratrieDAO {

    public record FrereSoeur(String idEleve, String matricule, String nom, String prenom,
                             String classe, int parentsCommuns) {
    }

    private static final String SQL = """
        SELECT e.idEleve, e.matricule, e.nom, e.prenom, c.nomClasse,
               COUNT(DISTINCT autre.idParent) AS parentsCommuns
        FROM ParentEleve moi
        JOIN Parent p ON p.idParent = moi.idParent AND p.deleted_at IS NULL
        JOIN ParentEleve autre ON autre.idParent = moi.idParent
             AND autre.idEcole = moi.idEcole
             AND autre.idEleve <> moi.idEleve
             AND autre.deleted_at IS NULL
             AND autre.lienParente IN ('PERE','MERE')
        JOIN Eleve e ON e.idEleve = autre.idEleve AND e.deleted_at IS NULL
        LEFT JOIN AnneeScolaire a ON a.idEcole = moi.idEcole
             AND a.estCourante = 1 AND a.deleted_at IS NULL
        LEFT JOIN Inscription i ON i.idEleve = e.idEleve
             AND i.idAnnee = a.idAnnee AND i.deleted_at IS NULL
        LEFT JOIN Classe c ON c.idClasse = i.idClasse AND c.deleted_at IS NULL
        WHERE moi.idEcole = ? AND moi.idEleve = ?
          AND moi.deleted_at IS NULL
          AND moi.lienParente IN ('PERE','MERE')
        GROUP BY e.idEleve, e.matricule, e.nom, e.prenom,
                 e.dateNaissance, c.nomClasse
        ORDER BY e.dateNaissance, e.prenom
        """;

    public List<FrereSoeur> trouver(Connection cx, String idEcole, String idEleve)
            throws SQLException {
        try (PreparedStatement ps = cx.prepareStatement(SQL)) {
            ps.setString(1, idEcole);
            ps.setString(2, idEleve);
            try (ResultSet rs = ps.executeQuery()) {
                List<FrereSoeur> resultat = new ArrayList<>();
                while (rs.next()) {
                    resultat.add(new FrereSoeur(
                            rs.getString("idEleve"),
                            rs.getString("matricule"),
                            rs.getString("nom"),
                            rs.getString("prenom"),
                            rs.getString("nomClasse"),
                            rs.getInt("parentsCommuns")));
                }
                return List.copyOf(resultat);
            }
        }
    }
}