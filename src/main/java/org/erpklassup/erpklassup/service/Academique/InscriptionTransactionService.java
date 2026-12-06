package org.erpklassup.erpklassup.service.Academique;

import org.erpklassup.erpklassup.Database;
import org.erpklassup.erpklassup.dao.Academique.EleveDAO;
import org.erpklassup.erpklassup.dao.Academique.InscriptionDAO;
import org.erpklassup.erpklassup.dao.Academique.ParentDAO;
import org.erpklassup.erpklassup.dao.Academique.ParentEleveDAO;
import org.erpklassup.erpklassup.dao.Academique.SanteEleveDAO;
import org.erpklassup.erpklassup.models.Academique.*;
import org.erpklassup.erpklassup.service.RBAC.ServiceAsyncBase;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Enregistrement transactionnel d'un dossier d'inscription : élève, santé, responsables,
 * liens élève-parent et inscription, en une seule transaction (tout ou rien).
 * <p>
 * Contrat sur les identifiants : un identifiant n'est jamais posé par l'appelant pour une nouvelle
 * entité. Il est {@code null} tant que l'entité n'existe pas en base ; le service l'attribue au
 * premier enregistrement. Les DAO incrémentent eux-mêmes la version lors d'un UPDATE : le service
 * ne la modifie pas. Si la transaction échoue, les identifiants posés sont restaurés pour que
 * l'assistant puisse réessayer sans état corrompu.
 */
public class InscriptionTransactionService extends ServiceAsyncBase {

    /** Valeur de l'ENUM Inscription.statut utilisée pour un dossier enregistré en brouillon. */
    public static final String STATUT_BROUILLON = "PRE_INSCRIT";
    public static final String STATUT_INSCRIT = "INSCRIT";
    public static final String STATUT_DOSSIER_INCOMPLET = "DOSSIER_INCOMPLET";

    private static final Logger LOG = Logger.getLogger(InscriptionTransactionService.class.getName());
    private static final String MSG_CONFLIT = "le dossier a été modifié ou supprimé par un autre utilisateur.";

    /**
     * Situation d'un responsable vis-à-vis de la base.
     * <ul>
     *   <li>{@code LIEN_INCHANGE} : parent et lien déjà en base, rien à écrire ;</li>
     *   <li>{@code PARENT_EXISTANT} : parent trouvé en base et non modifié ; seul le lien est écrit ;</li>
     *   <li>{@code PARENT_SAISI} : parent créé ou modifié dans l'assistant ; il est écrit avec son lien.</li>
     * </ul>
     */
    public enum OrigineResponsable { LIEN_INCHANGE, PARENT_EXISTANT, PARENT_SAISI }

    public record Responsable(OrigineResponsable origine, Parent parent, ParentEleve lien) {
        public Responsable {
            Objects.requireNonNull(origine, "L'origine du responsable est obligatoire.");
            Objects.requireNonNull(parent, "Le parent est obligatoire.");
            Objects.requireNonNull(lien, "Le lien parent-élève est obligatoire.");
        }
    }

    public record DemandeInscription(Eleve eleve,
                                     boolean mettreAJourEleve,
                                     List<Responsable> responsables,
                                     Inscription inscription,
                                     boolean responsablePlusTard,
                                     List<String> piecesManquantes,
                                     SanteEleve santeEleve) {
        public DemandeInscription {
            responsables = responsables == null ? List.of() : List.copyOf(responsables);
            piecesManquantes = piecesManquantes == null ? List.of() : List.copyOf(piecesManquantes);
        }

        public DemandeInscription(Eleve eleve, boolean mettreAJourEleve,
                                  List<Responsable> responsables, Inscription inscription, SanteEleve santeEleve) {
            this(eleve, mettreAJourEleve, responsables, inscription, false, List.of(), santeEleve);
        }
    }

    public record ResultatInscription(String idEleve, String idInscription, String statut, List<String> avertissements) {}

    @FunctionalInterface
    private interface TravailSql { void executer(Connection conn) throws SQLException; }

    private final EleveDAO eleveDAO;
    private final ParentDAO parentDAO;
    private final ParentEleveDAO parentEleveDAO;
    private final InscriptionDAO inscriptionDAO;
    private final SanteEleveDAO santeEleveDAO;

