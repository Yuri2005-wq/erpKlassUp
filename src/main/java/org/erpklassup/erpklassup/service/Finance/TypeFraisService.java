// service/Finance/TypeFraisService.java
package org.erpklassup.erpklassup.service.Finance;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import org.erpklassup.erpklassup.dao.Finance.TarificationDAO;
import org.erpklassup.erpklassup.dao.Finance.TypeFraisDAO;
import org.erpklassup.erpklassup.models.Finance.TypeFrais;
import org.erpklassup.erpklassup.service.RBAC.Autorisation;
import org.erpklassup.erpklassup.service.RBAC.ServiceAsyncBase;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class TypeFraisService extends ServiceAsyncBase {

    private final TypeFraisDAO typeFraisDAO;
    private final TarificationDAO tarificationDAO;

    // ==========================================
    // CONSTRUCTEURS
    // ==========================================
    public TypeFraisService() {
        this(new TypeFraisDAO(), new TarificationDAO());
    }

    public TypeFraisService(TypeFraisDAO typeFraisDAO, TarificationDAO tarificationDAO) {
        this.typeFraisDAO = typeFraisDAO;
        this.tarificationDAO = tarificationDAO;
    }

    // ==========================================
    // RECHERCHE
    // ==========================================
    public ObservableList<TypeFrais> listerParEcole(String idEcole) {
        return FXCollections.observableArrayList(typeFraisDAO.findByEcole(idEcole));
    }

    public void listerParEcoleAsync(String idEcole,
                                    Consumer<List<TypeFrais>> onSucces,
                                    Consumer<Throwable> onErreur) {
        executer(() -> typeFraisDAO.findByEcole(idEcole), onSucces, onErreur);
    }

    public void listerParCategorieAsync(String idEcole, String categorie,
                                        Consumer<List<TypeFrais>> onSucces,
                                        Consumer<Throwable> onErreur) {
        executer(() -> typeFraisDAO.findByCategorie(idEcole, categorie), onSucces, onErreur);
    }

    public Optional<TypeFrais> findById(String idTypeFrais) {
        return typeFraisDAO.findById(idTypeFrais);
    }

    public void findByIdAsync(String idTypeFrais,
                              Consumer<Optional<TypeFrais>> onSucces,
                              Consumer<Throwable> onErreur) {
        executer(() -> typeFraisDAO.findById(idTypeFrais), onSucces, onErreur);
    }

    // ==========================================
    // CRÉATION / MODIFICATION / SUPPRESSION
    // ==========================================
    public void creerAsync(TypeFrais tf,
                           Runnable onSucces,
                           Consumer<Throwable> onErreur) {
        executerSansRetour(() -> {
            // ⚠️ Permissions RBAC désactivées tant que les actions ne sont pas créées
            // dans la table Permission / ActionPermission.
            // Pour réactiver : décommenter la ligne ci-dessous et créer la permission
            // "typefrais.creer" dans le module RBAC.
            // Autorisation.exigerAction("typefrais.creer");

            if (tf.getIdEcole() == null || tf.getIdEcole().isBlank())
                throw new IllegalStateException("L'école est obligatoire.");
            if (tf.getCodeFrais() == null || tf.getCodeFrais().isBlank())
                throw new IllegalStateException("Le code du type de frais est obligatoire.");
            if (tf.getLibelle() == null || tf.getLibelle().isBlank())
                throw new IllegalStateException("Le libellé est obligatoire.");
            if (tf.getCategorie() == null || tf.getCategorie().isBlank())
                throw new IllegalStateException("La catégorie est obligatoire.");
            if (tf.getBeneficiaire() == null || tf.getBeneficiaire().isBlank())
                throw new IllegalStateException("Le bénéficiaire est obligatoire.");

            if (typeFraisDAO.existeCode(tf.getIdEcole(), tf.getCodeFrais(), null))
                throw new IllegalStateException("Ce code de frais existe déjà pour cette école.");

            if (!typeFraisDAO.create(tf))
                throw new IllegalStateException("Création du type de frais impossible.");
        }, onSucces, onErreur);
    }

    public void modifierAsync(TypeFrais tf,
                              Runnable onSucces,
                              Consumer<Throwable> onErreur) {
        executerSansRetour(() -> {
            // ⚠️ Permissions RBAC désactivées — voir commentaire dans creerAsync().
            // Autorisation.exigerAction("typefrais.modifier");

            if (tf.getIdTypeFrais() == null || tf.getIdTypeFrais().isBlank())
                throw new IllegalStateException("Identifiant du type de frais manquant.");
            if (tf.getLibelle() == null || tf.getLibelle().isBlank())
                throw new IllegalStateException("Le libellé est obligatoire.");

            if (!typeFraisDAO.update(tf))
                throw new IllegalStateException(
                        "Mise à jour impossible (version obsolète ou type de frais supprimé).");
        }, onSucces, onErreur);
    }

    public void supprimerAsync(String idEcole, String idTypeFrais, long version,
                               Runnable onSucces,
                               Consumer<Throwable> onErreur) {
        executerSansRetour(() -> {
            // ⚠️ Permissions RBAC désactivées — voir commentaire dans creerAsync().
            // Autorisation.exigerAction("typefrais.supprimer");

            if (typeFraisDAO.estUtilise(idTypeFrais))
                throw new IllegalStateException(
                        "Ce type de frais est déjà utilisé sur une facture ou un tarif.");

            if (!typeFraisDAO.softDelete(idEcole, idTypeFrais, version))
                throw new IllegalStateException(
                        "Suppression impossible (version obsolète ou type de frais introuvable).");
        }, onSucces, onErreur);
    }

    // ==========================================
    // ACTIONS PAR LOT
    // ==========================================
    public void supprimerEnMasseAsync(String idEcole,
                                      List<TypeFrais> types,
                                      Runnable onSucces,
                                      Consumer<Throwable> onErreur) {
        executerSansRetour(() -> {
            // ⚠️ Permissions RBAC désactivées — voir commentaire dans creerAsync().
            // Autorisation.exigerAction("typefrais.supprimer");

            for (TypeFrais tf : types) {
                if (typeFraisDAO.estUtilise(tf.getIdTypeFrais())) {
                    throw new IllegalStateException(
                            "Le type de frais « " + tf.getLibelle() + " » est déjà utilisé.");
                }
            }
            for (TypeFrais tf : types) {
                long v = tf.getVersion() != null ? tf.getVersion() : 1L;
                typeFraisDAO.softDelete(idEcole, tf.getIdTypeFrais(), v);
            }
        }, onSucces, onErreur);
    }

    // ==========================================
    // VÉRIFICATIONS / UTILITAIRES
    // ==========================================
    public boolean existeCode(String idEcole, String codeFrais, String idAExclure) {
        return typeFraisDAO.existeCode(idEcole, codeFrais, idAExclure);
    }

    public boolean estUtilise(String idTypeFrais) {
        return typeFraisDAO.estUtilise(idTypeFrais);
    }

    public long compterTarifsAssocies(String idTypeFrais) {
        return tarificationDAO.findByEcole("").stream()
                .filter(t -> idTypeFrais.equals(t.getIdTypeFrais()))
                .count();
    }
}