// service/Finance/RemboursementService.java
package org.erpklassup.erpklassup.service.Finance;

import org.erpklassup.erpklassup.dao.Finance.PaiementDAO;
import org.erpklassup.erpklassup.dao.Finance.RemboursementDAO;
import org.erpklassup.erpklassup.dto.Finance.CreerRemboursementCommande;
import org.erpklassup.erpklassup.enums.ModePaiement;
import org.erpklassup.erpklassup.enums.TypeCompteur;
import org.erpklassup.erpklassup.models.Finance.LignePaiement;
import org.erpklassup.erpklassup.models.Finance.Paiement;
import org.erpklassup.erpklassup.models.Finance.Remboursement;
import org.erpklassup.erpklassup.service.RBAC.AuditService;
import org.erpklassup.erpklassup.service.RBAC.ServiceAsyncBase;
import org.erpklassup.erpklassup.util.Tx;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Remboursements (sortie d'argent). Deux sources remboursables seulement,
 * pour ne jamais fausser Facture.montantPaye :
 *
 *   - Paiement VALIDE  → seules les AVANCES (trop-perçu non imputé) sont
 *                        remboursables ; les lignes d'avance consommées sont
 *                        réduites ou soft-deletées.
 *   - Paiement ANNULE  → le reçu entier est remboursable (montantTotal moins
 *                        ce qui a déjà été remboursé), sans toucher aux lignes.
 *
 * Pour rembourser de l'argent déjà imputé à une facture : annuler d'abord le
 * paiement (PaiementService.annuler), puis rembourser le reçu annulé.
 */
public class RemboursementService extends ServiceAsyncBase {

    private final RemboursementDAO remboursementDAO;
    private final PaiementDAO paiementDAO;
    private final CompteurService compteurService;
    private final AuditService auditService;

    public RemboursementService() {
        this(new RemboursementDAO(), new PaiementDAO(),
                new CompteurService(), new AuditService());
    }

    public RemboursementService(RemboursementDAO remboursementDAO,
                                PaiementDAO paiementDAO,
                                CompteurService compteurService,
                                AuditService auditService) {
        this.remboursementDAO = remboursementDAO;
        this.paiementDAO = paiementDAO;
        this.compteurService = compteurService;
        this.auditService = auditService;
    }

    // ==========================================
    // MONTANT REMBOURSABLE (aide à la saisie)
    // ==========================================

    /** Ce qu'on peut encore rembourser sur ce paiement, selon son statut. */
    public BigDecimal montantRemboursable(String idEcole, String idPaiement) {
        validerIdentifiant(idEcole, "L'école");
        validerIdentifiant(idPaiement, "Le paiement");

        return Tx.executer(conn -> {
            Paiement p = paiementDAO.verrouiller(conn, idPaiement)
                    .orElseThrow(() -> new ErreurMetier("Paiement introuvable."));

            verifierEcole(p, idEcole);
            return calculerRemboursable(conn, p);
        });
    }

    public void montantRemboursableAsync(String idEcole, String idPaiement,
                                         Consumer<BigDecimal> onSucces,
                                         Consumer<Throwable> onErreur) {
        executer(() -> montantRemboursable(idEcole, idPaiement), onSucces, onErreur);
    }

    // ==========================================
    // REMBOURSEMENT
    // ==========================================

    public Remboursement rembourser(CreerRemboursementCommande commande) {
        validerCommande(commande);

        Remboursement remboursement = Tx.executer(conn -> {

            Paiement paiement = paiementDAO.verrouiller(conn, commande.idPaiementOrigine())
                    .orElseThrow(() -> new ErreurMetier("Paiement d'origine introuvable."));

            verifierEcole(paiement, commande.idEcole());

            BigDecimal montant = normaliser(commande.montant());
            BigDecimal remboursable = calculerRemboursable(conn, paiement);

            if (montant.compareTo(remboursable) > 0) {
                throw new ErreurMetier("Le montant demandé (" + montant
                        + " FCFA) dépasse le montant remboursable (" + remboursable
                        + " FCFA) pour le reçu " + paiement.getNumeroRecu() + ".");
            }

            // Pour un paiement VALIDE, on consomme les avances à hauteur du remboursement.
            if ("VALIDE".equals(paiement.getStatut())) {
                consommerAvances(conn, paiement.getIdPaiement(), montant);
            }

            Remboursement r = new Remboursement();
            r.setIdRemboursement("RMB-" + UUID.randomUUID());
            r.setIdEcole(paiement.getIdEcole());
            r.setIdPaiementOrigine(paiement.getIdPaiement());
            r.setIdEleve(paiement.getIdEleve());
            r.setIdAnnee(paiement.getIdAnnee());
            r.setNumeroRemboursement(compteurService.genererNumero(
                    conn, TypeCompteur.REMBOURSEMENT,
                    paiement.getIdEcole(), paiement.getIdAnnee()));
            r.setMontant(montant);
            r.setModeRemboursement(commande.modeRemboursement());
            r.setMotif(commande.motif().trim());
            r.setDateRemboursement(LocalDate.now());
            r.setStatut("VALIDE");
            r.setAccordePar(commande.accordePar());

            remboursementDAO.inserer(conn, r);
            return r;
        });

        tracer("REMBOURSEMENT", "Remboursement " + remboursement.getNumeroRemboursement()
                + " de " + remboursement.getMontant() + " FCFA sur le reçu d'origine "
                + remboursement.getIdPaiementOrigine() + " (élève "
                + remboursement.getIdEleve() + ") : " + remboursement.getMotif());

        return remboursement;
    }

    public void rembourserAsync(CreerRemboursementCommande commande,
                                Consumer<Remboursement> onSucces,
                                Consumer<Throwable> onErreur) {
        executer(() -> rembourser(commande), onSucces, onErreur);
    }

    // ==========================================
    // ANNULATION D'UN REMBOURSEMENT (erreur de saisie)
    // ==========================================

    public void annuler(String idEcole, String idRemboursement, String motif,
                        String idUtilisateur) {
        validerIdentifiant(idEcole, "L'école");
        validerIdentifiant(idRemboursement, "Le remboursement");
        validerIdentifiant(idUtilisateur, "L'utilisateur");

        if (motif == null || motif.isBlank()) {
            throw new ErreurMetier("Le motif d'annulation est obligatoire.");
        }

        String numero = Tx.executer(conn -> {
            Remboursement r = remboursementDAO.verrouiller(conn, idRemboursement)
                    .orElseThrow(() -> new ErreurMetier("Remboursement introuvable."));

            if (!idEcole.equals(r.getIdEcole())) {
                throw new ErreurMetier("Ce remboursement n'appartient pas à cette école.");
            }
            if ("ANNULE".equals(r.getStatut())) {
                throw new ErreurMetier("Ce remboursement est déjà annulé.");
            }

            // On ne reconstitue pas automatiquement les avances consommées : l'argent
            // est ressorti de la caisse. L'annulation ici corrige une saisie erronée
            // (ex. remboursement jamais remis au parent). La ré-émission d'une avance,
            // si nécessaire, passe par un nouvel encaissement tracé.
            remboursementDAO.annuler(conn, idRemboursement, idUtilisateur);
            return r.getNumeroRemboursement();
        });

        tracer("ANNULATION_REMBOURSEMENT", "Remboursement " + numero
                + " annulé : " + motif);
    }

    public void annulerAsync(String idEcole, String idRemboursement, String motif,
                             String idUtilisateur, Runnable onSucces,
                             Consumer<Throwable> onErreur) {
        executerSansRetour(() -> annuler(idEcole, idRemboursement, motif, idUtilisateur),
                onSucces, onErreur);
    }

    // ==========================================
    // LECTURES
    // ==========================================

    public Optional<Remboursement> charger(String idRemboursement) {
        validerIdentifiant(idRemboursement, "Le remboursement");
        return remboursementDAO.findById(idRemboursement);
    }

    public void chargerAsync(String idRemboursement,
                             Consumer<Optional<Remboursement>> onSucces,
                             Consumer<Throwable> onErreur) {
        executer(() -> charger(idRemboursement), onSucces, onErreur);
    }

    public List<Remboursement> listerParEleve(String idEcole, String idEleve, String idAnnee) {
        validerIdentifiant(idEcole, "L'école");
        validerIdentifiant(idEleve, "L'élève");
        validerIdentifiant(idAnnee, "L'année scolaire");
        return remboursementDAO.findByEleve(idEcole, idEleve, idAnnee);
    }

    public void listerParEleveAsync(String idEcole, String idEleve, String idAnnee,
                                    Consumer<List<Remboursement>> onSucces,
                                    Consumer<Throwable> onErreur) {
        long jeton = nouvelleRequete();
        executer(() -> listerParEleve(idEcole, idEleve, idAnnee),
                resultat -> { if (estRequeteActuelle(jeton)) onSucces.accept(resultat); },
                erreur -> { if (estRequeteActuelle(jeton)) onErreur.accept(erreur); });
    }

    public List<Remboursement> listerParPaiement(String idEcole, String idPaiement) {
        validerIdentifiant(idEcole, "L'école");
        validerIdentifiant(idPaiement, "Le paiement");
        return remboursementDAO.findByPaiement(idEcole, idPaiement);
    }

    public void listerParPaiementAsync(String idEcole, String idPaiement,
                                       Consumer<List<Remboursement>> onSucces,
                                       Consumer<Throwable> onErreur) {
        executer(() -> listerParPaiement(idEcole, idPaiement), onSucces, onErreur);
    }

    /** Journal des sorties de caisse d'une journée. idAgent null = tous. */
    public List<Remboursement> journal(String idEcole, LocalDate jour, String idAgent) {
        validerIdentifiant(idEcole, "L'école");
        return remboursementDAO.journal(idEcole, jour == null ? LocalDate.now() : jour, idAgent);
    }

    public void journalAsync(String idEcole, LocalDate jour, String idAgent,
                             Consumer<List<Remboursement>> onSucces,
                             Consumer<Throwable> onErreur) {
        long jeton = nouvelleRequete();
        executer(() -> journal(idEcole, jour, idAgent),
                resultat -> { if (estRequeteActuelle(jeton)) onSucces.accept(resultat); },
                erreur -> { if (estRequeteActuelle(jeton)) onErreur.accept(erreur); });
    }

    // ==========================================
    // LOGIQUE INTERNE
    // ==========================================

    private BigDecimal calculerRemboursable(java.sql.Connection conn, Paiement p)
            throws Exception {

        if ("ANNULE".equals(p.getStatut())) {
            BigDecimal dejaRembourse =
                    remboursementDAO.totalRembourseValide(conn, p.getIdPaiement());
            return normaliser(p.getMontantTotal().subtract(dejaRembourse)).max(BigDecimal.ZERO);
        }

        if ("VALIDE".equals(p.getStatut())) {
            // Seules les avances actives sont remboursables (elles décroissent à
            // chaque remboursement, donc inutile de soustraire le déjà-remboursé).
            return normaliser(paiementDAO.sommeAvancesActives(conn, p.getIdPaiement()));
        }

        return BigDecimal.ZERO;
    }

    /** Consomme les avances les plus anciennes jusqu'à couvrir le montant remboursé. */
    private void consommerAvances(java.sql.Connection conn, String idPaiement, BigDecimal montant)
            throws Exception {

        BigDecimal restant = montant;
        List<LignePaiement> avances =
                paiementDAO.verrouillerAvancesActives(conn, idPaiement);

        for (LignePaiement avance : avances) {
            if (restant.signum() <= 0) break;

            BigDecimal dispo = normaliser(avance.getMontant());

            if (dispo.compareTo(restant) <= 0) {
                paiementDAO.supprimerLigne(conn, avance.getIdLignePaiement());
                restant = restant.subtract(dispo);
            } else {
                paiementDAO.reduireMontantLigne(conn, avance.getIdLignePaiement(),
                        dispo.subtract(restant));
                restant = BigDecimal.ZERO;
            }
        }

        if (restant.signum() > 0) {
            // Ne devrait jamais arriver : calculerRemboursable borne déjà le montant.
            throw new ErreurMetier("Avances insuffisantes pour couvrir le remboursement "
                    + "(incohérence détectée, opération annulée).");
        }
    }

    // ==========================================
    // VALIDATION
    // ==========================================

    private void validerCommande(CreerRemboursementCommande c) {
        if (c == null) throw new ErreurMetier("La commande est obligatoire.");

        validerIdentifiant(c.idEcole(), "L'école");
        validerIdentifiant(c.idPaiementOrigine(), "Le paiement d'origine");
        validerIdentifiant(c.accordePar(), "L'agent qui autorise le remboursement");

        if (c.montant() == null || c.montant().signum() <= 0) {
            throw new ErreurMetier("Le montant du remboursement doit être strictement positif.");
        }
        if (c.motif() == null || c.motif().isBlank()) {
            throw new ErreurMetier("Le motif du remboursement est obligatoire.");
        }
        try {
            ModePaiement.valueOf(c.modeRemboursement());
        } catch (Exception e) {
            throw new ErreurMetier("Mode de remboursement invalide : " + c.modeRemboursement());
        }
    }

    private void verifierEcole(Paiement p, String idEcole) {
        if (!idEcole.equals(p.getIdEcole())) {
            throw new ErreurMetier("Ce paiement n'appartient pas à cette école.");
        }
    }

    private void validerIdentifiant(String valeur, String libelle) {
        if (valeur == null || valeur.isBlank()) {
            throw new ErreurMetier(libelle + " est obligatoire.");
        }
    }

    private BigDecimal normaliser(BigDecimal montant) {
        return (montant == null ? BigDecimal.ZERO : montant).setScale(2, RoundingMode.HALF_UP);
    }

    private void tracer(String action, String details) {
        try {
            auditService.tracerActionSync("FINANCE", action, details);
        } catch (Exception e) {
            System.err.println("Audit non enregistré (" + action + ") : " + e.getMessage());
        }
    }
}