package org.erpklassup.erpklassup.dao.Academique;

import org.erpklassup.erpklassup.Database;
import org.erpklassup.erpklassup.models.Academique.Inscription;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class InscriptionDAO {

    // ============================================================
    // CREATE
    // ============================================================
    public boolean create(Inscription ins) {
        try (Connection conn = Database.getConnexion()) {
            return create(ins, conn);
        } catch (SQLException e) {
            System.err.println("Erreur create inscription : " + e.getMessage());
            return false;
        }
    }

    public boolean create(Inscription ins, Connection conn) throws SQLException {
        if (ins.getIdInscription() == null || ins.getIdInscription().isBlank()) {
            ins.setIdInscription(UUID.randomUUID().toString());
        }
        if (ins.getNumeroInscription() == null || ins.getNumeroInscription().isBlank()) {
            throw new IllegalArgumentException("Le numéro d'inscription est obligatoire.");
        }
        if (ins.getIdNiveauDemande() == null || ins.getIdNiveauDemande().isBlank()) {
            throw new IllegalArgumentException("Le niveau demandé est obligatoire.");
        }

        String sql = """
            INSERT INTO Inscription
                (idInscription, idEcole, idEleve, idAnnee,
                 idNiveauDemande, idFiliereDemandee, idClasse,
                 numeroInscription, typeInscription, canalInscription, estRedoublant,
                 regime, transportScolaire, cantine, numeroExeat, motifTransfert, dateDelivranceActe,
                 dateInscription, statut, estDossierComplet, piecesManquantes, motifRejetOuAnnulation,
                 remiseAccordee, motifRemise, idParentDemandeur, validePar, dateValidation)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = 1;
            ps.setString(i++, ins.getIdInscription());
            ps.setString(i++, ins.getIdEcole());
            ps.setString(i++, ins.getIdEleve());
            ps.setString(i++, ins.getIdAnnee());

            ps.setString(i++, ins.getIdNiveauDemande());
            ps.setString(i++, ins.getIdFiliereDemandee());
            ps.setString(i++, ins.getIdClasse());

            ps.setString(i++, ins.getNumeroInscription());
            ps.setString(i++, ins.getTypeInscription() != null ? ins.getTypeInscription() : "NOUVELLE");
            ps.setString(i++, ins.getCanalInscription() != null ? ins.getCanalInscription() : "PRESENTIEL");
            ps.setBoolean(i++, ins.isEstRedoublant());

            // --- NOUVELLES COLONNES ---
            ps.setString(i++, ins.getRegime() != null ? ins.getRegime() : "EXTERNE");
            ps.setBoolean(i++, ins.isTransportScolaire());
            ps.setBoolean(i++, ins.isCantine());
            ps.setString(i++, ins.getNumeroExeat());
            ps.setString(i++, ins.getMotifTransfert());
            if (ins.getDateDelivranceActe() != null) {
                ps.setDate(i++, Date.valueOf(ins.getDateDelivranceActe()));
            } else {
                ps.setNull(i++, Types.DATE);
            }

            ps.setTimestamp(i++, ins.getDateInscription() != null
                    ? Timestamp.valueOf(ins.getDateInscription())
                    : new Timestamp(System.currentTimeMillis()));
            ps.setString(i++, ins.getStatut() != null ? ins.getStatut() : "INSCRIT");
            ps.setBoolean(i++, ins.isEstDossierComplet());
            ps.setString(i++, ins.getPiecesManquantes());
            ps.setString(i++, ins.getMotifRejetOuAnnulation());

            ps.setBigDecimal(i++, ins.getRemiseAccordee() != null
                    ? ins.getRemiseAccordee() : BigDecimal.ZERO);
            ps.setString(i++, ins.getMotifRemise());
            ps.setString(i++, ins.getIdParentDemandeur());
            ps.setString(i++, ins.getValidePar());
            if (ins.getDateValidation() != null) {
                ps.setTimestamp(i, Timestamp.valueOf(ins.getDateValidation()));
            } else {
                ps.setNull(i, Types.TIMESTAMP);
            }

            return ps.executeUpdate() > 0;
        }
    }

    // ============================================================
    // READ
    // ============================================================
    public Optional<Inscription> findById(String idEcole, String idInscription) {
        String sql = """
            SELECT * FROM Inscription
            WHERE idEcole = ? AND idInscription = ? AND deleted_at IS NULL
            """;
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            ps.setString(2, idInscription);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapToInscription(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur findById inscription : " + e.getMessage());
        }
        return Optional.empty();
    }

    public Optional<Inscription> findActiveByEleveEtAnnee(String idEcole, String idEleve, String idAnnee) {
        String sql = """
            SELECT * FROM Inscription
            WHERE idEcole = ? AND idEleve = ? AND idAnnee = ? AND deleted_at IS NULL
            """;
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            ps.setString(2, idEleve);
            ps.setString(3, idAnnee);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapToInscription(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur findActiveByEleveEtAnnee : " + e.getMessage());
        }
        return Optional.empty();
    }

    public List<Inscription> findByEleve(String idEcole, String idEleve) {
        String sql = """
            SELECT * FROM Inscription
            WHERE idEcole = ? AND idEleve = ? AND deleted_at IS NULL
            ORDER BY dateInscription DESC
            """;
        List<Inscription> result = new ArrayList<>();
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            ps.setString(2, idEleve);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(mapToInscription(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur findByEleve inscription : " + e.getMessage());
        }
        return result;
    }

    public List<Inscription> findByAnnee(String idEcole, String idAnnee) {
        String sql = """
            SELECT * FROM Inscription
            WHERE idEcole = ? AND idAnnee = ? AND deleted_at IS NULL
            ORDER BY numeroInscription
            """;
        List<Inscription> result = new ArrayList<>();
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            ps.setString(2, idAnnee);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(mapToInscription(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur findByAnnee inscription : " + e.getMessage());
        }
        return result;
    }

    public List<Inscription> findByClasse(String idEcole, String idClasse) {
        String sql = """
            SELECT * FROM Inscription
            WHERE idEcole = ? AND idClasse = ? AND deleted_at IS NULL
              AND statut IN ('INSCRIT', 'DOSSIER_INCOMPLET')
            ORDER BY numeroInscription
            """;
        List<Inscription> result = new ArrayList<>();
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            ps.setString(2, idClasse);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(mapToInscription(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur findByClasse inscription : " + e.getMessage());
        }
        return result;
    }

    public List<Inscription> findByStatut(String idEcole, String idAnnee, String statut) {
        String sql = """
            SELECT * FROM Inscription
            WHERE idEcole = ? AND idAnnee = ? AND statut = ? AND deleted_at IS NULL
            ORDER BY dateInscription DESC
            """;
        List<Inscription> result = new ArrayList<>();
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            ps.setString(2, idAnnee);
            ps.setString(3, statut);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) result.add(mapToInscription(rs));
            }
        } catch (SQLException e) {
            System.err.println("Erreur findByStatut inscription : " + e.getMessage());
        }
        return result;
    }

    public boolean numeroInscriptionExiste(String idEcole, String numero, String idExclu) {
        String sql = """
            SELECT COUNT(*) FROM Inscription
            WHERE idEcole = ? AND numeroInscription = ? AND deleted_at IS NULL
            """ + (idExclu != null ? " AND idInscription <> ?" : "");
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            ps.setString(2, numero);
            if (idExclu != null) ps.setString(3, idExclu);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            System.err.println("Erreur numeroInscriptionExiste : " + e.getMessage());
        }
        return false;
    }

    // ============================================================
    // UPDATE
    // ============================================================
    public boolean update(Inscription ins) {
        try (Connection conn = Database.getConnexion()) {
            return update(ins, conn);
        } catch (SQLException ex) {
            System.err.println("Erreur update inscription : " + ex.getMessage());
            return false;
        }
    }

    public boolean update(Inscription ins, Connection conn) throws SQLException {
        String sql = """
            UPDATE Inscription SET
                idNiveauDemande = ?, idFiliereDemandee = ?, idClasse = ?,
                numeroInscription = ?, typeInscription = ?, canalInscription = ?, estRedoublant = ?,
                regime = ?, transportScolaire = ?, cantine = ?, numeroExeat = ?, motifTransfert = ?, dateDelivranceActe = ?,
                statut = ?, estDossierComplet = ?, piecesManquantes = ?, motifRejetOuAnnulation = ?,
                remiseAccordee = ?, motifRemise = ?, idParentDemandeur = ?, validePar = ?, dateValidation = ?,
                version = version + 1, updated_at = NOW(3)
            WHERE idInscription = ? AND idEcole = ? AND version = ? AND deleted_at IS NULL
            """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {

            int i = 1;
            ps.setString(i++, ins.getIdNiveauDemande());
            ps.setString(i++, ins.getIdFiliereDemandee());
            ps.setString(i++, ins.getIdClasse());

            ps.setString(i++, ins.getNumeroInscription());
            ps.setString(i++, ins.getTypeInscription());
            ps.setString(i++, ins.getCanalInscription());
            ps.setBoolean(i++, ins.isEstRedoublant());

            // --- NOUVELLES COLONNES ---
            ps.setString(i++, ins.getRegime());
            ps.setBoolean(i++, ins.isTransportScolaire());
            ps.setBoolean(i++, ins.isCantine());
            ps.setString(i++, ins.getNumeroExeat());
            ps.setString(i++, ins.getMotifTransfert());
            if (ins.getDateDelivranceActe() != null) {
                ps.setDate(i++, Date.valueOf(ins.getDateDelivranceActe()));
            } else {
                ps.setNull(i++, Types.DATE);
            }

            ps.setString(i++, ins.getStatut());
            ps.setBoolean(i++, ins.isEstDossierComplet());
            ps.setString(i++, ins.getPiecesManquantes());
            ps.setString(i++, ins.getMotifRejetOuAnnulation());

            ps.setBigDecimal(i++, ins.getRemiseAccordee() != null ? ins.getRemiseAccordee() : BigDecimal.ZERO);
            ps.setString(i++, ins.getMotifRemise());
            ps.setString(i++, ins.getIdParentDemandeur());
            ps.setString(i++, ins.getValidePar());
            if (ins.getDateValidation() != null) {
                ps.setTimestamp(i++, Timestamp.valueOf(ins.getDateValidation()));
            } else {
                ps.setNull(i++, Types.TIMESTAMP);
            }

            // WHERE
            ps.setString(i++, ins.getIdInscription());
            ps.setString(i++, ins.getIdEcole());
            ps.setLong(i, ins.getVersion() != null ? ins.getVersion() : 1L);

            boolean ok = ps.executeUpdate() > 0;
            if (ok) ins.setVersion((ins.getVersion() != null ? ins.getVersion() : 1L) + 1);
            return ok;
        }
    }

    public boolean valider(String idEcole, String idInscription, String idClasse,
                           String idUtilisateurValidateur) {
        String sql = """
            UPDATE Inscription SET
                idClasse = ?,
                statut = 'INSCRIT',
                estDossierComplet = 1,
                validePar = ?,
                dateValidation = NOW(3),
                version = version + 1, updated_at = NOW(3)
            WHERE idEcole = ? AND idInscription = ? AND deleted_at IS NULL
              AND statut IN ('PRE_INSCRIT', 'DOSSIER_INCOMPLET', 'EN_ATTENTE_PAIEMENT')
            """;
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idClasse);
            ps.setString(2, idUtilisateurValidateur);
            ps.setString(3, idEcole);
            ps.setString(4, idInscription);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur valider inscription : " + e.getMessage());
            return false;
        }
    }

    public boolean changerStatut(String idEcole, String idInscription, String nouveauStatut,
                                 String motif) {
        String sql = """
            UPDATE Inscription SET
                statut = ?,
                motifRejetOuAnnulation = COALESCE(?, motifRejetOuAnnulation),
                version = version + 1, updated_at = NOW(3)
            WHERE idEcole = ? AND idInscription = ? AND deleted_at IS NULL
            """;
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nouveauStatut);
            ps.setString(2, motif);
            ps.setString(3, idEcole);
            ps.setString(4, idInscription);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur changerStatut inscription : " + e.getMessage());
            return false;
        }
    }

    // ============================================================
    // DELETE (SOFT)
    // ============================================================
    public boolean softDelete(String idEcole, String idInscription, long version) {
        String sql = """
            UPDATE Inscription
            SET deleted_at = NOW(3), version = version + 1, updated_at = NOW(3)
            WHERE idEcole = ? AND idInscription = ? AND version = ? AND deleted_at IS NULL
            """;
        try (Connection conn = Database.getConnexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, idEcole);
            ps.setString(2, idInscription);
            ps.setLong(3, version);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("Erreur softDelete inscription : " + e.getMessage());
            return false;
        }
    }

    // ============================================================
    // MAPPING
    // ============================================================
    private Inscription mapToInscription(ResultSet rs) throws SQLException {
        Inscription i = new Inscription();
        i.setIdInscription(rs.getString("idInscription"));
        i.setIdEcole(rs.getString("idEcole"));
        i.setIdEleve(rs.getString("idEleve"));
        i.setIdAnnee(rs.getString("idAnnee"));

        i.setIdNiveauDemande(rs.getString("idNiveauDemande"));
        i.setIdFiliereDemandee(rs.getString("idFiliereDemandee"));
        i.setIdClasse(rs.getString("idClasse"));

        i.setNumeroInscription(rs.getString("numeroInscription"));
        i.setTypeInscription(rs.getString("typeInscription"));
        i.setCanalInscription(rs.getString("canalInscription"));
        i.setEstRedoublant(rs.getBoolean("estRedoublant"));

        // --- NOUVELLES COLONNES ---
        i.setRegime(rs.getString("regime"));
        i.setTransportScolaire(rs.getBoolean("transportScolaire"));
        i.setCantine(rs.getBoolean("cantine"));
        i.setNumeroExeat(rs.getString("numeroExeat"));
        i.setMotifTransfert(rs.getString("motifTransfert"));
        Date dActe = rs.getDate("dateDelivranceActe");
        i.setDateDelivranceActe(dActe != null ? dActe.toLocalDate() : null);

        Timestamp dInsc = rs.getTimestamp("dateInscription");
        i.setDateInscription(dInsc != null ? dInsc.toLocalDateTime() : null);

        i.setStatut(rs.getString("statut"));
        i.setEstDossierComplet(rs.getBoolean("estDossierComplet"));
        i.setPiecesManquantes(rs.getString("piecesManquantes"));
        i.setMotifRejetOuAnnulation(rs.getString("motifRejetOuAnnulation"));

        BigDecimal remise = rs.getBigDecimal("remiseAccordee");
        i.setRemiseAccordee(remise != null ? remise : BigDecimal.ZERO);
        i.setMotifRemise(rs.getString("motifRemise"));

        i.setIdParentDemandeur(rs.getString("idParentDemandeur"));
        i.setValidePar(rs.getString("validePar"));

        Timestamp dValid = rs.getTimestamp("dateValidation");
        i.setDateValidation(dValid != null ? dValid.toLocalDateTime() : null);

        i.setVersion(rs.getLong("version"));

        Timestamp deletedAt = rs.getTimestamp("deleted_at");
        if (deletedAt != null) i.setDeletedAt(deletedAt.toLocalDateTime());
        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) i.setCreatedAt(createdAt.toLocalDateTime());
        Timestamp updatedAt = rs.getTimestamp("updated_at");
        if (updatedAt != null) i.setUpdatedAt(updatedAt.toLocalDateTime());

        return i;
    }
}