    public InscriptionTransactionService() {
        this(new EleveDAO(), new ParentDAO(), new ParentEleveDAO(), new InscriptionDAO(), new SanteEleveDAO());
    }

    public InscriptionTransactionService(EleveDAO eleveDAO, ParentDAO parentDAO,
                                         ParentEleveDAO parentEleveDAO, InscriptionDAO inscriptionDAO,
                                         SanteEleveDAO santeEleveDAO) {
        this.eleveDAO = eleveDAO;
        this.parentDAO = parentDAO;
        this.parentEleveDAO = parentEleveDAO;
        this.inscriptionDAO = inscriptionDAO;
        this.santeEleveDAO = santeEleveDAO;
    }

    // ============================================================
    // API PUBLIQUE
    // ============================================================

    /** À appeler depuis un thread d'arrière-plan. */
    public ResultatInscription sauvegarderBrouillon(DemandeInscription demande) { return traiter(demande, true); }

    /** À appeler depuis un thread d'arrière-plan. */
    public ResultatInscription confirmer(DemandeInscription demande) { return traiter(demande, false); }

    public void sauvegarderBrouillonAsync(DemandeInscription demande,
                                          Consumer<ResultatInscription> onSucces,
                                          Consumer<Throwable> onErreur) {
        executer(() -> sauvegarderBrouillon(demande), onSucces, onErreur);
    }

    public void confirmerAsync(DemandeInscription demande,
                               Consumer<ResultatInscription> onSucces,
                               Consumer<Throwable> onErreur) {
        executer(() -> confirmer(demande), onSucces, onErreur);
    }

    // ============================================================
    // ORCHESTRATION
    // ============================================================

    private ResultatInscription traiter(DemandeInscription demande, boolean brouillon) {
        if (demande == null || demande.eleve() == null) {
            throw new IllegalArgumentException("Le dossier de l'élève est obligatoire.");
        }

        normaliser(demande);

        List<String> avertissements = new ArrayList<>();
        if (brouillon) validerBrouillon(demande);
        else validerConfirmation(demande, avertissements);

        controlerUnicites(demande);

        final Eleve eleve = demande.eleve();
        final Inscription inscription = inscriptionPersistable(demande.inscription()) ? demande.inscription() : null;
        final boolean dossierComplet = !brouillon && avertissements.isEmpty();
        final String statut = brouillon ? STATUT_BROUILLON : (dossierComplet ? STATUT_INSCRIT : STATUT_DOSSIER_INCOMPLET);

        if (inscription != null) {
            inscription.setPiecesManquantes(demande.piecesManquantes().isEmpty()
                    ? null : String.join(", ", demande.piecesManquantes()));
        }

        final Restaurations restaurations = new Restaurations();
        try {
            executerEnTransaction(conn -> {
                persisterEleve(demande, conn, restaurations);
                persisterSante(demande, conn, restaurations);
                persisterResponsables(demande, conn, restaurations);
                if (inscription != null) {
                    persisterInscription(inscription, eleve, statut, dossierComplet, conn, restaurations);
                }
            });
        } catch (RuntimeException e) {
            restaurations.restaurer();
            throw e;
        }

        return new ResultatInscription(
                eleve.getIdEleve(),
                inscription != null ? inscription.getIdInscription() : null,
                inscription != null || brouillon ? statut : null,
                List.copyOf(avertissements));
    }

    // ============================================================
    // TRANSACTION
    // ============================================================

