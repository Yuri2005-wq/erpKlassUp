package org.erpklassup.erpklassup.service.Academique;

import org.erpklassup.erpklassup.dao.Academique.InscriptionDAO;
import org.erpklassup.erpklassup.models.Academique.Inscription;
import org.erpklassup.erpklassup.service.ServiceAsyncBase;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

public class InscriptionService extends ServiceAsyncBase {

    private final InscriptionDAO inscriptionDAO;

    public InscriptionService() {
        this(new InscriptionDAO());
    }

    public InscriptionService(InscriptionDAO inscriptionDAO) {
        this.inscriptionDAO = inscriptionDAO;
    }

    // ============================================
    // CRÉATION
    // ============================================
    public void creer(Inscription ins) {
        valider(ins);

        // Générer l'ID et le numéro si absents
        if (ins.getIdInscription() == null || ins.getIdInscription().isBlank()) {
            ins.setIdInscription(UUID.randomUUID().toString());
        }
        if (ins.getNumeroInscription() == null || ins.getNumeroInscription().isBlank()) {
            ins.setNumeroInscription(genererNumeroInscription(ins.getIdEcole(), ins.getIdAnnee()));
        }

        // Vérifier l'unicité du numéro
        if (inscriptionDAO.numeroInscriptionExiste(ins.getIdEcole(), ins.getNumeroInscription(), null)) {
            throw new IllegalArgumentException("Ce numéro d'inscription existe déjà.");
        }

        // Vérifier l'unicité élève / année
        Optional<Inscription> existante = inscriptionDAO.findActiveByEleveEtAnnee(
                ins.getIdEcole(), ins.getIdEleve(), ins.getIdAnnee());
        if (existante.isPresent()) {
            throw new IllegalStateException(
                    "Cet élève a déjà une inscription active pour cette année scolaire.");
        }

        if (!inscriptionDAO.create(ins)) {
            throw new IllegalStateException("Impossible de créer l'inscription.");
        }
    }

    public void creerAsync(Inscription ins, Runnable onSucces, Consumer<Throwable> onErreur) {
        executerSansRetour(() -> creer(ins), onSucces, onErreur);
    }

    // ============================================
    // LECTURE
    // ============================================
    public Optional<Inscription> charger(String idEcole, String idInscription) {
        validerIdentifiant(idEcole, "L'école");
        validerIdentifiant(idInscription, "L'inscription");
        return inscriptionDAO.findById(idEcole, idInscription);
    }

    public void chargerAsync(String idEcole, String idInscription,
                             Consumer<Optional<Inscription>> onSucces,
                             Consumer<Throwable> onErreur) {
        executer(() -> charger(idEcole, idInscription), onSucces, onErreur);
    }

    public List<Inscription> listerParEleve(String idEcole, String idEleve) {
        validerIdentifiant(idEcole, "L'école");
        validerIdentifiant(idEleve, "L'élève");
        return inscriptionDAO.findByEleve(idEcole, idEleve);
    }

    public void listerParEleveAsync(String idEcole, String idEleve,
                                    Consumer<List<Inscription>> onSucces,
                                    Consumer<Throwable> onErreur) {
        executer(() -> listerParEleve(idEcole, idEleve), onSucces, onErreur);
    }

    public List<Inscription> listerParClasse(String idEcole, String idClasse) {
        validerIdentifiant(idEcole, "L'école");
        validerIdentifiant(idClasse, "La classe");
        return inscriptionDAO.findByClasse(idEcole, idClasse);
    }

    public void listerParClasseAsync(String idEcole, String idClasse,
                                     Consumer<List<Inscription>> onSucces,
                                     Consumer<Throwable> onErreur) {
        executer(() -> listerParClasse(idEcole, idClasse), onSucces, onErreur);
    }

    public List<Inscription> listerParStatut(String idEcole, String idAnnee, String statut) {
        validerIdentifiant(idEcole, "L'école");
        validerIdentifiant(idAnnee, "L'année");
        if (statut == null || statut.isBlank()) {
            throw new IllegalArgumentException("Le statut est obligatoire.");
        }
        return inscriptionDAO.findByStatut(idEcole, idAnnee, statut);
    }

