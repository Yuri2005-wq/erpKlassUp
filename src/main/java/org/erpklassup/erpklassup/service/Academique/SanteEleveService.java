package org.erpklassup.erpklassup.service.Academique;

import org.erpklassup.erpklassup.dao.Academique.SanteEleveDAO;
import org.erpklassup.erpklassup.models.Academique.SanteEleve;
import org.erpklassup.erpklassup.service.RBAC.ServiceAsyncBase;

import java.util.Optional;
import java.util.function.Consumer;

/**
 * Service de gestion du dossier médical d'un élève.
 * Le DAO gère les transactions, le service gère les règles métier.
 */
public class SanteEleveService extends ServiceAsyncBase {

    private final SanteEleveDAO santeDAO;

    public SanteEleveService() {
        this(new SanteEleveDAO());
    }

    public SanteEleveService(SanteEleveDAO santeDAO) {
        this.santeDAO = santeDAO;
    }

    // ============================================
    // LECTURE
    // ============================================

    public Optional<SanteEleve> charger(String idEcole, String idEleve) {
        validerIdentifiant(idEcole, "L'école");
        validerIdentifiant(idEleve, "L'élève");
        return santeDAO.findByEleve(idEcole, idEleve);
    }

    public void chargerAsync(String idEcole, String idEleve,
                             Consumer<Optional<SanteEleve>> onSucces,
                             Consumer<Throwable> onErreur) {
        executer(() -> charger(idEcole, idEleve), onSucces, onErreur);
    }

    // ============================================
    // VALIDATION
    // ============================================

    private void validerIdentifiant(String valeur, String libelle) {
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException(libelle + " est obligatoire.");
        }
    }
}