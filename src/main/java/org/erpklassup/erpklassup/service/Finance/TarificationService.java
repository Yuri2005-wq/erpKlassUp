// service/Finance/TarificationService.java
package org.erpklassup.erpklassup.service.Finance;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import org.erpklassup.erpklassup.dao.Finance.TarificationDAO;
import org.erpklassup.erpklassup.models.Finance.Tarification;
import org.erpklassup.erpklassup.service.RBAC.ServiceAsyncBase;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class TarificationService extends ServiceAsyncBase {

    private final TarificationDAO tarificationDAO;

    // ==========================================
    // CONSTRUCTEURS
    // ==========================================
    public TarificationService() {
        this(new TarificationDAO());
    }

    public TarificationService(TarificationDAO tarificationDAO) {
        this.tarificationDAO = tarificationDAO;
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

    /**
     * Résout le tarif applicable à un contexte d'inscription.
     * Priorité : filière spécifique > @ALL, cible exacte > TOUS.
     */
    public Optional<Tarification> findTarifApplicable(String idEcole,
                                                      String idNiveau,
                                                      String idFiliere,
                                                      String idAnnee,
                                                      String idTypeFrais,
                                                      String typeInscription) {
        return tarificationDAO.findTarifApplicable(
                idEcole, idNiveau, idFiliere, idAnnee, idTypeFrais, typeInscription);
    }

    public void findTarifApplicableAsync(String idEcole,
                                         String idNiveau,
                                         String idFiliere,
                                         String idAnnee,
                                         String idTypeFrais,
                                         String typeInscription,
                                         Consumer<Optional<Tarification>> onSucces,
                                         Consumer<Throwable> onErreur) {
        executer(() -> tarificationDAO.findTarifApplicable(
                        idEcole, idNiveau, idFiliere, idAnnee, idTypeFrais, typeInscription),
                onSucces, onErreur);
    }

    // ==========================================
    // CRÉATION / MODIFICATION / SUPPRESSION
    // ==========================================
    public void creerAsync(Tarification t,
                           Runnable onSucces,
                           Consumer<Throwable> onErreur) {
        executerSansRetour(() -> {
            // ⚠️ Permissions RBAC désactivées tant que les actions ne sont pas créées
            // dans la table Permission / ActionPermission.
            // Pour réactiver : décommenter la ligne ci-dessous et créer la permission
            // "tarification.creer" dans le module RBAC.
            // Autorisation.exigerAction("tarification.creer");

            valider(t);

            if (tarificationDAO.existeTarif(
                    t.getIdEcole(), t.getIdNiveau(), t.getIdFiliere(),
                    t.getIdAnnee(), t.getIdTypeFrais(),
                    t.getTypeInscriptionCible(), null)) {
                throw new IllegalStateException(
                        "Un tarif existe déjà pour ce niveau/filière/année/type/cible.");
            }

            if (!tarificationDAO.create(t))
                throw new IllegalStateException("Création de la tarification impossible.");
        }, onSucces, onErreur);
    }

    public void modifierAsync(Tarification t,
                              Runnable onSucces,
                              Consumer<Throwable> onErreur) {
        executerSansRetour(() -> {
            // ⚠️ Permissions RBAC désactivées — voir commentaire dans creerAsync().
            // Autorisation.exigerAction("tarification.modifier");

            if (t.getIdTarification() == null || t.getIdTarification().isBlank())
                throw new IllegalStateException("Identifiant de la tarification manquant.");

            valider(t);

            if (tarificationDAO.existeTarif(
                    t.getIdEcole(), t.getIdNiveau(), t.getIdFiliere(),
                    t.getIdAnnee(), t.getIdTypeFrais(),
                    t.getTypeInscriptionCible(), t.getIdTarification())) {
                throw new IllegalStateException(
                        "Un autre tarif existe déjà pour ce contexte.");
            }

            if (!tarificationDAO.update(t))
                throw new IllegalStateException(
                        "Mise à jour impossible (version obsolète ou tarif supprimé).");
        }, onSucces, onErreur);
    }

    public void supprimerAsync(String idEcole, String idTarification, long version,
                               Runnable onSucces,
                               Consumer<Throwable> onErreur) {
        executerSansRetour(() -> {
            // ⚠️ Permissions RBAC désactivées — voir commentaire dans creerAsync().
            // Autorisation.exigerAction("tarification.supprimer");

            if (tarificationDAO.estUtilise(idTarification))
                throw new IllegalStateException(
                        "Cette tarification est déjà utilisée sur une facture ou une échéance.");

            if (!tarificationDAO.softDelete(idEcole, idTarification, version))
                throw new IllegalStateException(
                        "Suppression impossible (version obsolète ou tarif introuvable).");
        }, onSucces, onErreur);
    }

    // ==========================================
    // ACTIONS PAR LOT
    // ==========================================
    public void supprimerEnMasseAsync(String idEcole,
                                      List<Tarification> tarifs,
                                      Runnable onSucces,
                                      Consumer<Throwable> onErreur) {
        executerSansRetour(() -> {
            // ⚠️ Permissions RBAC désactivées — voir commentaire dans creerAsync().
            // Autorisation.exigerAction("tarification.supprimer");

            for (Tarification t : tarifs) {
                if (tarificationDAO.estUtilise(t.getIdTarification())) {
                    throw new IllegalStateException(
                            "Le tarif « " + t.getIdTarification() + " » est déjà utilisé.");
                }
            }
            for (Tarification t : tarifs) {
                long v = t.getVersion() != null ? t.getVersion() : 1L;
                tarificationDAO.softDelete(idEcole, t.getIdTarification(), v);
            }
        }, onSucces, onErreur);
    }

    // ==========================================
    // UTILITAIRES
    // ==========================================
    public boolean existeTarif(String idEcole,
                               String idNiveau,
                               String idFiliere,
                               String idAnnee,
                               String idTypeFrais,
                               String typeInscriptionCible,
                               String idAExclure) {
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
    }
}