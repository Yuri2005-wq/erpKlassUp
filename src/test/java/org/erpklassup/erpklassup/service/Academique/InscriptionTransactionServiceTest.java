package org.erpklassup.erpklassup.service.Academique;

import org.erpklassup.erpklassup.Database;
import org.erpklassup.erpklassup.dao.Academique.ParentDAO;
import org.erpklassup.erpklassup.models.Academique.*;
import org.junit.jupiter.api.*;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class InscriptionTransactionServiceTest {

    private static InscriptionTransactionService service;
    private static final String ID_ECOLE = "ECO_TEST";
    private static final String ID_ANNEE = "AN2026";
    private static final String ID_NIVEAU = "NIV01";
    private static final String ID_CLASSE = "CL01";

    @BeforeAll
    static void setupReferentiels() throws SQLException {
        service = new InscriptionTransactionService();
        nettoyerBase();
        creerReferentiels();
    }

    @BeforeEach
    void cleanAvantChaqueTest() throws SQLException {
        // Supprime uniquement les données "métier", pas les référentiels
        try (Connection c = Database.getConnexion();
             var st = c.createStatement()) {
            st.execute("DELETE FROM ParentEleve WHERE idEcole = '" + ID_ECOLE + "'");
            st.execute("DELETE FROM Parent WHERE idEcole = '" + ID_ECOLE + "'");
            st.execute("DELETE FROM Inscription WHERE idEcole = '" + ID_ECOLE + "'");
            st.execute("DELETE FROM Eleve WHERE idEcole = '" + ID_ECOLE + "'");
        }
    }

    @AfterAll
    static void cleanApresTout() throws SQLException {
        nettoyerBase();
        supprimerReferentiels();
    }

    private static void nettoyerBase() throws SQLException {
        try (Connection c = Database.getConnexion();
             var st = c.createStatement()) {
            st.execute("DELETE FROM ParentEleve WHERE idEcole = '" + ID_ECOLE + "'");
            st.execute("DELETE FROM Parent WHERE idEcole = '" + ID_ECOLE + "'");
            st.execute("DELETE FROM Inscription WHERE idEcole = '" + ID_ECOLE + "'");
            st.execute("DELETE FROM Eleve WHERE idEcole = '" + ID_ECOLE + "'");
        }
    }

    /** Insère l'école, l'année, le niveau et la classe pour satisfaire les FK. */
    /** Insère l'école, l'année, le niveau et la classe pour satisfaire les FK. */
    private static void creerReferentiels() throws SQLException {
        try (Connection c = Database.getConnexion()) {
            // École
            try (PreparedStatement ps = c.prepareStatement("""
            INSERT INTO Ecole (idEcole, codeEcole, nomEcole, sousSysteme, is_active)
            VALUES (?, ?, ?, 'FRANCOPHONE', 1)
            """)) {
                ps.setString(1, ID_ECOLE);
                ps.setString(2, ID_ECOLE);
                ps.setString(3, "École de test");
                ps.executeUpdate();
            }

            // Année
            try (PreparedStatement ps = c.prepareStatement("""
            INSERT INTO AnneeScolaire (idAnnee, idEcole, libelle, dateDebut, dateFin, estCourante, statut)
            VALUES (?, ?, '2026-2027', '2026-09-01', '2027-07-31', 0, 'PREPARATION')
            """)) {
                ps.setString(1, ID_ANNEE);
                ps.setString(2, ID_ECOLE);
                ps.executeUpdate();
            }

            // Niveau
            try (PreparedStatement ps = c.prepareStatement("""
            INSERT INTO Niveau (idNiveau, idEcole, nomNiveau, systeme, cycle, ordre)
            VALUES (?, ?, '6ème', 'FRANCOPHONE', 'PREMIER_CYCLE', 1)
            """)) {
                ps.setString(1, ID_NIVEAU);
                ps.setString(2, ID_ECOLE);
                ps.executeUpdate();
            }

            // Classe — codeClasse est obligatoire
            try (PreparedStatement ps = c.prepareStatement("""
            INSERT INTO Classe (idClasse, idEcole, idAnnee, idNiveau, codeClasse, nomClasse, capacite, vacation)
            VALUES (?, ?, ?, ?, ?, '6ème A', 50, 'MATIN')
            """)) {
                ps.setString(1, ID_CLASSE);
                ps.setString(2, ID_ECOLE);
                ps.setString(3, ID_ANNEE);
                ps.setString(4, ID_NIVEAU);
                ps.setString(5, "CL01");
                ps.executeUpdate();
            }
        }
    }

    private static void supprimerReferentiels() throws SQLException {
        try (Connection c = Database.getConnexion();
             var st = c.createStatement()) {
            st.execute("DELETE FROM Classe WHERE idClasse = '" + ID_CLASSE + "'");
            st.execute("DELETE FROM Niveau WHERE idNiveau = '" + ID_NIVEAU + "'");
            st.execute("DELETE FROM AnneeScolaire WHERE idAnnee = '" + ID_ANNEE + "'");
            st.execute("DELETE FROM Ecole WHERE idEcole = '" + ID_ECOLE + "'");
        }
    }

    /* ============================================================
       SCÉNARIO 1 : Nouvel élève + nouveau parent
       ============================================================ */
    @Test
    @Order(1)
    @DisplayName("Inscription d'un élève avec un parent nouveau")
    void test1_nouvelEleve_nouveauParent() {
        Eleve eleve = construireEleve("MAT-001", "NGONGANG", "Francelle", "Féminin");
        Parent parent = construireParent("NGONGANG", "Paul", "+237690000001");
        ParentEleve lien = construireLien("Père", true, true, true);
        Inscription ins = construireInscription();

        var demande = new InscriptionTransactionService.DemandeInscription(
                eleve, false,
                List.of(new InscriptionTransactionService.Responsable(
                        InscriptionTransactionService.OrigineResponsable.PARENT_SAISI,
                        parent, lien)),
                ins, false, List.of(), null
        );

        var resultat = service.confirmer(demande);

        assertNotNull(resultat.idEleve(), "L'élève doit être créé");
        assertNotNull(resultat.idInscription(), "L'inscription doit être créée");
        assertNotNull(parent.getIdParent(), "Le parent doit être créé");
        assertEquals("INSCRIT", resultat.statut());
    }

    /* ============================================================
       SCÉNARIO 2 : Même téléphone → réutilisation
       ============================================================ */
    @Test
    @Order(2)
    @DisplayName("2ᵉ élève, même téléphone → réutilise le parent")
    void test2_reutilisationParent_parTelephone() {
        // Premier élève
        service.confirmer(new InscriptionTransactionService.DemandeInscription(
                construireEleve("MAT-001-B", "NGONGANG", "Aîné", "Masculin"),
                false,
                List.of(new InscriptionTransactionService.Responsable(
                        InscriptionTransactionService.OrigineResponsable.PARENT_SAISI,
                        construireParent("NGONGANG", "Paul", "+237690000001"),
                        construireLien("Père", true, true, true))),
                construireInscription(), false, List.of(), null
        ));

        // Deuxième élève, même téléphone
        var resultat2 = service.confirmer(new InscriptionTransactionService.DemandeInscription(
                construireEleve("MAT-002", "NGONGANG", "Yannick", "Masculin"),
                false,
                List.of(new InscriptionTransactionService.Responsable(
                        InscriptionTransactionService.OrigineResponsable.PARENT_SAISI,
                        construireParent("NGONGANG", "Paul", "+237690000001"),
                        construireLien("Père", true, true, true))),
                construireInscription(), false, List.of(), null
        ));

        assertNotNull(resultat2.idEleve());

        long nbParents = new ParentDAO().findByEcole(ID_ECOLE).stream()
                .filter(p -> "+237690000001".equals(p.getTelephoneNormalise()))
                .count();

        assertEquals(1, nbParents,
                "Il ne doit exister qu'UN SEUL parent avec ce téléphone.");
    }

    /* ============================================================
       SCÉNARIO 3 : Même nom complet sans téléphone → réutilisation
       ============================================================ */
    @Test
    @Order(3)
    @DisplayName("Même nom complet, sans téléphone → réutilise le parent")
    void test3_reutilisationParent_parNomComplet() {
        // Premier parent (avec téléphone)
        service.confirmer(new InscriptionTransactionService.DemandeInscription(
                construireEleve("MAT-001-C", "NGONGANG", "Aîné", "Masculin"),
                false,
                List.of(new InscriptionTransactionService.Responsable(
                        InscriptionTransactionService.OrigineResponsable.PARENT_SAISI,
                        construireParent("NGONGANG", "Paul", "+237690000001"),
                        construireLien("Père", true, true, true))),
                construireInscription(), false, List.of(), null
        ));

        // Deuxième élève, même nom sans téléphone → responsablePlusTard = true
        var resultat3 = service.confirmer(new InscriptionTransactionService.DemandeInscription(
                construireEleve("MAT-003", "NGONGANG", "Yannick Jr", "Masculin"),
                false,
                List.of(new InscriptionTransactionService.Responsable(
                        InscriptionTransactionService.OrigineResponsable.PARENT_SAISI,
                        construireParent("NGONGANG", "Paul", null),
                        construireLien("Père", true, true, true))),
                construireInscription(),
                true, // responsablePlusTard
                List.of(), null
        ));

        assertNotNull(resultat3.idEleve());

        long nbPaul = new ParentDAO().findByEcole(ID_ECOLE).stream()
                .filter(p -> "NGONGANG".equalsIgnoreCase(p.getNom())
                        && "Paul".equalsIgnoreCase(p.getPrenom()))
                .count();

        assertEquals(1, nbPaul,
                "Il ne doit exister qu'UN SEUL parent NGONGANG Paul en base.");
    }

    /* ============================================================
       SCÉNARIO 4 : Deux parents distincts → 2 entrées
       ============================================================ */
    @Test
    @Order(4)
    @DisplayName("Parents avec nom ET téléphone différents → 2 entrées")
    void test4_deuxParentsDistincts() {
        // Premier parent
        service.confirmer(new InscriptionTransactionService.DemandeInscription(
                construireEleve("MAT-004-A", "TCHOUA", "Ariane", "Féminin"),
                false,
                List.of(new InscriptionTransactionService.Responsable(
                        InscriptionTransactionService.OrigineResponsable.PARENT_SAISI,
                        construireParent("TCHOUA", "Bertrand", "+237699999999"),
                        construireLien("Père", true, true, true))),
                construireInscription(), false, List.of(), null
        ));

        // Deuxième parent distinct
        service.confirmer(new InscriptionTransactionService.DemandeInscription(
                construireEleve("MAT-004-B", "TCHOUA", "Bertrand Jr", "Masculin"),
                false,
                List.of(new InscriptionTransactionService.Responsable(
                        InscriptionTransactionService.OrigineResponsable.PARENT_SAISI,
                        construireParent("TCHOUA", "Bertrand", "+237699999998"),
                        construireLien("Père", true, true, true))),
                construireInscription(), false, List.of(), null
        ));

        long nbBertrand = new ParentDAO().findByEcole(ID_ECOLE).stream()
                .filter(p -> "TCHOUA".equalsIgnoreCase(p.getNom())
                        && "Bertrand".equalsIgnoreCase(p.getPrenom()))
                .count();

        assertEquals(2, nbBertrand,
                "Deux parents distincts doivent exister (téléphones différents).");
    }

    /* ============================================================
       HELPERS
       ============================================================ */

    private static Eleve construireEleve(String matricule, String nom, String prenom, String sexe) {
        Eleve e = new Eleve();
        e.setIdEcole(ID_ECOLE);
        e.setMatricule(matricule);
        e.setNom(nom);
        e.setPrenom(prenom);
        e.setSexe(sexe);
        e.setDateNaissance(LocalDate.of(2008, 5, 12));
        e.setLieuNaissance("Yaoundé");
        e.setNationalite("Camerounaise");
        e.setStatusEleve("Actif");
        return e;
    }

    private static Parent construireParent(String nom, String prenom, String telephone) {
        Parent p = new Parent();
        p.setIdEcole(ID_ECOLE);
        p.setNom(nom);
        p.setPrenom(prenom);
        p.setTelephone(telephone);
        p.setTelephoneNormalise(InscriptionTransactionService.normaliserTelephone(telephone));
        p.setEstActif(true);
        return p;
    }

    private static ParentEleve construireLien(String lienParente,
                                              boolean principal, boolean legal, boolean financier) {
        ParentEleve l = new ParentEleve();
        l.setIdEcole(ID_ECOLE);
        l.setLienParente(lienParente);
        l.setEstContactPrincipal(principal);
        l.setEstResponsableLegal(legal);
        l.setEstResponsableFinancier(financier);
        l.setIdParentEleve(null);
        return l;
    }

    private static Inscription construireInscription() {
        Inscription i = new Inscription();
        i.setIdEcole(ID_ECOLE);
        i.setIdAnnee(ID_ANNEE);
        i.setIdNiveauDemande(ID_NIVEAU);
        i.setIdClasse(ID_CLASSE);
        i.setTypeInscription("NOUVELLE");
        i.setRegime("EXTERNE");
        i.setStatut("INSCRIT");
        i.setEstDossierComplet(true);
        return i;
    }
}