package org.erpklassup.erpklassup.service.Academique;

import org.erpklassup.erpklassup.dao.Academique.ParentDAO;
import org.erpklassup.erpklassup.models.Academique.Parent;
import org.erpklassup.erpklassup.service.RBAC.ServiceAsyncBase;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public class ParentService extends ServiceAsyncBase {

    private final ParentDAO parentDAO;

    public ParentService() {
        this(new ParentDAO());
    }

    public ParentService(ParentDAO parentDAO) {
        this.parentDAO = parentDAO;
    }

    /**
     * Recherche asynchrone de parents pour l'auto-complétion de l'étape Famille.
     */
    public void rechercherAsync(String idEcole, String terme,
                                Consumer<List<Parent>> onSucces,
                                Consumer<Throwable> onErreur) {
        long jeton = nouvelleRequete();
        executer(() -> parentDAO.rechercher(idEcole, terme),
                resultat -> {
                    if (estRequeteActuelle(jeton)) onSucces.accept(resultat);
                },
                erreur -> {
                    if (estRequeteActuelle(jeton)) onErreur.accept(erreur);
                });
    }
    public Optional<Parent> charger(String idParent) {
        if (idParent == null || idParent.isBlank()) return Optional.empty();
        return parentDAO.findById(idParent);
    }

    public void chargerAsync(String idParent,
                             Consumer<Optional<Parent>> onSucces,
                             Consumer<Throwable> onErreur) {
        executer(() -> charger(idParent), onSucces, onErreur);
    }
}