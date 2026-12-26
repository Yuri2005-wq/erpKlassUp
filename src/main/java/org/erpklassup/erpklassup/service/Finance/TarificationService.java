// service/Finance/TarificationService.java
package org.erpklassup.erpklassup.service.Finance;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import org.erpklassup.erpklassup.Database;
import org.erpklassup.erpklassup.dao.Finance.TarificationDAO;
import org.erpklassup.erpklassup.dao.Finance.TrancheTarificationDAO;
import org.erpklassup.erpklassup.models.Finance.Tarification;
import org.erpklassup.erpklassup.models.Finance.TrancheTarification;
import org.erpklassup.erpklassup.service.RBAC.ServiceAsyncBase;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class TarificationService extends ServiceAsyncBase {

    private final TarificationDAO tarificationDAO;
    private final TrancheTarificationDAO trancheDAO;

    // ==========================================
    // CONSTRUCTEURS
    // ==========================================
    public TarificationService() {
        this(new TarificationDAO(), new TrancheTarificationDAO());
    }

    public TarificationService(TarificationDAO tarificationDAO,
                               TrancheTarificationDAO trancheDAO) {
        this.tarificationDAO = tarificationDAO;
        this.trancheDAO = trancheDAO;
    }

    // ==========================================
    // RECHERCHE
    // ==========================================
    public ObservableList<Tarification> listerParEcole(String idEcole) {
        return FXCollections.observableArrayList(tarificationDAO.findByEcole(idEcole));
    }

    public void listerParEcoleAsync(String idEcole,
                                    Consumer<List<Tarification>> onSucces,
                                    Consumer<Throwable> onErreur) {
        executer(() -> tarificationDAO.findByEcole(idEcole), onSucces, onErreur);
    }

    public void listerParAnneeAsync(String idEcole, String idAnnee,
                                    Consumer<List<Tarification>> onSucces,
                                    Consumer<Throwable> onErreur) {
        executer(() -> tarificationDAO.findByAnnee(idEcole, idAnnee), onSucces, onErreur);
    }

    public void listerParNiveauAsync(String idEcole, String idNiveau, String idAnnee,
                                     Consumer<List<Tarification>> onSucces,
                                     Consumer<Throwable> onErreur) {
        executer(() -> tarificationDAO.findByNiveau(idEcole, idNiveau, idAnnee),
                onSucces, onErreur);
    }

    public Optional<Tarification> findById(String idTarification) {
        return tarificationDAO.findById(idTarification);
    }

    public void findByIdAsync(String idTarification,
                              Consumer<Optional<Tarification>> onSucces,
                              Consumer<Throwable> onErreur) {
        executer(() -> tarificationDAO.findById(idTarification), onSucces, onErreur);
    }

    public Optional<Tarification> findTarifApplicable(String idEcole, String idNiveau,
                                                      String idFiliere, String idAnnee,
                                                      String idTypeFrais, String typeInscription) {
        return tarificationDAO.findTarifApplicable(
                idEcole, idNiveau, idFiliere, idAnnee, idTypeFrais, typeInscription);
    }

    public void findTarifApplicableAsync(String idEcole, String idNiveau,
                                         String idFiliere, String idAnnee,
                                         String idTypeFrais, String typeInscription,
                                         Consumer<Optional<Tarification>> onSucces,
                                         Consumer<Throwable> onErreur) {
        executer(() -> tarificationDAO.findTarifApplicable(
                        idEcole, idNiveau, idFiliere, idAnnee, idTypeFrais, typeInscription),
                onSucces, onErreur);
    }

    // ==========================================
    // CRÉATION / MODIFICATION / SUPPRESSION
    // Permissions RBAC à réactiver avec Autorisation.exigerAction("tarification.*")
    // ==========================================
    public void creerAsync(Tarification t, Runnable onSucces, Consumer<Throwable> onErreur) {
        executerSansRetour(() -> {
            valider(t);

            if (tarificationDAO.existeTarif(
                    t.getIdEcole(), t.getIdNiveau(), t.getIdFiliere(),
                    t.getIdAnnee(), t.getIdTypeFrais(),
                    t.getTypeInscriptionCible(), null)) {
                throw new IllegalStateException(
                        "Un tarif existe déjà pour ce niveau/filière/année/type/cible.");
            }

            enTransaction(conn -> {
                if (!tarificationDAO.create(t, conn))
                    throw new IllegalStateException("Création de la tarification impossible.");
                for (TrancheTarification tr : t.getTranches()) {
                    tr.setIdTrancheTarification(null);
                    rattacher(tr, t);
                    trancheDAO.create(tr, conn);
                }
            });
        }, onSucces, onErreur);
    }

    public void modifierAsync(Tarification t, Runnable onSucces, Consumer<Throwable> onErreur) {
        executerSansRetour(() -> {
            if (t.getIdTarification() == null || t.getIdTarification().isBlank())
                throw new IllegalStateException("Identifiant de la tarification manquant.");

            valider(t);

            if (tarificationDAO.existeTarif(
                    t.getIdEcole(), t.getIdNiveau(), t.getIdFiliere(),
                    t.getIdAnnee(), t.getIdTypeFrais(),
                    t.getTypeInscriptionCible(), t.getIdTarification())) {
                throw new IllegalStateException("Un autre tarif existe déjà pour ce contexte.");
            }

            enTransaction(conn -> {
                if (!tarificationDAO.update(t, conn))
                    throw new IllegalStateException(
                            "Mise à jour impossible (version obsolète ou tarif supprimé).");
                synchroniserTranches(t, conn);
            });
            t.incrementerVersion(); // seulement après le commit
        }, onSucces, onErreur);
    }

    public void supprimerAsync(String idEcole, String idTarification, long version,
                               Runnable onSucces, Consumer<Throwable> onErreur) {
        executerSansRetour(() -> {
            if (tarificationDAO.estUtilise(idTarification))
                throw new IllegalStateException(
                        "Cette tarification est déjà utilisée sur une facture.");

            enTransaction(conn -> supprimer(idEcole, idTarification, version, conn));
        }, onSucces, onErreur);
    }

    // ==========================================
    // ACTIONS PAR LOT
    // ==========================================
    public void supprimerEnMasseAsync(String idEcole, List<Tarification> tarifs,
                                      Runnable onSucces, Consumer<Throwable> onErreur) {
        executerSansRetour(() -> {
            for (Tarification t : tarifs) {
                if (tarificationDAO.estUtilise(t.getIdTarification())) {
                    throw new IllegalStateException(
                            "Le tarif « " + t.getIdTarification() + " » est déjà utilisé.");
                }
            }
            enTransaction(conn -> {
                for (Tarification t : tarifs) {
                    long v = t.getVersion() != null ? t.getVersion() : 1L;
                    supprimer(idEcole, t.getIdTarification(), v, conn);
                }
            });
        }, onSucces, onErreur);
    }

    // ==========================================
    // UTILITAIRES
    // ==========================================
    public boolean existeTarif(String idEcole, String idNiveau, String idFiliere,
                               String idAnnee, String idTypeFrais,
                               String typeInscriptionCible, String idAExclure) {
        return tarificationDAO.existeTarif(idEcole, idNiveau, idFiliere,
                idAnnee, idTypeFrais, typeInscriptionCible, idAExclure);
    }

    public boolean estUtilise(String idTarification) {
        return tarificationDAO.estUtilise(idTarification);
    }

    // ==========================================
    // VALIDATION MÉTIER
    // ==========================================
    private void valider(Tarification t) {
        if (t.getIdEcole() == null || t.getIdEcole().isBlank())
            throw new IllegalStateException("L'école est obligatoire.");
        if (t.getIdNiveau() == null || t.getIdNiveau().isBlank())
            throw new IllegalStateException("Le niveau est obligatoire.");
        if (t.getIdAnnee() == null || t.getIdAnnee().isBlank())
            throw new IllegalStateException("L'année scolaire est obligatoire.");
        if (t.getIdTypeFrais() == null || t.getIdTypeFrais().isBlank())
            throw new IllegalStateException("Le type de frais est obligatoire.");
        if (t.getTypeInscriptionCible() == null || t.getTypeInscriptionCible().isBlank())
            throw new IllegalStateException("Le type d'inscription cible est obligatoire.");
        if (t.getMontant() == null || t.getMontant().compareTo(BigDecimal.ZERO) < 0)
            throw new IllegalStateException("Le montant doit être positif ou nul.");

        validerTranches(t);
    }

    private void validerTranches(Tarification t) {
        List<TrancheTarification> tranches = t.getTranches();
        if (tranches.isEmpty())
            throw new IllegalStateException("Au moins une tranche est requise.");

        boolean unique = tranches.size() == 1;
        if (unique) tranches.get(0).setMontant(t.getMontant());

        BigDecimal somme = BigDecimal.ZERO;
        LocalDate precedente = null;
        int ordre = 1;

        for (TrancheTarification tr : tranches) {
            tr.setOrdre(ordre);
            if (tr.getLibelle() == null || tr.getLibelle().isBlank())
                tr.setLibelle(unique ? "Paiement unique" : "Tranche " + ordre);
            if (tr.getMontant() == null || tr.getMontant().signum() < 0
                    || (!unique && tr.getMontant().signum() == 0))
                throw new IllegalStateException("Montant invalide pour la tranche " + ordre + ".");

            if (!unique) {
                LocalDate date = tr.getDateEcheance();
                if (date == null)
                    throw new IllegalStateException("Échéance requise pour la tranche " + ordre + ".");
                if (precedente != null && !date.isAfter(precedente))
                    throw new IllegalStateException("Les échéances doivent être croissantes.");
                precedente = date;
            }
            somme = somme.add(tr.getMontant());
            ordre++;
        }

        if (somme.compareTo(t.getMontant()) != 0)
            throw new IllegalStateException(
                    "La somme des tranches (" + somme.toPlainString()
                            + ") doit égaler le montant du tarif.");
    }

    // ==========================================
    // PERSISTANCE DES TRANCHES
    // ==========================================
    private void rattacher(TrancheTarification tr, Tarification t) {
        tr.setIdEcole(t.getIdEcole());
        tr.setIdTarification(t.getIdTarification());
    }

    private void synchroniserTranches(Tarification t, Connection conn) throws SQLException {
        List<TrancheTarification> existantes = trancheDAO
                .findByTarifications(List.of(t.getIdTarification()), conn)
                .getOrDefault(t.getIdTarification(), List.of());

        Set<String> conservees = new HashSet<>();
        for (TrancheTarification tr : t.getTranches()) {
            if (tr.getIdTrancheTarification() != null) conservees.add(tr.getIdTrancheTarification());
        }
        for (TrancheTarification ancienne : existantes) {
            if (!conservees.contains(ancienne.getIdTrancheTarification()))
                trancheDAO.softDelete(ancienne.getIdTrancheTarification(), conn);
        }

        trancheDAO.libererOrdres(t.getIdTarification(), conn);

        Set<String> idsExistants = new HashSet<>();
        existantes.forEach(e -> idsExistants.add(e.getIdTrancheTarification()));

        for (TrancheTarification tr : t.getTranches()) {
            rattacher(tr, t);
            if (idsExistants.contains(tr.getIdTrancheTarification())) {
                if (!trancheDAO.update(tr, conn))
                    throw new IllegalStateException("Mise à jour d'une tranche impossible.");
            } else {
                tr.setIdTrancheTarification(null);
                trancheDAO.create(tr, conn);
            }
        }
    }

    private void supprimer(String idEcole, String idTarification, long version,
                           Connection conn) throws SQLException {
        if (!tarificationDAO.softDelete(idEcole, idTarification, version, conn))
            throw new IllegalStateException(
                    "Suppression impossible (version obsolète ou tarif introuvable).");
        trancheDAO.softDeleteParTarification(idTarification, conn);
    }

    // ==========================================
    // TRANSACTIONS
    // ==========================================
    @FunctionalInterface
    private interface Operation {
        void executer(Connection conn) throws SQLException;
    }

    private void enTransaction(Operation operation) {
        try (Connection conn = Database.getConnexion()) {
            conn.setAutoCommit(false);
            try {
                operation.executer(conn);
                conn.commit();
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur base de données : " + e.getMessage(), e);
        }
    }
}