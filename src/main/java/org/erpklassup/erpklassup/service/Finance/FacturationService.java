// service/Finance/FacturationService.java
package org.erpklassup.erpklassup.service.Finance;

import org.erpklassup.erpklassup.dao.Finance.FactureDAO;
import org.erpklassup.erpklassup.dao.Finance.TypeFraisDAO;
import org.erpklassup.erpklassup.dto.Finance.EmettreFactureCommande;
import org.erpklassup.erpklassup.dto.Finance.LigneFactureCommande;
import org.erpklassup.erpklassup.enums.TypeCompteur;
import org.erpklassup.erpklassup.models.Finance.Facture;
import org.erpklassup.erpklassup.models.Finance.LigneFacture;
import org.erpklassup.erpklassup.models.Finance.TypeFrais;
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
 * Émission et gestion des factures (ce que l'élève doit).
 * Toute écriture passe par une transaction unique via Tx.
 */
public class FacturationService extends ServiceAsyncBase {

    private final FactureDAO factureDAO;
    private final TypeFraisDAO typeFraisDAO;
    private final CompteurService compteurService;
    private final AuditService auditService;

    public FacturationService() {
        this(new FactureDAO(), new TypeFraisDAO(), new CompteurService(), new AuditService());
    }

    public FacturationService(FactureDAO factureDAO,
                              TypeFraisDAO typeFraisDAO,
                              CompteurService compteurService,
                              AuditService auditService) {
        this.factureDAO = factureDAO;
        this.typeFraisDAO = typeFraisDAO;
        this.compteurService = compteurService;
        this.auditService = auditService;
    }

    // ==========================================
    // ÉMISSION
    // ==========================================

    public Facture emettre(EmettreFactureCommande commande) {
        validerCommande(commande);

        Facture facture = Tx.executer(conn -> {

            if (commande.idInscription() != null
                    && factureDAO.existePourInscription(conn, commande.idInscription())) {
                throw new ErreurMetier(
                        "Une facture active existe déjà pour cette inscription.");
            }

            BigDecimal brut = commande.lignes().stream()
                    .map(LigneFactureCommande::montant)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)
                    .setScale(2, RoundingMode.HALF_UP);

            BigDecimal remise = normaliser(commande.montantRemise());

            if (remise.compareTo(brut) > 0) {
                throw new ErreurMetier(
                        "La remise (" + remise + ") dépasse le montant total (" + brut + ").");
            }

            if (remise.signum() > 0
                    && (commande.motifRemise() == null || commande.motifRemise().isBlank())) {
                throw new ErreurMetier("Le motif de la remise est obligatoire.");
            }

            Facture f = new Facture();
            f.setIdFacture("FAC-" + UUID.randomUUID());
            f.setIdEcole(commande.idEcole());
            f.setIdEleve(commande.idEleve());
            f.setIdAnnee(commande.idAnnee());
            f.setIdInscription(commande.idInscription());
            f.setNumeroFacture(compteurService.genererNumero(
                    conn, TypeCompteur.FACTURE, commande.idEcole(), commande.idAnnee()));
            f.setDateEmission(commande.dateEmission() == null
                    ? LocalDate.now() : commande.dateEmission());
            f.setDateEcheance(commande.dateEcheance());
            f.setMontantBrut(brut);
            f.setMontantRemise(remise);
            f.setMontantNet(brut.subtract(remise));
            f.setMontantPaye(BigDecimal.ZERO);
            f.setStatut("NON_PAYEE");
            f.setEmisPar(commande.emisPar());
            f.setMotifRemise(commande.motifRemise());

            factureDAO.inserer(conn, f);

            for (LigneFactureCommande lc : commande.lignes()) {
                LigneFacture ligne = new LigneFacture();
                ligne.setIdLigneFacture("LFA-" + UUID.randomUUID());
                ligne.setIdEcole(commande.idEcole());
                ligne.setIdFacture(f.getIdFacture());
                ligne.setIdTypeFrais(lc.idTypeFrais());
                ligne.setLibelle(lc.libelle());
                ligne.setMontant(normaliser(lc.montant()));
                ligne.setDateEcheance(lc.dateEcheance());
                f.getLignes().add(ligne);
            }

            factureDAO.insererLignes(conn, f.getLignes());
            return f;
        });

        tracer("EMISSION_FACTURE", "Facture " + facture.getNumeroFacture()
                + " émise pour l'élève " + facture.getIdEleve()
                + " — net " + facture.getMontantNet());

        return facture;
    }

    public void emettreAsync(EmettreFactureCommande commande,
                             Consumer<Facture> onSucces,
                             Consumer<Throwable> onErreur) {
        executer(() -> emettre(commande), onSucces, onErreur);
    }

    // ==========================================
    // ANNULATION
    // ==========================================

    public void annuler(String idFacture, String motif, String idUtilisateur) {
        if (motif == null || motif.isBlank()) {
            throw new ErreurMetier("Le motif d'annulation est obligatoire.");
        }

        String numero = Tx.executer(conn -> {
            Facture f = factureDAO.verrouiller(conn, idFacture)
                    .orElseThrow(() -> new ErreurMetier("Facture introuvable."));

            if ("ANNULEE".equals(f.getStatut())) {
                throw new ErreurMetier("Cette facture est déjà annulée.");
            }

            if (f.getMontantPaye().signum() > 0) {
                throw new ErreurMetier(
                        "Impossible d'annuler une facture déjà payée (" + f.getMontantPaye()
                                + " FCFA encaissés). Annulez d'abord les paiements concernés.");
            }

            factureDAO.annuler(conn, idFacture, motif, idUtilisateur);
            return f.getNumeroFacture();
        });

        tracer("ANNULATION_FACTURE", "Facture " + numero + " annulée : " + motif);
    }

    public void annulerAsync(String idFacture, String motif, String idUtilisateur,
                             Runnable onSucces, Consumer<Throwable> onErreur) {
        executerSansRetour(() -> annuler(idFacture, motif, idUtilisateur), onSucces, onErreur);
    }

    // ==========================================
    // LECTURES
    // ==========================================

    public Optional<Facture> charger(String idFacture) {
        validerIdentifiant(idFacture, "La facture");
        return factureDAO.findById(idFacture);
    }

    public void chargerAsync(String idFacture,
                             Consumer<Optional<Facture>> onSucces,
                             Consumer<Throwable> onErreur) {
        executer(() -> charger(idFacture), onSucces, onErreur);
    }

    public List<Facture> listerParEleve(String idEcole, String idEleve, String idAnnee) {
        validerIdentifiant(idEcole, "L'école");
        validerIdentifiant(idEleve, "L'élève");
        validerIdentifiant(idAnnee, "L'année scolaire");
        return factureDAO.findByEleve(idEcole, idEleve, idAnnee);
    }

    public void listerParEleveAsync(String idEcole, String idEleve, String idAnnee,
                                    Consumer<List<Facture>> onSucces,
                                    Consumer<Throwable> onErreur) {
        long jeton = nouvelleRequete();
        executer(() -> listerParEleve(idEcole, idEleve, idAnnee),
                resultat -> { if (estRequeteActuelle(jeton)) onSucces.accept(resultat); },
                erreur -> { if (estRequeteActuelle(jeton)) onErreur.accept(erreur); });
    }

    /** Lignes encore dues, échéance la plus ancienne d'abord : base de l'écran de caisse. */
    public List<LigneFacture> lignesImpayees(String idEcole, String idEleve, String idAnnee) {
        validerIdentifiant(idEcole, "L'école");
        validerIdentifiant(idEleve, "L'élève");
        validerIdentifiant(idAnnee, "L'année scolaire");
        return factureDAO.lignesImpayees(idEcole, idEleve, idAnnee);
    }

    public void lignesImpayeesAsync(String idEcole, String idEleve, String idAnnee,
                                    Consumer<List<LigneFacture>> onSucces,
                                    Consumer<Throwable> onErreur) {
        long jeton = nouvelleRequete();
        executer(() -> lignesImpayees(idEcole, idEleve, idAnnee),
                resultat -> { if (estRequeteActuelle(jeton)) onSucces.accept(resultat); },
                erreur -> { if (estRequeteActuelle(jeton)) onErreur.accept(erreur); });
    }

    public List<TypeFrais> listerTypesFrais(String idEcole) {
        validerIdentifiant(idEcole, "L'école");
        return typeFraisDAO.findByEcole(idEcole);
    }

    public void listerTypesFraisAsync(String idEcole,
                                      Consumer<List<TypeFrais>> onSucces,
                                      Consumer<Throwable> onErreur) {
        executer(() -> listerTypesFrais(idEcole), onSucces, onErreur);
    }

    // ==========================================
    // VALIDATION
    // ==========================================

    private void validerCommande(EmettreFactureCommande c) {
        if (c == null) throw new ErreurMetier("La commande est obligatoire.");
        validerIdentifiant(c.idEcole(), "L'école");
        validerIdentifiant(c.idEleve(), "L'élève");
        validerIdentifiant(c.idAnnee(), "L'année scolaire");

        if (c.lignes() == null || c.lignes().isEmpty()) {
            throw new ErreurMetier("Une facture doit contenir au moins une ligne.");
        }

        for (LigneFactureCommande l : c.lignes()) {
            validerIdentifiant(l.idTypeFrais(), "Le type de frais");

            if (l.libelle() == null || l.libelle().isBlank()) {
                throw new ErreurMetier("Chaque ligne doit porter un libellé.");
            }
            if (l.montant() == null || l.montant().signum() < 0) {
                throw new ErreurMetier("Montant invalide sur la ligne « " + l.libelle() + " ».");
            }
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