    private void executerEnTransaction(TravailSql travail) {
        try (Connection conn = Database.getConnexion()) {
            boolean autoCommitInitial = conn.getAutoCommit();
            conn.setAutoCommit(false);
            boolean terminee = false; // commit ou rollback réussi
            try {
                travail.executer(conn);
                conn.commit();
                terminee = true;
            } catch (SQLException | RuntimeException e) {
                terminee = annuler(conn, e);
                throw e;
            } finally {
                // Ne jamais repasser en auto-commit avant commit/rollback : cela validerait
                // silencieusement une transaction en cours (spécification JDBC).
                if (terminee) reinitialiserAutoCommit(conn, autoCommitInitial);
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalStateException(
                    "Enregistrement refusé par la base : " + e.getMessage()
                            + " (matricule, numéro d'inscription, lien en double ou contrainte non respectée).", e);
        } catch (SQLException e) {
            throw new IllegalStateException("Impossible d'enregistrer le dossier : " + e.getMessage(), e);
        }
    }

    private boolean annuler(Connection conn, Exception cause) {
        try {
            conn.rollback();
            LOG.log(Level.WARNING, "Rollback du dossier d''inscription : {0}", cause.getMessage());
            return true;
        } catch (SQLException rb) {
            LOG.log(Level.SEVERE, "Échec du rollback de l'inscription", rb);
            return false;
        }
    }

    private void reinitialiserAutoCommit(Connection conn, boolean valeur) {
        try {
            conn.setAutoCommit(valeur);
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Impossible de rétablir l'auto-commit", e);
        }
    }

    // ============================================================
    // PERSISTANCE (appelée dans la transaction)
    // ============================================================

    private void persisterEleve(DemandeInscription demande, Connection conn, Restaurations restaurations) throws SQLException {
        final Eleve e = demande.eleve();
        if (estVide(e.getIdEleve())) {
            e.setIdEleve(UUID.randomUUID().toString());
            restaurations.ajouter(() -> e.setIdEleve(null));
            exiger(eleveDAO.create(e, conn), "Échec de la création de l'élève.");
            e.setVersion(1L);
        } else if (demande.mettreAJourEleve()) {
            final Long avant = e.getVersion();
            if (avant != null) restaurations.ajouter(() -> e.setVersion(avant));
            // EleveDAO.update incrémente déjà la version de l'objet.
            exiger(eleveDAO.update(e, conn), "Échec de la mise à jour de l'élève : " + MSG_CONFLIT);
        }
    }

    private void persisterSante(DemandeInscription demande, Connection conn, Restaurations restaurations) throws SQLException {
        final SanteEleve sante = demande.santeEleve();
        if (sante == null) return;

        sante.setGroupeSanguin(nettoyer(sante.getGroupeSanguin()));
        sante.setAllergies(nettoyer(sante.getAllergies()));
        sante.setMaladiesChroniques(nettoyer(sante.getMaladiesChroniques()));
        sante.setUrgenceNom(nettoyer(sante.getUrgenceNom()));
        sante.setUrgenceTelephone(nettoyer(sante.getUrgenceTelephone()));

        // Formulaire vide : on n'écrit rien (et on n'écrase pas un dossier santé existant).
        if (estVide(sante.getGroupeSanguin()) && estVide(sante.getAllergies())
                && estVide(sante.getMaladiesChroniques()) && estVide(sante.getUrgenceNom())
                && estVide(sante.getUrgenceTelephone())) {
            return;
        }

        final Eleve eleve = demande.eleve();
        sante.setIdEcole(eleve.getIdEcole());
        sante.setIdEleve(eleve.getIdEleve());

        Optional<SanteEleve> existante = santeEleveDAO.findByEleve(eleve.getIdEcole(), eleve.getIdEleve(), conn);
        final String idAvant = sante.getIdSante();
        restaurations.ajouter(() -> sante.setIdSante(idAvant));
        if (existante.isPresent()) {
            sante.setIdSante(existante.get().getIdSante());
            exiger(santeEleveDAO.update(sante, conn), "Échec de la mise à jour du dossier santé.");
        } else {
            sante.setIdSante(UUID.randomUUID().toString());
            exiger(santeEleveDAO.create(sante, conn), "Échec de la création du dossier santé.");
            sante.setVersion(1L);
        }
    }

    private void persisterResponsables(DemandeInscription demande, Connection conn, Restaurations restaurations) throws SQLException {
        final Eleve eleve = demande.eleve();

        // Les liens qui retirent un rôle (principal, payeur) passent avant ceux qui le prennent :
        // les index d'unicité (un seul principal / payeur actif par élève) restent respectés.
        List<Responsable> ordre = new ArrayList<>(demande.responsables());
        ordre.sort(Comparator.comparing(r -> r.lien().isEstContactPrincipal() || r.lien().isEstResponsableFinancier()));

        for (Responsable r : ordre) {
            if (r.origine() == OrigineResponsable.LIEN_INCHANGE) continue;

            final Parent parent = r.parent();
            if (r.origine() == OrigineResponsable.PARENT_SAISI) {
                persisterParent(parent, conn, restaurations);
            } else if (estVide(parent.getIdParent())) {
                throw new IllegalArgumentException("Un parent existant doit avoir un identifiant.");
            }

            final ParentEleve lien = r.lien();
            lien.setIdEleve(eleve.getIdEleve());
            lien.setIdParent(parent.getIdParent());
            lien.setIdEcole(eleve.getIdEcole());

            if (estVide(lien.getIdParentEleve())) {
                lien.setIdParentEleve(UUID.randomUUID().toString());
                restaurations.ajouter(() -> lien.setIdParentEleve(null));
                exiger(parentEleveDAO.create(lien, conn), "Échec de la création du lien parent-élève.");
                lien.setVersion(1L);
            } else {
                final Long avant = lien.getVersion();
                if (avant != null) restaurations.ajouter(() -> lien.setVersion(avant));
                exiger(parentEleveDAO.update(lien, conn), "Échec de la mise à jour du lien parent-élève : " + MSG_CONFLIT);
            }
        }
    }

    private void persisterParent(Parent parent, Connection conn, Restaurations restaurations) throws SQLException {
        if (estVide(parent.getIdParent())) {
            parent.setIdParent(UUID.randomUUID().toString());
            restaurations.ajouter(() -> parent.setIdParent(null));
            exiger(parentDAO.create(parent, conn), "Échec de la création du parent.");
            parent.setVersion(1L);
        } else {
            final Long avant = parent.getVersion();
            if (avant != null) restaurations.ajouter(() -> parent.setVersion(avant));
            // ParentDAO.update incrémente déjà la version de l'objet.
            exiger(parentDAO.update(parent, conn), "Échec de la mise à jour du parent : " + MSG_CONFLIT);
        }
    }

    private void persisterInscription(Inscription ins, Eleve eleve, String statut, boolean dossierComplet,
                                      Connection conn, Restaurations restaurations) throws SQLException {
        ins.setIdEleve(eleve.getIdEleve());
        ins.setIdEcole(eleve.getIdEcole());
        ins.setStatut(statut);
        ins.setEstDossierComplet(dossierComplet);

        if (estVide(ins.getIdInscription())) {
            ins.setIdInscription(UUID.randomUUID().toString());
            restaurations.ajouter(() -> ins.setIdInscription(null));
            exiger(inscriptionDAO.create(ins, conn), "Échec de la création de l'inscription.");
            ins.setVersion(1L);
        } else {
            final Long avant = ins.getVersion();
            if (avant != null) restaurations.ajouter(() -> ins.setVersion(avant));
            // InscriptionDAO.update incrémente déjà la version de l'objet.
            exiger(inscriptionDAO.update(ins, conn), "Échec de la mise à jour de l'inscription : " + MSG_CONFLIT);
        }
    }

    // ============================================================
    // NORMALISATION
    // ============================================================

    private void normaliser(DemandeInscription demande) {
        Eleve e = demande.eleve();
        e.setMatricule(nettoyer(e.getMatricule()));
        e.setNom(nettoyer(e.getNom()));
        e.setPrenom(nettoyer(e.getPrenom()));
        e.setSexe(nettoyer(e.getSexe()));
        e.setLieuNaissance(nettoyer(e.getLieuNaissance()));
        e.setNationalite(nettoyer(e.getNationalite()) == null ? "Camerounaise" : nettoyer(e.getNationalite()));

        for (Responsable r : demande.responsables()) {
            if (r.origine() != OrigineResponsable.PARENT_SAISI) continue;
            Parent p = r.parent();
            p.setNom(nettoyer(p.getNom()));
            p.setPrenom(nettoyer(p.getPrenom()));
            p.setTelephone(nettoyer(p.getTelephone()));
            p.setWhatsapp(nettoyer(p.getWhatsapp()));
            p.setTelephoneNormalise(normaliserTelephone(p.getTelephone()));
            if (estVide(p.getIdEcole())) p.setIdEcole(e.getIdEcole());
            if (estVide(p.getIdParent())) p.setEstActif(true);
        }

        // Nouvel élève sans contact principal : le premier responsable le devient, sinon la liste
        // des élèves (qui lit le contact principal) n'afficherait aucun tuteur.
        if (estVide(e.getIdEleve()) && !demande.responsables().isEmpty()
                && demande.responsables().stream().noneMatch(r -> r.lien().isEstContactPrincipal())) {
            demande.responsables().get(0).lien().setEstContactPrincipal(true);
        }
    }

    /**
     * Normalise un numéro au format +237XXXXXXXXX (9 chiffres, préfixe 6 ou 2).
     * Les numéros internationaux hors Cameroun (8 à 15 chiffres) sont conservés avec leur indicatif.
     *
     * @return le numéro normalisé, ou {@code null} s'il est vide ou invalide
     */
    public static String normaliserTelephone(String brut) {
        if (brut == null) return null;
        String s = brut.replaceAll("[\\s.\\-()]", "");
        if (s.isEmpty()) return null;

        boolean international = s.startsWith("+") || s.startsWith("00");
        if (s.startsWith("+")) s = s.substring(1);
        else if (s.startsWith("00")) s = s.substring(2);
        if (!s.matches("\\d+")) return null;

        if (international && !s.startsWith("237")) {
            return s.length() >= 8 && s.length() <= 15 ? "+" + s : null;
        }
        if (s.startsWith("237") && s.length() == 12) s = s.substring(3);
        return s.matches("[62]\\d{8}") ? "+237" + s : null;
    }

    // ============================================================
    // VALIDATION
    // ============================================================

    /** Minimum pour enregistrer un brouillon : de quoi identifier le dossier (Eleve.sexe est NOT NULL en base). */
    private void validerBrouillon(DemandeInscription demande) {
        Eleve e = demande.eleve();
        exigerTexte(e.getIdEcole(), "L'école est obligatoire.");
        exigerTexte(e.getMatricule(), "Le matricule est obligatoire.");
        exigerTexte(e.getNom(), "Le nom de l'élève est obligatoire.");
        exigerTexte(e.getPrenom(), "Le prénom de l'élève est obligatoire.");
        exigerTexte(e.getSexe(), "Le sexe de l'élève est obligatoire.");

        for (Responsable r : demande.responsables()) {
            if (r.origine() == OrigineResponsable.PARENT_SAISI) {
                exigerTexte(r.parent().getNom(), "Le nom du responsable est obligatoire.");
            }
            exigerTexte(r.lien().getLienParente(), "Le lien de parenté est obligatoire pour chaque responsable.");
        }
        verifierRolesUniques(demande.responsables());
    }

    /**
     * Confirmation : identité complète, classe renseignée (contrainte chk_insc_classe_si_inscrit),
     * au moins un responsable joignable. L'absence de responsable légal ou de contact d'urgence ne
     * bloque pas : elle produit un avertissement et le statut {@value #STATUT_DOSSIER_INCOMPLET}.
     */
    private void validerConfirmation(DemandeInscription demande, List<String> avertissements) {
        validerBrouillon(demande);

        Eleve e = demande.eleve();
        exigerTexte(e.getLieuNaissance(), "Le lieu de naissance est obligatoire.");
        if (e.getDateNaissance() == null) {
            throw new IllegalArgumentException("La date de naissance est obligatoire.");
        }
        if (e.getDateNaissance().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La date de naissance ne peut pas être dans le futur.");
        }

        Inscription ins = demande.inscription();
        if (ins != null) {
            exigerTexte(ins.getIdAnnee(), "L'année scolaire est obligatoire.");
            exigerTexte(ins.getIdNiveauDemande(), "Le niveau demandé est obligatoire.");
            exigerTexte(ins.getIdClasse(), "La classe est obligatoire pour confirmer l'inscription.");
        }

        boolean joignable = false;
        boolean legal = false;
        boolean urgence = false;
        for (Responsable r : demande.responsables()) {
            Parent p = r.parent();
            if (r.origine() == OrigineResponsable.PARENT_SAISI) {
                // Le prénom n'est exigé que pour un nouveau parent (il est facultatif en base).
                if (estVide(p.getIdParent())) {
                    exigerTexte(p.getPrenom(), "Le prénom du responsable est obligatoire.");
                }
                exigerTexte(p.getTelephone(), "Le téléphone du responsable est obligatoire.");
                if (p.getTelephoneNormalise() == null) {
                    throw new IllegalArgumentException(
                            "Le téléphone de " + p.getNom() + " est invalide (format attendu : 6XXXXXXXX).");
                }
                joignable = true;
            } else if (!estVide(p.getTelephone())) {
                joignable = true;
            }
            legal |= r.lien().isEstResponsableLegal();
            urgence |= r.lien().isEstContactUrgence();
        }

        if (!joignable && !demande.responsablePlusTard()) {
            throw new IllegalArgumentException(
                    "Renseignez au moins un responsable joignable (nom et téléphone), "
                            + "ou choisissez « Renseigner plus tard ».");
        }
        if (!legal) avertissements.add("Aucun responsable légal désigné.");
        if (!urgence) avertissements.add("Aucun contact d'urgence désigné.");
    }

    private void verifierRolesUniques(List<Responsable> responsables) {
        long principaux = responsables.stream().filter(r -> r.lien().isEstContactPrincipal()).count();
        long payeurs = responsables.stream().filter(r -> r.lien().isEstResponsableFinancier()).count();
        if (principaux > 1) throw new IllegalArgumentException("Un seul contact principal est autorisé par élève.");
        if (payeurs > 1) throw new IllegalArgumentException("Un seul payeur principal est autorisé par élève.");
    }

    /** Contrôles de lecture exécutés avant la transaction ; les index uniques de la base restent le filet final. */
    private void controlerUnicites(DemandeInscription demande) {
        Eleve e = demande.eleve();
        String idExclu = estVide(e.getIdEleve()) ? null : e.getIdEleve();
        if (eleveDAO.existeMatricule(e.getIdEcole(), e.getMatricule(), idExclu)) {
            throw new IllegalArgumentException("Ce matricule est déjà utilisé dans cette école.");
        }

        Inscription ins = demande.inscription();
        if (!inscriptionPersistable(ins)) return;

        if (idExclu != null) {
            inscriptionDAO.findActiveByEleveEtAnnee(e.getIdEcole(), e.getIdEleve(), ins.getIdAnnee())
                    .ifPresent(existante -> {
                        if (!Objects.equals(existante.getIdInscription(), ins.getIdInscription())) {
                            throw new IllegalStateException("Cet élève a déjà une inscription pour cette année scolaire.");
                        }
                    });
        }
        if (estVide(ins.getIdInscription()) && estVide(ins.getNumeroInscription())) {
            ins.setNumeroInscription(genererNumeroInscription(e.getIdEcole()));
        }
    }

    private boolean inscriptionPersistable(Inscription ins) {
        return ins != null && !estVide(ins.getIdAnnee()) && !estVide(ins.getIdNiveauDemande());
    }

    private String genererNumeroInscription(String idEcole) {
        int annee = LocalDate.now().getYear();
        for (int tentative = 0; tentative < 5; tentative++) {
            String numero = "INS-" + annee + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            if (!inscriptionDAO.numeroInscriptionExiste(idEcole, numero, null)) return numero;
        }
        throw new IllegalStateException("Impossible de générer un numéro d'inscription unique.");
    }

    // ============================================================
    // OUTILS
    // ============================================================

    private static void exiger(boolean ok, String message) throws SQLException {
        if (!ok) throw new SQLException(message);
    }

    private static void exigerTexte(String valeur, String message) {
        if (estVide(valeur)) throw new IllegalArgumentException(message);
    }

    private static boolean estVide(String valeur) {
        return valeur == null || valeur.isBlank();
    }

    private static String nettoyer(String valeur) {
        if (valeur == null) return null;
        String s = valeur.trim();
        return s.isEmpty() ? null : s;
    }

    /** Annule, en ordre inverse, les identifiants et versions posés pendant une transaction échouée. */
    private static final class Restaurations {
        private final Deque<Runnable> actions = new ArrayDeque<>();

        void ajouter(Runnable action) {
            actions.push(action);
        }

        void restaurer() {
            while (!actions.isEmpty()) {
                try {
                    actions.pop().run();
                } catch (RuntimeException ignore) {
                    // la restauration ne doit jamais masquer l'erreur d'origine
                }
            }
        }
    }
}