    public void listerParStatutAsync(String idEcole, String idAnnee, String statut,
                                     Consumer<List<Inscription>> onSucces,
                                     Consumer<Throwable> onErreur) {
        executer(() -> listerParStatut(idEcole, idAnnee, statut), onSucces, onErreur);
    }

    // ============================================
    // VALIDATION & CHANGEMENT DE STATUT
    // ============================================
    public void valider(String idEcole, String idInscription, String idClasse, String idValidateur) {
        validerIdentifiant(idEcole, "L'école");
        validerIdentifiant(idInscription, "L'inscription");
        validerIdentifiant(idClasse, "La classe");
        validerIdentifiant(idValidateur, "Le validateur");

        if (!inscriptionDAO.valider(idEcole, idInscription, idClasse, idValidateur)) {
            throw new IllegalStateException(
                    "Impossible de valider l'inscription : elle n'est peut-être pas en attente.");
        }
    }

    public void validerAsync(String idEcole, String idInscription, String idClasse, String idValidateur,
                             Runnable onSucces, Consumer<Throwable> onErreur) {
        executerSansRetour(() -> valider(idEcole, idInscription, idClasse, idValidateur),
                onSucces, onErreur);
    }

    public void changerStatut(String idEcole, String idInscription, String nouveauStatut, String motif) {
        validerIdentifiant(idEcole, "L'école");
        validerIdentifiant(idInscription, "L'inscription");
        if (nouveauStatut == null || nouveauStatut.isBlank()) {
            throw new IllegalArgumentException("Le nouveau statut est obligatoire.");
        }
        if (!inscriptionDAO.changerStatut(idEcole, idInscription, nouveauStatut, motif)) {
            throw new IllegalStateException("Impossible de changer le statut de l'inscription.");
        }
    }

    public void changerStatutAsync(String idEcole, String idInscription, String nouveauStatut, String motif,
                                   Runnable onSucces, Consumer<Throwable> onErreur) {
        executerSansRetour(() -> changerStatut(idEcole, idInscription, nouveauStatut, motif),
                onSucces, onErreur);
    }

    // ============================================
    // SUPPRESSION
    // ============================================
    public void supprimer(String idEcole, String idInscription) {
        validerIdentifiant(idEcole, "L'école");
        validerIdentifiant(idInscription, "L'inscription");
        Inscription ins = inscriptionDAO.findById(idEcole, idInscription)
                .orElseThrow(() -> new IllegalStateException("Inscription introuvable."));
        long version = ins.getVersion() != null ? ins.getVersion() : 1L;
        if (!inscriptionDAO.softDelete(idEcole, idInscription, version)) {
            throw new IllegalStateException("Impossible de supprimer l'inscription.");
        }
    }

    public void supprimerAsync(String idEcole, String idInscription,
                               Runnable onSucces, Consumer<Throwable> onErreur) {
        executerSansRetour(() -> supprimer(idEcole, idInscription), onSucces, onErreur);
    }

    // ============================================
    // HELPERS
    // ============================================
    private String genererNumeroInscription(String idEcole, String idAnnee) {
        // Exemple : INS-2025-000123 (à adapter selon ton format)
        // Idéalement, faire une requête COUNT(*) sur Inscription pour l'année
        long annee = LocalDateTime.now().getYear();
        return "INS-" + annee + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private void valider(Inscription ins) {
        if (ins == null) throw new IllegalArgumentException("L'inscription est obligatoire.");
        validerIdentifiant(ins.getIdEcole(), "L'école");
        validerIdentifiant(ins.getIdEleve(), "L'élève");
        validerIdentifiant(ins.getIdAnnee(), "L'année scolaire");
        validerIdentifiant(ins.getIdNiveauDemande(), "Le niveau demandé");
        validerIdentifiant(ins.getNumeroInscription(), "Le numéro d'inscription");
    }

    private void validerIdentifiant(String valeur, String libelle) {
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException(libelle + " est obligatoire.");
        }
    }
}