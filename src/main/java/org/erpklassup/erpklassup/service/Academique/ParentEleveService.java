package org.erpklassup.erpklassup.service.Academique;

import org.erpklassup.erpklassup.dao.Academique.ParentEleveDAO;
import org.erpklassup.erpklassup.models.Academique.ParentEleve;
import org.erpklassup.erpklassup.service.RBAC.ServiceAsyncBase;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public class ParentEleveService extends ServiceAsyncBase {

    private final ParentEleveDAO parentEleveDAO;

    public ParentEleveService() {
        this(new ParentEleveDAO());
    }

    public ParentEleveService(ParentEleveDAO parentEleveDAO) {
        this.parentEleveDAO = parentEleveDAO;
    }

    // ============================================
    // LECTURE
    // ============================================

    public Optional<ParentEleve> charger(String idEcole, String idParentEleve) {
        validerIdentifiant(idEcole, "L'école");
        validerIdentifiant(idParentEleve, "Le lien parent-élève");
        return parentEleveDAO.findById(idEcole, idParentEleve);
    }

    public void chargerAsync(String idEcole, String idParentEleve,
                             Consumer<Optional<ParentEleve>> onSucces,
                             Consumer<Throwable> onErreur) {
        executer(() -> charger(idEcole, idParentEleve), onSucces, onErreur);
    }

    public List<ParentEleve> listerParEleve(String idEcole, String idEleve) {
        validerIdentifiant(idEcole, "L'école");
        validerIdentifiant(idEleve, "L'élève");
        return parentEleveDAO.findByEleve(idEcole, idEleve);
    }

    public void listerParEleveAsync(String idEcole, String idEleve,
                                    Consumer<List<ParentEleve>> onSucces,
                                    Consumer<Throwable> onErreur) {
        executer(() -> listerParEleve(idEcole, idEleve), onSucces, onErreur);
    }

    public List<ParentEleve> listerParParent(String idEcole, String idParent) {
        validerIdentifiant(idEcole, "L'école");
        validerIdentifiant(idParent, "Le parent");
        return parentEleveDAO.findByParent(idEcole, idParent);
    }

    public void listerParParentAsync(String idEcole, String idParent,
                                     Consumer<List<ParentEleve>> onSucces,
                                     Consumer<Throwable> onErreur) {
        executer(() -> listerParParent(idEcole, idParent), onSucces, onErreur);
    }

    public Optional<ParentEleve> chargerContactPrincipal(String idEcole, String idEleve) {
        validerIdentifiant(idEcole, "L'école");
        validerIdentifiant(idEleve, "L'élève");
        return parentEleveDAO.findContactPrincipal(idEcole, idEleve);
    }

    public Optional<ParentEleve> chargerPayeurPrincipal(String idEcole, String idEleve) {
        validerIdentifiant(idEcole, "L'école");
        validerIdentifiant(idEleve, "L'élève");
        return parentEleveDAO.findPayeurPrincipal(idEcole, idEleve);
    }

    // ============================================
    // CRÉATION
    // ============================================

    /**
     * Ajoute un nouveau lien parent-élève.
     * Les conflits (doublon, contact principal déjà pris, payeur déjà pris)
     * sont détectés par le DAO qui lève une SQLException.
     */
    public void creer(ParentEleve lien) {
        valider(lien);
        if (!safeCreate(lien)) {
            throw new IllegalStateException(
                    "Impossible de créer le lien parent-élève (conflit d'unicité ou erreur BDD).");
        }
    }

    public void creerAsync(ParentEleve lien,
                           Runnable onSucces,
                           Consumer<Throwable> onErreur) {
        executerSansRetour(() -> creer(lien), onSucces, onErreur);
    }

    // ============================================
    // MODIFICATION
    // ============================================

    public void modifier(ParentEleve lien) {
        valider(lien);
        validerIdentifiant(lien.getIdParentEleve(), "L'identifiant du lien");
        if (!parentEleveDAO.update(lien)) {
            throw new IllegalStateException(
                    "Impossible de modifier le lien : il a peut-être été supprimé ou modifié entre-temps.");
        }
    }

    public void modifierAsync(ParentEleve lien,
                              Runnable onSucces,
                              Consumer<Throwable> onErreur) {
        executerSansRetour(() -> modifier(lien), onSucces, onErreur);
    }

    // ============================================
    // CHANGEMENT DE CONTACT PRINCIPAL / PAYEUR
    // ============================================

    /**
     * Bascule le contact principal vers un autre lien de l'élève.
     * Transaction atomique gérée par le DAO.
     */
    public void changerContactPrincipal(String idEcole, String idEleve, String idParentEleveNouveau) {
        validerIdentifiant(idEcole, "L'école");
        validerIdentifiant(idEleve, "L'élève");
        validerIdentifiant(idParentEleveNouveau, "Le nouveau lien");
        if (!parentEleveDAO.changerContactPrincipal(idEcole, idEleve, idParentEleveNouveau)) {
            throw new IllegalStateException("Impossible de changer le contact principal.");
        }
    }

    public void changerContactPrincipalAsync(String idEcole, String idEleve, String idParentEleveNouveau,
                                             Runnable onSucces,
                                             Consumer<Throwable> onErreur) {
        executerSansRetour(
                () -> changerContactPrincipal(idEcole, idEleve, idParentEleveNouveau),
                onSucces, onErreur);
    }

    public void changerPayeurPrincipal(String idEcole, String idEleve, String idParentEleveNouveau) {
        validerIdentifiant(idEcole, "L'école");
        validerIdentifiant(idEleve, "L'élève");
        validerIdentifiant(idParentEleveNouveau, "Le nouveau lien");
        if (!parentEleveDAO.changerPayeurPrincipal(idEcole, idEleve, idParentEleveNouveau)) {
            throw new IllegalStateException("Impossible de changer le payeur principal.");
        }
    }

    public void changerPayeurPrincipalAsync(String idEcole, String idEleve, String idParentEleveNouveau,
                                            Runnable onSucces,
                                            Consumer<Throwable> onErreur) {
        executerSansRetour(
                () -> changerPayeurPrincipal(idEcole, idEleve, idParentEleveNouveau),
                onSucces, onErreur);
    }

    // ============================================
    // SUPPRESSION
    // ============================================

    public void supprimer(String idEcole, String idParentEleve) {
        validerIdentifiant(idEcole, "L'école");
        validerIdentifiant(idParentEleve, "Le lien parent-élève");
        if (!parentEleveDAO.softDelete(idEcole, idParentEleve)) {
            throw new IllegalStateException("Impossible de supprimer le lien parent-élève.");
        }
    }

    public void supprimerAsync(String idEcole, String idParentEleve,
                               Runnable onSucces,
                               Consumer<Throwable> onErreur) {
        executerSansRetour(() -> supprimer(idEcole, idParentEleve), onSucces, onErreur);
    }

    // ============================================
    // HELPERS
    // ============================================

    public boolean lienExiste(String idEcole, String idParent, String idEleve) {
        validerIdentifiant(idEcole, "L'école");
        validerIdentifiant(idParent, "Le parent");
        validerIdentifiant(idEleve, "L'élève");
        return parentEleveDAO.lienExiste(idEcole, idParent, idEleve);
    }

    private boolean safeCreate(ParentEleve lien) {
        try {
            return parentEleveDAO.create(lien);
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            System.err.println("Erreur creer lien parent-élève : " + e.getMessage());
            return false;
        }
    }

    private void valider(ParentEleve lien) {
        if (lien == null) {
            throw new IllegalArgumentException("Le lien parent-élève est obligatoire.");
        }
        validerIdentifiant(lien.getIdEcole(), "L'école");
        validerIdentifiant(lien.getIdParent(), "Le parent");
        validerIdentifiant(lien.getIdEleve(), "L'élève");
        if (lien.getLienParente() == null || lien.getLienParente().isBlank()) {
            throw new IllegalArgumentException("Le lien de parenté est obligatoire.");
        }
    }

    private void validerIdentifiant(String valeur, String libelle) {
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException(libelle + " est obligatoire.");
        }
    }


}