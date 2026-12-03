package org.erpklassup.erpklassup.service.Academique;

import org.erpklassup.erpklassup.Database;
import org.erpklassup.erpklassup.dao.Academique.*;
import org.erpklassup.erpklassup.models.Academique.*;
import org.erpklassup.erpklassup.service.ServiceAsyncBase;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Service transactionnel pour l'inscription complète d'un élève.
 *
 * Fait les 4 INSERT (Eleve, Parent, ParentEleve, Inscription) dans UNE SEULE transaction.
 * Ne touche PAS à la facturation : c'est le rôle du module Finance.
 */
public class InscriptionTransactionService extends ServiceAsyncBase {

    private final EleveDAO eleveDAO;
    private final ParentDAO parentDAO;
    private final ParentEleveDAO parentEleveDAO;
    private final InscriptionDAO inscriptionDAO;

    public InscriptionTransactionService() {
        this(new EleveDAO(), new ParentDAO(), new ParentEleveDAO(), new InscriptionDAO());
    }

    public InscriptionTransactionService(EleveDAO eleveDAO, ParentDAO parentDAO,
                                         ParentEleveDAO parentEleveDAO, InscriptionDAO inscriptionDAO) {
        this.eleveDAO = eleveDAO;
        this.parentDAO = parentDAO;
        this.parentEleveDAO = parentEleveDAO;
        this.inscriptionDAO = inscriptionDAO;
    }

    /**
     * Version SYNCHRONE (appelée depuis un thread background).
     */
    public void inscrire(Eleve eleve, Parent parent, ParentEleve lien, Inscription inscription) {
        valider(eleve, parent, lien, inscription);

        // Préparer les IDs
        if (eleve.getIdEleve() == null) eleve.setIdEleve(UUID.randomUUID().toString());
        if (parent.getIdParent() == null) parent.setIdParent(UUID.randomUUID().toString());
        if (lien.getIdParentEleve() == null) lien.setIdParentEleve(UUID.randomUUID().toString());
        if (inscription.getIdInscription() == null) inscription.setIdInscription(UUID.randomUUID().toString());

        // Coordonner les IDs
        lien.setIdEleve(eleve.getIdEleve());
        lien.setIdParent(parent.getIdParent());
        lien.setIdEcole(eleve.getIdEcole());
        inscription.setIdEleve(eleve.getIdEleve());
        inscription.setIdEcole(eleve.getIdEcole());

        // Transaction
        Connection conn = null;
        try {
            conn = Database.getConnexion();
            conn.setAutoCommit(false);

            if (!eleveDAO.create(eleve, conn))
                throw new SQLException("Échec création élève.");
            if (!parentDAO.create(parent, conn))
                throw new SQLException("Échec création parent.");
            if (!parentEleveDAO.create(lien, conn))
                throw new SQLException("Échec création lien parent-élève.");
            if (!inscriptionDAO.create(inscription, conn))
                throw new SQLException("Échec création inscription.");

            conn.commit();
            System.out.println("✅ Inscription complète : " + eleve.getNomComplet());

        } catch (SQLException ex) {
            if (conn != null) {
                try {
                    conn.rollback();
                    System.err.println("↩️ Rollback inscription : " + ex.getMessage());
                } catch (SQLException rb) {
                    System.err.println("❌ Erreur rollback : " + rb.getMessage());
                }
            }
            throw new RuntimeException("Impossible d'inscrire l'élève : " + ex.getMessage(), ex);
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {}
            }
        }
    }

    public void inscrireAsync(Eleve eleve, Parent parent, ParentEleve lien, Inscription inscription,
                              Runnable onSucces, Consumer<Throwable> onErreur) {
        executerSansRetour(() -> inscrire(eleve, parent, lien, inscription), onSucces, onErreur);
    }

    private void valider(Eleve e, Parent p, ParentEleve l, Inscription i) {
        if (e == null || p == null || l == null || i == null)
            throw new IllegalArgumentException("Tous les objets sont obligatoires.");
        if (e.getIdEcole() == null || e.getIdEcole().isBlank())
            throw new IllegalArgumentException("L'école est obligatoire.");
        if (e.getMatricule() == null || e.getMatricule().isBlank())
            throw new IllegalArgumentException("Le matricule est obligatoire.");
        if (e.getNom() == null || e.getNom().isBlank())
            throw new IllegalArgumentException("Le nom est obligatoire.");
        if (p.getNom() == null || p.getNom().isBlank())
            throw new IllegalArgumentException("Le nom du tuteur est obligatoire.");
        if (p.getTelephone() == null || p.getTelephone().isBlank())
            throw new IllegalArgumentException("Le téléphone du tuteur est obligatoire.");
        if (i.getIdClasse() == null || i.getIdClasse().isBlank())
            throw new IllegalArgumentException("La classe est obligatoire.");
        if (i.getIdAnnee() == null || i.getIdAnnee().isBlank())
            throw new IllegalArgumentException("L'année scolaire est obligatoire.");
    }

    /**
     * Mode UPSERT : si l'ID de l'inscription existe déjà, fait UPDATE.
     * Sinon, fait INSERT complet (comme inscrire()).
     */
    public void inscrireOuMettreAJour(Eleve eleve, Parent parent, ParentEleve lien, Inscription inscription) {
        valider(eleve, parent, lien, inscription);

        boolean miseAJour = inscription.getIdInscription() != null
                && inscriptionDAO.findById(inscription.getIdEcole(), inscription.getIdInscription()).isPresent();

        if (miseAJour) {
            // === UPDATE ===
            Connection conn = null;
            try {
                conn = Database.getConnexion();
                conn.setAutoCommit(false);

                if (!eleveDAO.update(eleve))
                    throw new SQLException("Échec mise à jour élève.");
                if (!parentDAO.update(parent))
                    throw new SQLException("Échec mise à jour parent.");
                if (!inscriptionDAO.update(inscription))
                    throw new SQLException("Échec mise à jour inscription.");
                if (lien.getIdParentEleve() != null) {
                    parentEleveDAO.update(lien);
                }

                conn.commit();
                System.out.println("✅ Brouillon mis à jour : " + eleve.getNomComplet());

            } catch (SQLException ex) {
                if (conn != null) {
                    try { conn.rollback(); } catch (SQLException ignored) {}
                }
                throw new RuntimeException("Impossible de mettre à jour le brouillon : " + ex.getMessage(), ex);
            } finally {
                if (conn != null) {
                    try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ignored) {}
                }
            }
        } else {
            // === INSERT ===
            inscrire(eleve, parent, lien, inscription);
        }
    }

    public void inscrireOuMettreAJourAsync(Eleve eleve, Parent parent, ParentEleve lien, Inscription inscription,
                                           Runnable onSucces, Consumer<Throwable> onErreur) {
        executerSansRetour(
                () -> inscrireOuMettreAJour(eleve, parent, lien, inscription),
                onSucces, onErreur
        );
    }
}