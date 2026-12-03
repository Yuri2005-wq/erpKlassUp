package org.erpklassup.erpklassup.controllers.actionPage.Academique;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;

import org.erpklassup.erpklassup.Database;
import org.erpklassup.erpklassup.dao.Academique.InscriptionDAO;
import org.erpklassup.erpklassup.dto.EleveLigne;
import org.erpklassup.erpklassup.dto.FiltreEleve;
import org.erpklassup.erpklassup.models.Academique.*;
import org.erpklassup.erpklassup.models.module2.Classe;
import org.erpklassup.erpklassup.service.AuditService;
import org.erpklassup.erpklassup.service.SessionManager;
import org.erpklassup.erpklassup.service.Academique.*;
import org.erpklassup.erpklassup.util.*;
import org.kordamp.ikonli.javafx.FontIcon;

import java.math.BigDecimal;
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.*;

import static org.erpklassup.erpklassup.util.ValidationUtil.*;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class WizardInscriptionController implements Initializable {

    /* ============================================================
       EN-TÊTE & INDICATEUR D'ÉTAPES (6 ÉTAPES)
       ============================================================ */
    @FXML private Label lblTitreWizard;
    @FXML private Label badgeModeInscription;
    @FXML private Label lblEtapeActuelle;
    @FXML private Label lblStatutBrouillon;

    @FXML private Circle circleEtape1, circleEtape2, circleEtape3, circleEtape4, circleEtape5, circleEtape6;
    @FXML private Label numEtape1, numEtape2, numEtape3, numEtape4, numEtape5, numEtape6;
    @FXML private Label labelEtape1, labelEtape2, labelEtape3, labelEtape4, labelEtape5, labelEtape6;
    @FXML private Region connecteur1, connecteur2, connecteur3, connecteur4, connecteur5;

    @FXML private StackPane contenuEtape;
    @FXML private ScrollPane scrollEtape1, scrollEtape2, scrollEtape3, scrollEtape4, scrollEtape5, scrollEtape6;

    /* ============================================================
       ÉTAPE 1 : IDENTIFICATION
       ============================================================ */
    @FXML private TextField txtRechercheEleve;
    @FXML private Button btnRechercherEleve;
    @FXML private VBox boxResultatsEleves;
    @FXML private Label lblNombreResultatsEleve;
    @FXML private ListView<EleveLigne> listResultatsEleves;

    @FXML private HBox bannerAlerteIdentification;
    @FXML private Label lblTitreAlerteIdentification;
    @FXML private Label lblMessageAlerteIdentification;
    @FXML private Button btnActionAlerteIdentification;

    @FXML private Button btnNouvelEleveStandard;
    @FXML private Button btnNouvelEleveTransfert;
    @FXML private Button btnClearSearch;
    @FXML private GridPane gridInfosTransfert;
    @FXML private TextField txtEcoleOrigine;
    @FXML private TextField txtNumeroExeat;
    @FXML private TextField txtMotifTransfert;

    /* ============================================================
       ÉTAPE 2 : PROFIL ÉLÈVE & SANTÉ
       ============================================================ */
    @FXML private HBox bannerModeRevueEleve;
    @FXML private Label lblAlerteChampsManquantsEleve;
    @FXML private Button btnToutEstAJourEleve;
    @FXML private Button btnModifierProfilEleve;

    @FXML private Label lblAgeCalcule;
    @FXML private TextField txtNom;
    @FXML private TextField txtPrenom;
    @FXML private ComboBox<String> comboSexe;
    @FXML private ComboBox<String> comboSousSysteme;
    @FXML private DatePicker dateNaissance;
    @FXML private TextField txtLieuNaissance;
    @FXML private TextField txtMatricule;
    @FXML private TextField txtNationalite;
    @FXML private TextField txtQuartier;
    @FXML private ComboBox<String> comboSituationFamiliale;
    @FXML private Button btnChoisirPhoto;

    @FXML private TextField txtNumActeNaissance;
    @FXML private TextField txtCentreEtatCivil;
    @FXML private DatePicker dateDelivranceActe;
    @FXML private CheckBox chkJugementSuppletif;
    @FXML private TextField txtJugementSuppletif;

    @FXML private CheckBox chkAlerteSante;
    @FXML private ComboBox<String> comboGroupeSanguin;
    @FXML private TextField txtUrgenceNom;
    @FXML private TextField txtUrgenceTel;
    @FXML private TextArea txtAllergies;
    @FXML private TextArea txtMaladiesChroniques;

    /* ============================================================
       ÉTAPE 3 : FAMILLE
       ============================================================ */
    @FXML private Button btnCopierFratrie;
    @FXML private Button btnResponsablePlusTard;
    @FXML private TextField txtRechercheParent;
    @FXML private Button btnNouveauParentRapide;
    @FXML private ListView<Parent> listResultatsParents;

    @FXML private VBox boxFormulaireResponsable;
    @FXML private Label lblTitreFormResponsable;
    @FXML private TextField txtNomParent;
    @FXML private TextField txtPrenomParent;
    @FXML private TextField txtTelephoneParent;
    @FXML private ComboBox<String> comboLienParente;
    @FXML private TextField txtWhatsAppParent;
    @FXML private ComboBox<String> comboStatutVieParent;
    @FXML private ComboBox<Integer> comboOrdreContact;
    @FXML private TextField txtProfessionParent;
    @FXML private TextField txtEmailParent;
    @FXML private CheckBox chkLienVerifie;

    @FXML private CheckBox chkResponsableLegal;
    @FXML private CheckBox chkResponsableFinancier;
    @FXML private CheckBox chkContactUrgence;
    @FXML private CheckBox chkPeutRecuperer;
    @FXML private CheckBox chkRecoitMessages;
    @FXML private CheckBox chkRecoitBulletins;
    @FXML private Button btnAnnulerAjoutResponsable;
    @FXML private Button btnValiderResponsable;

    @FXML private Label lblCoherenceFamille;
    @FXML private TableView<ResponsableTemporaire> tableResponsablesRattaches;
    @FXML private TableColumn<ResponsableTemporaire, String> colRespOrdre;
    @FXML private TableColumn<ResponsableTemporaire, String> colRespNom;
    @FXML private TableColumn<ResponsableTemporaire, String> colRespLien;
    @FXML private TableColumn<ResponsableTemporaire, String> colRespTelephone;
    @FXML private TableColumn<ResponsableTemporaire, String> colRespRoles;
    @FXML private TableColumn<ResponsableTemporaire, ResponsableTemporaire> colRespActions;

    /* ============================================================
       ÉTAPE 4 : SCOLARITÉ
       ============================================================ */
    @FXML private VBox cardEligibiliteAncien;
    @FXML private Label badgeEligibilite;
    @FXML private Label lblDecisionConseil;
    @FXML private Label lblSoldeAnterieur;
    @FXML private TextField txtMotifDerogation;

    @FXML private Label lblCapaciteClasse;
    @FXML private ComboBox<String> comboAnnee;
    @FXML private ComboBox<String> comboTypeInscription;
    @FXML private ComboBox<String> comboNiveau;
    @FXML private ComboBox<Classe> comboClasse;
    @FXML private ComboBox<String> comboFiliere;
    @FXML private ComboBox<String> comboRegime;
    @FXML private DatePicker dateInscription;
    @FXML private CheckBox chkTransportScolaire;
    @FXML private CheckBox chkCantine;

    @FXML private HBox bannerAlerteClasse;
    @FXML private Label lblAlerteClasse;

    /* ============================================================
       ÉTAPE 5 : FINANCES
       ============================================================ */
    @FXML private Label lblPayeurFacture;
    @FXML private TableView<LigneFraisTemporaire> tableFraisInscription;
    @FXML private TableColumn<LigneFraisTemporaire, String> colFraisLibelle;
    @FXML private TableColumn<LigneFraisTemporaire, String> colFraisObligatoire;
    @FXML private TableColumn<LigneFraisTemporaire, String> colFraisMontant;
    @FXML private TableColumn<LigneFraisTemporaire, String> colFraisEcheance;
    @FXML private TableColumn<LigneFraisTemporaire, LigneFraisTemporaire> colFraisSelection;

    @FXML private ComboBox<String> comboTypeReduction;
    @FXML private TextField txtMontantRemise;
    @FXML private TextField txtMotifRemise;

    @FXML private CheckBox chkEncaisserMaintenant;
    @FXML private GridPane gridEncaissementImmediat;
    @FXML private TextField txtMontantVerse;
    @FXML private ComboBox<String> comboModePaiement;
    @FXML private TextField txtReferencePaiement;

    @FXML private Label lblTotalBrut;
    @FXML private Label lblTotalRemise;
    @FXML private Label lblTotalNet;

    /* ============================================================
       ÉTAPE 6 : PIÈCES & VALIDATION
       ============================================================ */
    @FXML private Label badgeStatutDossierFinal;
    @FXML private CheckBox chkPieceActeNaissance;
    @FXML private CheckBox chkPiecePhotos;
    @FXML private CheckBox chkPieceBulletin;
    @FXML private CheckBox chkPieceTransfert;
    @FXML private CheckBox chkPieceMedical;
    @FXML private CheckBox chkPieceCniParent;

    @FXML private Label recapEleveNom;
    @FXML private Label recapEleveMatricule;
    @FXML private Label recapClasse;
    @FXML private Label recapTypeRegime;
    @FXML private Label recapTuteurNom;
    @FXML private Label recapTuteurTel;
    @FXML private Label recapFactureNette;
    @FXML private Label recapVersementInitial;

    @FXML private CheckBox chkEnvoyerSmsBienvenue;
    @FXML private CheckBox chkImprimerFicheEtRecu;

    /* ============================================================
       PIED DE PAGE
       ============================================================ */
    @FXML private Button btnAnnuler;
    @FXML private Button btnSauvegarderBrouillon;
    @FXML private Button btnPrecedent;
    @FXML private Button btnSuivant;
    @FXML private Button btnTerminer;
    @FXML private Button btnClearSearchParent;

    /* ============================================================
       SERVICES & ÉTAT INTERNE
       ============================================================ */
    private static final int TOTAL_ETAPES = 6;
    private int etapeCourante = 1;

    private final EleveService eleveService = new EleveService();
    private final InscriptionService inscriptionService = new InscriptionService();
    private final ParentEleveService parentEleveService = new ParentEleveService();
    private final InscriptionTransactionService transactionService = new InscriptionTransactionService();
    private final AuditService auditService = new AuditService();
    private final InscriptionDAO inscriptionDAO = new InscriptionDAO();

    private String idEcoleCourante;
    private String idUtilisateurCourant;
    private Runnable callbackRefresh;

    // État métier
    private boolean estAncienEleve = false;
    private boolean dossierProvisoireForce = false;
    private Eleve eleveSelectionne;
    private Parent parentSelectionneEnBase;
    private final ObservableList<ResponsableTemporaire> responsablesRattaches = FXCollections.observableArrayList();
    private final ObservableList<LigneFraisTemporaire> fraisCalculés = FXCollections.observableArrayList();

    // Brouillon / auto-save
    private String idInscriptionBrouillon = null;
    private Timeline autoSaveTimeline;
    private boolean brouillonEnCoursDeSauvegarde = false;

    private List<ScrollPane> panneauxEtapes;
    private List<Circle> cerclesEtapes;
    private List<Label> numerosEtapes;
    private List<Label> labelsEtapes;
    private List<Region> connecteursEtapes;

    private I18nManager i18n() {
        return I18nManager.getInstance();
    }

    /* ============================================================
       INITIALISATION
       ============================================================ */
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        this.idEcoleCourante = SessionManager.getInstance().getIdEcoleCourante();
        this.idUtilisateurCourant = SessionManager.getInstance().getIdUtilisateurCourant();

        initialiserListesNavigation();
        initialiserComboBoxes();
        configurerValidationsChamps();
        configurerRecherchesPattern();
        configurerEtape1Identification();
        configurerEtape2Profil();
        configurerEtape3Famille();
        configurerEtape4Scolarite();
        configurerEtape5Finances();
        configurerEtape6Pieces();
        configurerBoutonsNavigation();

        mettreAJourIndicateurEtapes(1);
        demarrerAutoSave();
    }

    /**
     * Injection standard depuis ModalUtil.
     */
    public void initData(String idEcole, Runnable onRefresh) {
        this.idEcoleCourante = (idEcole != null) ? idEcole : SessionManager.getInstance().getIdEcoleCourante();
        this.callbackRefresh = onRefresh;
        chargerDonneesReferentielles();

        // Vérifier s'il y a un brouillon existant à reprendre
        verifierBrouillonExistant();
    }

    /**
     * Ouverture pré-remplie depuis une fiche élève/parent.
     */
    public void initDataPreRempli(String idEcole, Eleve eleveExistant, Parent parentExistant, Runnable onRefresh) {
        initData(idEcole, onRefresh);
        if (eleveExistant != null) selectionnerAncienEleve(eleveExistant);
        if (parentExistant != null) preRemplirParent(parentExistant);
    }

    /* ============================================================
       VÉRIFICATION BROUILLON EXISTANT
       ============================================================ */
    private void verifierBrouillonExistant() {
        if (idEcoleCourante == null) return;

        // Chercher une inscription PRE_INSCRIT pour cette école
        inscriptionService.listerParStatutAsync(idEcoleCourante, getAnneeScolaireCourante(), "PRE_INSCRIT",
                brouillons -> Platform.runLater(() -> {
                    if (brouillons == null || brouillons.isEmpty()) return;

                    Inscription brouillon = brouillons.get(0);

                    boolean continuer = AlertUtil.afficherConfirmation(
                            "Brouillon d'inscription détecté",
                            "Un dossier d'inscription non terminé existe pour cet élève.\n\n"
                                    + "Voulez-vous CONTINUER ce brouillon ?\n"
                                    + "(Si vous cliquez sur ANNULER, le brouillon sera DÉFINITIVEMENT supprimé.)",
                            getStage()
                    );

                    if (continuer) {
                        reprendreBrouillon(brouillon);
                    } else {
                        supprimerBrouillonDefinitivement(brouillon.getIdInscription());
                    }
                }),
                err -> Platform.runLater(() ->
                        System.err.println("Erreur recherche brouillon : " + err.getMessage()))
        );
    }

    private void reprendreBrouillon(Inscription brouillon) {
        this.idInscriptionBrouillon = brouillon.getIdInscription();
        lblStatutBrouillon.setText("● Reprise du brouillon");

        // Charger l'élève
        eleveService.chargerAsync(idEcoleCourante, brouillon.getIdEleve(),
                optEleve -> Platform.runLater(() -> {
                    if (optEleve.isEmpty()) return;
                    Eleve eleve = optEleve.get();
                    this.eleveSelectionne = eleve;
                    preRemplirEleve(eleve);

                    // Charger les liens parents
                    parentEleveService.listerParEleveAsync(idEcoleCourante, eleve.getIdEleve(),
                            liens -> Platform.runLater(() -> {
                                responsablesRattaches.clear();
                                for (ParentEleve l : liens) {
                                    responsablesRattaches.add(ResponsableTemporaire.depuisLienExistant(l));
                                }
                                verifierCoherenceFamille();

                                // Pré-remplir l'inscription
                                if (brouillon.getIdClasse() != null) {
                                    comboClasse.getItems().stream()
                                            .filter(c -> c.getIdClasse().equals(brouillon.getIdClasse()))
                                            .findFirst()
                                            .ifPresent(comboClasse::setValue);
                                }
                                comboAnnee.setValue(brouillon.getIdAnnee());
                                comboNiveau.setValue(brouillon.getIdNiveauDemande());
                                comboTypeInscription.setValue(brouillon.getTypeInscription());

                                badgeModeInscription.setText("REPRISE BROUILLON");
                                mettreAJourIndicateurEtapes(2);
                            }),
                            err -> {});
                }),
                err -> {});
    }

    private void supprimerBrouillonDefinitivement(String idInscription) {
        // Suppression physique (pas de soft-delete) : DELETE CASCADE via FK
        new Thread(() -> {
            try (Connection conn = Database.getConnexion()) {
                conn.setAutoCommit(false);

                // Récupérer les IDs avant suppression
                String idEleve = null;
                String idParent = null;

                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT idEleve FROM Inscription WHERE idInscription = ?")) {
                    ps.setString(1, idInscription);
                    var rs = ps.executeQuery();
                    if (rs.next()) idEleve = rs.getString("idEleve");
                }

                if (idEleve != null) {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "SELECT idParent FROM ParentEleve WHERE idEleve = ? AND deleted_at IS NULL")) {
                        ps.setString(1, idEleve);
                        var rs = ps.executeQuery();
                        if (rs.next()) idParent = rs.getString("idParent");
                    }
                }

                // DELETE physique dans l'ordre inverse des FK
                if (idInscription != null) {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "DELETE FROM Inscription WHERE idInscription = ?")) {
                        ps.setString(1, idInscription);
                        ps.executeUpdate();
                    }
                }
                if (idEleve != null) {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "DELETE FROM ParentEleve WHERE idEleve = ?")) {
                        ps.setString(1, idEleve);
                        ps.executeUpdate();
                    }
                    try (PreparedStatement ps = conn.prepareStatement(
                            "DELETE FROM Eleve WHERE idEleve = ?")) {
                        ps.setString(1, idEleve);
                        ps.executeUpdate();
                    }
                }
                if (idParent != null) {
                    // Ne supprimer le parent que s'il n'a plus aucun élève lié
                    try (PreparedStatement ps = conn.prepareStatement(
                            "SELECT COUNT(*) FROM ParentEleve WHERE idParent = ?")) {
                        ps.setString(1, idParent);
                        var rs = ps.executeQuery();
                        if (rs.next() && rs.getInt(1) == 0) {
                            try (PreparedStatement psDel = conn.prepareStatement(
                                    "DELETE FROM Parent WHERE idParent = ?")) {
                                psDel.setString(1, idParent);
                                psDel.executeUpdate();
                            }
                        }
                    }
                }

                conn.commit();
                Platform.runLater(() -> {
                    ToastNotification.succes(getStage(), "Brouillon supprimé définitivement.");
                    this.idInscriptionBrouillon = null;
                });
            } catch (SQLException ex) {
                Platform.runLater(() -> AlertUtil.afficherErreur("Erreur", ex.getMessage(), getStage()));
            }
        }).start();
    }

    private String getAnneeScolaireCourante() {
        // À adapter si tu as un service dédié. Pour l'instant, on récupère la première année.
        // Idéalement : anneeScolaireService.getAnneeCourante(idEcole).
        return "2026-2027"; // TODO : brancher sur le service
    }

    /* ============================================================
       CHARGEMENT DES DONNÉES RÉFÉRENTIELLES
       ============================================================ */
    private void chargerDonneesReferentielles() {
        if (idEcoleCourante == null) return;

        eleveService.chargerClassesAsync(idEcoleCourante,
                classes -> Platform.runLater(() -> {
                    comboClasse.setItems(FXCollections.observableArrayList(classes));
                    comboClasse.setCellFactory(lv -> new ListCell<>() {
                        @Override
                        protected void updateItem(Classe c, boolean empty) {
                            super.updateItem(c, empty);
                            setText(empty || c == null ? null : c.getNomClasse() + " (Cap. " + c.getCapacite() + ")");
                        }
                    });
                    comboClasse.setButtonCell(comboClasse.getCellFactory().call(null));
                }),
                err -> Platform.runLater(() ->
                        ToastNotification.erreur(getStage(), "Erreur chargement classes : " + err.getMessage()))
        );

        comboAnnee.setItems(FXCollections.observableArrayList("2026-2027"));
        comboAnnee.getSelectionModel().selectFirst();
        comboNiveau.setItems(FXCollections.observableArrayList("6ème", "5ème", "4ème", "3ème", "2nde", "1ère", "Tle"));
    }

    /* ============================================================
       INITIALISATIONS
       ============================================================ */
    private void initialiserListesNavigation() {
        panneauxEtapes = List.of(scrollEtape1, scrollEtape2, scrollEtape3, scrollEtape4, scrollEtape5, scrollEtape6);
        cerclesEtapes = List.of(circleEtape1, circleEtape2, circleEtape3, circleEtape4, circleEtape5, circleEtape6);
        numerosEtapes = List.of(numEtape1, numEtape2, numEtape3, numEtape4, numEtape5, numEtape6);
        labelsEtapes = List.of(labelEtape1, labelEtape2, labelEtape3, labelEtape4, labelEtape5, labelEtape6);
        connecteursEtapes = List.of(connecteur1, connecteur2, connecteur3, connecteur4, connecteur5);
    }

    private void initialiserComboBoxes() {
        comboSexe.setItems(FXCollections.observableArrayList("Masculin", "Féminin"));
        comboSousSysteme.setItems(FXCollections.observableArrayList("FRANCOPHONE", "ANGLOPHONE"));
        comboSousSysteme.getSelectionModel().selectFirst();

        comboSituationFamiliale.setItems(FXCollections.observableArrayList(
                "DEUX_PARENTS", "PERE_SEUL", "MERE_SEULE",
                "ORPHELIN_PERE", "ORPHELIN_MERE", "ORPHELIN_DOUBLE", "TUTEUR"));

        comboGroupeSanguin.setItems(FXCollections.observableArrayList(
                "Inconnu", "O+", "O-", "A+", "A-", "B+", "B-", "AB+", "AB-"));

        comboLienParente.setItems(FXCollections.observableArrayList(
                "Père", "Mère", "Beau-père", "Belle-mère",
                "Grand-père", "Grand-mère", "Oncle", "Tante", "Frère aîné", "Sœur aînée",
                "Tuteur légal", "Famille d'accueil", "Institution / Orphelinat",
                "Parrain / Marraine", "Autre"));

        comboStatutVieParent.setItems(FXCollections.observableArrayList("EN_VIE", "DECEDE", "INCONNU", "INJOIGNABLE"));
        comboStatutVieParent.getSelectionModel().selectFirst();

        comboOrdreContact.setItems(FXCollections.observableArrayList(1, 2, 3, 4));
        comboOrdreContact.getSelectionModel().selectFirst();

        comboTypeInscription.setItems(FXCollections.observableArrayList("NOUVELLE", "REINSCRIPTION", "TRANSFERT"));
        comboTypeInscription.getSelectionModel().selectFirst();

        comboRegime.setItems(FXCollections.observableArrayList("EXTERNE", "DEMI_PENSIONNAIRE", "INTERNE"));
        comboRegime.getSelectionModel().selectFirst();

        comboTypeReduction.setItems(FXCollections.observableArrayList(
                "Aucune remise", "Réduction fratrie", "Bourse d'excellence",
                "Exonération orphelin", "Enfant du personnel", "Remise exceptionnelle"));
        comboTypeReduction.getSelectionModel().selectFirst();

        comboModePaiement.setItems(FXCollections.observableArrayList(
                "ESPECES", "MOBILE_MONEY", "VIREMENT", "CHEQUE"));
        comboModePaiement.getSelectionModel().selectFirst();

        dateInscription.setValue(LocalDate.now());
        txtNationalite.setText("Camerounaise");
    }

    private void configurerValidationsChamps() {
        forcerMajuscules(txtNom);
        forcerCasseTitre(txtPrenom);
        forcerMajuscules(txtNomParent);
        forcerCasseTitre(txtPrenomParent);
        forcerDecimal(txtMontantRemise);
        forcerDecimal(txtMontantVerse);
        forcerDatePassee(dateNaissance);
        forcerDatePassee(dateDelivranceActe);
        trimAuBlur(txtNom);
        trimAuBlur(txtPrenom);
        trimAuBlur(txtTelephoneParent);
    }

    /* ============================================================
   RECHERCHE AVEC PATTERN RechercheUtil (DEBOUNCE 350ms)
   ============================================================ */
    private void configurerRecherchesPattern() {
        // 1. Recherche élève (Étape 1)
        if (txtRechercheEleve != null) {
            RechercheUtil.configurer(txtRechercheEleve, btnClearSearch, this::executerRechercheEleve);
        }
        if (btnRechercherEleve != null) {
            btnRechercherEleve.setOnAction(e -> executerRechercheEleve());
        }

        // 2. Recherche parent (Étape 3)
        if (txtRechercheParent != null) {
            RechercheUtil.configurer(txtRechercheParent, btnClearSearchParent, this::executerRechercheParent);
        }
    }

    private void executerRechercheEleve() {
        String requete = txtRechercheEleve.getText();
        if (requete == null || requete.trim().length() < 2 || idEcoleCourante == null) {
            boxResultatsEleves.setVisible(false);
            boxResultatsEleves.setManaged(false);
            return;
        }

        FiltreEleve filtre = new FiltreEleve(
                idEcoleCourante,
                null,
                null,
                null,
                null,
                requete.trim(),
                1,
                15
        );
        eleveService.rechercherAsync(filtre,
                resultat -> Platform.runLater(() -> {
                    List<EleveLigne> elements = resultat != null ? resultat.elements() : List.of();
                    listResultatsEleves.setItems(FXCollections.observableArrayList(elements));
                    lblNombreResultatsEleve.setText("Correspondances trouvées (" + elements.size() + ") :");
                    boolean hasResults = !elements.isEmpty();
                    boxResultatsEleves.setVisible(hasResults);
                    boxResultatsEleves.setManaged(hasResults);
                }),
                err -> Platform.runLater(() ->
                        ToastNotification.erreur(getStage(), "Erreur recherche élève : " + err.getMessage()))
        );
    }

    private void executerRechercheParent() {
        String requete = txtRechercheParent.getText();
        if (requete == null || requete.trim().length() < 3 || idEcoleCourante == null) {
            listResultatsParents.setVisible(false);
            listResultatsParents.setManaged(false);
            return;
        }
        // TODO : brancher sur ParentService.rechercherAsync(...)
        listResultatsParents.setVisible(!listResultatsParents.getItems().isEmpty());
        listResultatsParents.setManaged(listResultatsParents.isVisible());
    }

    /* ============================================================
       AUTO-SAVE
       ============================================================ */
    private void demarrerAutoSave() {
        autoSaveTimeline = new Timeline(new KeyFrame(Duration.seconds(30), e -> {
            if (etapeCourante >= 2 && formulaireEstSuffisammentRempli()) {
                sauvegarderBrouillonEnBase(true);
            }
        }));
        autoSaveTimeline.setCycleCount(Timeline.INDEFINITE);
        autoSaveTimeline.play();
    }

    private void arreterAutoSave() {
        if (autoSaveTimeline != null) {
            autoSaveTimeline.stop();
            autoSaveTimeline = null;
        }
    }

    /* ============================================================
       CONSTRUCTION DES ENTITÉS
       ============================================================ */
    private Eleve construireEleveDepuisFormulaire() {
        Eleve eleve = (eleveSelectionne != null) ? eleveSelectionne : new Eleve();
        eleve.setIdEcole(idEcoleCourante);
        eleve.setMatricule(txtMatricule.getText().trim());
        eleve.setNom(txtNom.getText() != null ? txtNom.getText().trim() : "");
        eleve.setPrenom(txtPrenom.getText() != null ? txtPrenom.getText().trim() : "");
        eleve.setSexe(comboSexe.getValue());
        eleve.setDateNaissance(dateNaissance.getValue());
        eleve.setLieuNaissance(txtLieuNaissance.getText());
        eleve.setNationalite(txtNationalite.getText());
        eleve.setSituationFamiliale(comboSituationFamiliale.getValue());
        eleve.setNumeroActeNaissance(txtNumActeNaissance.getText());
        eleve.setCentreEtatCivil(txtCentreEtatCivil.getText());
        if (chkJugementSuppletif.isSelected()) {
            eleve.setNumeroJugementSupletif(txtJugementSuppletif.getText());
        }
        eleve.setAdresse(txtQuartier.getText());
        eleve.setAncienneEcole(txtEcoleOrigine.getText());
        eleve.setStatusEleve("Actif");
        return eleve;
    }

    private Parent construireParentDepuisFormulaire() {
        ResponsableTemporaire resp = responsablesRattaches.isEmpty()
                ? creerResponsableProvisoireParDefaut()
                : responsablesRattaches.get(0);

        Parent parent = (resp.parentExistant != null) ? resp.parentExistant : new Parent();
        parent.setIdEcole(idEcoleCourante);
        parent.setNom(resp.nom);
        parent.setPrenom(resp.prenom);
        parent.setTelephone(resp.telephone);
        parent.setWhatsapp(resp.whatsapp);
        parent.setProfession(resp.profession);
        parent.setEmail(resp.email);
        return parent;
    }

    private ParentEleve construireLienDepuisFormulaire(Eleve eleve, Parent parent) {
        ResponsableTemporaire resp = responsablesRattaches.isEmpty()
                ? creerResponsableProvisoireParDefaut()
                : responsablesRattaches.get(0);

        ParentEleve lien = new ParentEleve();
        lien.setIdEcole(idEcoleCourante);
        lien.setIdEleve(eleve.getIdEleve());
        lien.setIdParent(parent.getIdParent());
        lien.setLienParente(resp.lienParente);
        lien.setEstContactPrincipal(resp.ordre == 1);
        lien.setEstResponsableFinancier(resp.estPayeur);
        lien.setEstResponsableLegal(resp.estResponsableLegal);
        lien.setEstContactUrgence(resp.estContactUrgence);
        lien.setPeutRecuperer(resp.peutRecuperer);
        return lien;
    }

    private Inscription construireInscriptionDepuisFormulaire(Eleve eleve) {
        Inscription ins = new Inscription();
        ins.setIdEcole(idEcoleCourante);
        ins.setIdEleve(eleve.getIdEleve());
        ins.setIdAnnee(comboAnnee.getValue());
        ins.setIdNiveauDemande(comboNiveau.getValue());
        if (comboClasse.getValue() != null) {
            ins.setIdClasse(comboClasse.getValue().getIdClasse());
        }
        ins.setTypeInscription(comboTypeInscription.getValue());
        ins.setCanalInscription("PRESENTIEL");
        ins.setDateInscription(LocalDateTime.now());
        ins.setValidePar(idUtilisateurCourant);
        ins.setEstDossierComplet(false);

        if (txtMontantRemise.getText() != null && !txtMontantRemise.getText().isBlank()) {
            ins.setRemiseAccordee(new BigDecimal(txtMontantRemise.getText().trim()));
            ins.setMotifRemise(txtMotifRemise.getText());
        }
        return ins;
    }

    private boolean formulaireEstSuffisammentRempli() {
        return txtNom.getText() != null && !txtNom.getText().isBlank()
                && txtPrenom.getText() != null && !txtPrenom.getText().isBlank()
                && txtMatricule.getText() != null && !txtMatricule.getText().isBlank();
    }

    /* ============================================================
       SAUVEGARDE BROUILLON (Approche A : en base)
       ============================================================ */
    private void sauvegarderBrouillonEnBase(boolean silencieux) {
        if (!formulaireEstSuffisammentRempli()) {
            if (!silencieux) {
                AlertUtil.afficherAvertissement("Formulaire incomplet",
                        "Renseignez au moins le nom, prénom et matricule pour enregistrer un brouillon.",
                        getStage());
            }
            return;
        }
        if (brouillonEnCoursDeSauvegarde) return;
        brouillonEnCoursDeSauvegarde = true;

        Eleve eleve = construireEleveDepuisFormulaire();
        Parent parent = construireParentDepuisFormulaire();
        ParentEleve lien = construireLienDepuisFormulaire(eleve, parent);
        Inscription ins = construireInscriptionDepuisFormulaire(eleve);
        ins.setStatut("PRE_INSCRIT");

        if (idInscriptionBrouillon != null) {
            // UPDATE
            ins.setIdInscription(idInscriptionBrouillon);
            transactionService.inscrireOuMettreAJourAsync(eleve, parent, lien, ins,
                    () -> Platform.runLater(() -> {
                        brouillonEnCoursDeSauvegarde = false;
                        lblStatutBrouillon.setText("● Brouillon mis à jour à "
                                + LocalDateTime.now().toLocalTime().withNano(0));
                        if (!silencieux) ToastNotification.succes(getStage(), "Brouillon mis à jour.");
                    }),
                    err -> Platform.runLater(() -> {
                        brouillonEnCoursDeSauvegarde = false;
                        if (!silencieux) AlertUtil.afficherErreur("Échec mise à jour", err.getMessage(), getStage());
                    })
            );
        } else {
            // INSERT
            transactionService.inscrireAsync(eleve, parent, lien, ins,
                    () -> Platform.runLater(() -> {
                        brouillonEnCoursDeSauvegarde = false;
                        this.idInscriptionBrouillon = ins.getIdInscription();
                        this.eleveSelectionne = eleve;
                        lblStatutBrouillon.setText("● Brouillon enregistré à "
                                + LocalDateTime.now().toLocalTime().withNano(0));
                        if (!silencieux) ToastNotification.succes(getStage(), "Brouillon enregistré en base.");
                    }),
                    err -> Platform.runLater(() -> {
                        brouillonEnCoursDeSauvegarde = false;
                        if (!silencieux) AlertUtil.afficherErreur("Échec brouillon", err.getMessage(), getStage());
                    })
            );
        }
    }

    /* ============================================================
       VALIDATION FINALE
       ============================================================ */
    private void validerInscriptionFinaleAtomique() {
        btnTerminer.setDisable(true);

        Eleve eleve = construireEleveDepuisFormulaire();
        Parent parent = construireParentDepuisFormulaire();
        ParentEleve lien = construireLienDepuisFormulaire(eleve, parent);
        Inscription ins = construireInscriptionDepuisFormulaire(eleve);

        boolean dossierComplet = chkPieceActeNaissance.isSelected()
                && chkPiecePhotos.isSelected()
                && chkPieceBulletin.isSelected()
                && chkPieceCniParent.isSelected()
                && !responsablesRattaches.isEmpty();

        ins.setEstDossierComplet(dossierComplet);
        ins.setStatut(dossierComplet ? "INSCRIT" : "DOSSIER_INCOMPLET");
        ins.setDateValidation(LocalDateTime.now());

        Runnable onSuccess = () -> Platform.runLater(() -> {
            arreterAutoSave();
            auditService.tracerActionAsync("ACADEMIQUE", "INSCRIPTION_ELEVE",
                    "Inscription : " + eleve.getNomComplet() + " [" + eleve.getMatricule() + "]");
            ToastNotification.succes(getStage(), "Inscription enregistrée avec succès !");
            if (callbackRefresh != null) callbackRefresh.run();
            fermerModal();
        });

        if (idInscriptionBrouillon != null) {
            ins.setIdInscription(idInscriptionBrouillon);
            transactionService.inscrireOuMettreAJourAsync(eleve, parent, lien, ins, onSuccess,
                    err -> Platform.runLater(() -> {
                        btnTerminer.setDisable(false);
                        AlertUtil.afficherErreur("Échec validation", err.getMessage(), getStage());
                    }));
        } else {
            transactionService.inscrireAsync(eleve, parent, lien, ins, onSuccess,
                    err -> Platform.runLater(() -> {
                        btnTerminer.setDisable(false);
                        AlertUtil.afficherErreur("Échec inscription", err.getMessage(), getStage());
                    }));
        }
    }

    /* ============================================================
       NAVIGATION & ÉTAPES
       ============================================================ */
    private void configurerBoutonsNavigation() {
        btnSuivant.setOnAction(e -> {
            if (validerEtapeCourante()) {
                sauvegarderBrouillonEnBase(true);
                allerAEtape(etapeCourante + 1, true);
            }
        });

        btnPrecedent.setOnAction(e -> {
            if (etapeCourante > 1) allerAEtape(etapeCourante - 1, false);
        });

        btnSauvegarderBrouillon.setOnAction(e -> sauvegarderBrouillonEnBase(false));

        btnAnnuler.setOnAction(e -> {
            boolean ok = AlertUtil.afficherConfirmation("Fermer l'assistant",
                    "Voulez-vous fermer la fenêtre d'inscription ?\n"
                            + "Un brouillon a peut-être été enregistré. Il sera proposé à la prochaine ouverture.",
                    getStage());
            if (ok) fermerModal();
        });

        btnTerminer.setOnAction(e -> validerInscriptionFinaleAtomique());
    }

    private void allerAEtape(int nouvelleEtape, boolean versAvant) {
        if (nouvelleEtape < 1 || nouvelleEtape > TOTAL_ETAPES) return;

        Node panneauSortant = panneauxEtapes.get(etapeCourante - 1);
        Node panneauEntrant = panneauxEtapes.get(nouvelleEtape - 1);

        switch (nouvelleEtape) {
            case 2 -> preparerAffichageEtape2();
            case 4 -> preparerAffichageEtape4();
            case 5 -> preparerAffichageEtape5();
            case 6 -> preparerAffichageEtape6();
        }

        this.etapeCourante = nouvelleEtape;
        mettreAJourIndicateurEtapes(nouvelleEtape);
        AnimationsUtil.transitionEtapeWizard(panneauSortant, panneauEntrant, versAvant);
    }

    private void mettreAJourIndicateurEtapes(int etape) {
        lblEtapeActuelle.setText("Étape " + etape + " sur " + TOTAL_ETAPES);

        for (int i = 0; i < TOTAL_ETAPES; i++) {
            int num = i + 1;
            Circle c = cerclesEtapes.get(i);
            Label n = numerosEtapes.get(i);
            Label l = labelsEtapes.get(i);

            c.getStyleClass().removeAll("active", "completed");
            n.getStyleClass().removeAll("active", "completed");
            l.getStyleClass().removeAll("active", "completed");

            if (num < etape) {
                c.getStyleClass().add("completed");
                n.getStyleClass().add("completed");
                l.getStyleClass().add("completed");
            } else if (num == etape) {
                c.getStyleClass().add("active");
                n.getStyleClass().add("active");
                l.getStyleClass().add("active");
            }
        }

        for (int i = 0; i < connecteursEtapes.size(); i++) {
            Region conn = connecteursEtapes.get(i);
            conn.getStyleClass().remove("completed");
            if ((i + 1) < etape) conn.getStyleClass().add("completed");
        }

        btnPrecedent.setVisible(etape > 1);
        btnPrecedent.setManaged(etape > 1);

        boolean estDerniere = (etape == TOTAL_ETAPES);
        btnSuivant.setVisible(!estDerniere);
        btnSuivant.setManaged(!estDerniere);
        btnTerminer.setVisible(estDerniere);
        btnTerminer.setManaged(estDerniere);
    }

    private boolean validerEtapeCourante() {
        Window owner = getStage();
        return switch (etapeCourante) {
            case 1 -> {
                if (!estAncienEleve) genererMatriculeProvisoire();
                yield true;
            }
            case 2 -> {
                if (!verifierNonVide(txtNom, "Nom de l'élève", owner)) yield false;
                if (!verifierNonVide(txtPrenom, "Prénom(s)", owner)) yield false;
                if (comboSexe.getValue() == null) {
                    AlertUtil.afficherAvertissement("Champ requis", "Veuillez sélectionner le sexe.", owner);
                    yield false;
                }
                if (dateNaissance.getValue() == null) {
                    AlertUtil.afficherAvertissement("Champ requis", "Veuillez renseigner la date de naissance.", owner);
                    yield false;
                }
                if (!verifierNonVide(txtLieuNaissance, "Lieu de naissance", owner)) yield false;
                yield true;
            }
            case 3 -> {
                if (responsablesRattaches.isEmpty() && !dossierProvisoireForce) {
                    AlertUtil.afficherAvertissement("Responsable requis",
                            "Ajoutez un responsable ou cliquez sur « Renseigner plus tard (Provisoire) ».", owner);
                    yield false;
                }
                yield true;
            }
            case 4 -> {
                if (comboClasse.getValue() == null) {
                    AlertUtil.afficherAvertissement("Classe requise", "Veuillez sélectionner la classe.", owner);
                    comboClasse.requestFocus();
                    yield false;
                }
                yield true;
            }
            case 5 -> {
                if (txtMontantRemise.getText() != null && !txtMontantRemise.getText().isBlank()) {
                    double remise = Double.parseDouble(txtMontantRemise.getText().trim());
                    if (remise > 0 && !verifierNonVide(txtMotifRemise, "Motif de la remise", owner)) yield false;
                }
                if (chkEncaisserMaintenant.isSelected()) {
                    if (!verifierDecimal(txtMontantVerse, "Montant versé", owner, true)) yield false;
                }
                yield true;
            }
            default -> true;
        };
    }

    /* ============================================================
       CONFIGURATION DES ÉTAPES (1 à 6)
       ============================================================ */
    private void configurerEtape1Identification() {
        listResultatsEleves.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(EleveLigne item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    HBox row = new HBox(12);
                    row.setAlignment(Pos.CENTER_LEFT);
                    Label lblNom = new Label(item.nomComplet() + " (" + item.matricule() + ")");
                    lblNom.setStyle("-fx-font-weight: bold; -fx-text-fill: #16213A;");
                    Label lblInfo = new Label("Classe : " + (item.nomClasse() != null ? item.nomClasse() : "Aucune")
                            + " • Statut : " + item.statusEleve());
                    lblInfo.setStyle("-fx-text-fill: #64748B; -fx-font-size: 12px;");
                    row.getChildren().add(new VBox(2, lblNom, lblInfo));
                    setGraphic(row);
                }
            }
        });

        listResultatsEleves.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) -> {
            if (selected != null) verifierStatutAncienEleve(selected);
        });

        btnNouvelEleveStandard.setOnAction(e -> {
            estAncienEleve = false;
            eleveSelectionne = null;
            badgeModeInscription.setText("NOUVELLE INSCRIPTION");
            comboTypeInscription.setValue("NOUVELLE");
            gridInfosTransfert.setVisible(false);
            gridInfosTransfert.setManaged(false);
            bannerAlerteIdentification.setVisible(false);
            bannerAlerteIdentification.setManaged(false);
            genererMatriculeProvisoire();
            allerAEtape(2, true);
        });

        btnNouvelEleveTransfert.setOnAction(e -> {
            estAncienEleve = false;
            eleveSelectionne = null;
            badgeModeInscription.setText("TRANSFERT ENTRANT");
            comboTypeInscription.setValue("TRANSFERT");
            boolean visible = !gridInfosTransfert.isVisible();
            gridInfosTransfert.setVisible(visible);
            gridInfosTransfert.setManaged(visible);
            genererMatriculeProvisoire();
        });
    }

    private void verifierStatutAncienEleve(EleveLigne ligne) {
        eleveService.chargerAsync(idEcoleCourante, ligne.idEleve(),
                optEleve -> Platform.runLater(() -> optEleve.ifPresent(this::selectionnerAncienEleve)),
                err -> Platform.runLater(() -> ToastNotification.erreur(getStage(), err.getMessage())));
    }

    private void selectionnerAncienEleve(Eleve eleve) {
        this.estAncienEleve = true;
        this.eleveSelectionne = eleve;
        badgeModeInscription.setText("RÉINSCRIPTION ANCIEN ÉLÈVE");
        comboTypeInscription.setValue("REINSCRIPTION");

        preRemplirEleve(eleve);

        String statut = eleve.getStatusEleve();
        if (statut != null && (statut.equalsIgnoreCase("Exclu")
                || statut.equalsIgnoreCase("Transféré")
                || statut.equalsIgnoreCase("Abandon"))) {
            bannerAlerteIdentification.setVisible(true);
            bannerAlerteIdentification.setManaged(true);
            lblTitreAlerteIdentification.setText("Ancien élève avec statut : " + statut.toUpperCase());
            lblMessageAlerteIdentification.setText("Motif : "
                    + (eleve.getMotifSortie() != null ? eleve.getMotifSortie() : "Non précisé")
                    + ". Une dérogation est requise.");
        } else {
            bannerAlerteIdentification.setVisible(false);
            bannerAlerteIdentification.setManaged(false);
        }

        parentEleveService.listerParEleveAsync(idEcoleCourante, eleve.getIdEleve(),
                liens -> Platform.runLater(() -> {
                    responsablesRattaches.clear();
                    for (ParentEleve l : liens) {
                        responsablesRattaches.add(ResponsableTemporaire.depuisLienExistant(l));
                    }
                    verifierCoherenceFamille();
                }), err -> {});
    }

    private void preRemplirEleve(Eleve eleve) {
        txtNom.setText(eleve.getNom());
        txtPrenom.setText(eleve.getPrenom());
        comboSexe.setValue(eleve.getSexe());
        dateNaissance.setValue(eleve.getDateNaissance());
        txtLieuNaissance.setText(eleve.getLieuNaissance());
        txtMatricule.setText(eleve.getMatricule());
        txtNationalite.setText(eleve.getNationalite());
        comboSituationFamiliale.setValue(eleve.getSituationFamiliale());
        txtNumActeNaissance.setText(eleve.getNumeroActeNaissance());
        txtCentreEtatCivil.setText(eleve.getCentreEtatCivil());
        txtJugementSuppletif.setText(eleve.getNumeroJugementSupletif());
        txtQuartier.setText(eleve.getAdresse());
        txtEcoleOrigine.setText(eleve.getAncienneEcole());
    }

    private void genererMatriculeProvisoire() {
        if (txtMatricule.getText() == null || txtMatricule.getText().isBlank()) {
            String matricule = PersonnelUtils.genererMatriculeEleve(idEcoleCourante);
            txtMatricule.setText(matricule);
        }
    }

    private void configurerEtape2Profil() {
        dateNaissance.valueProperty().addListener((obs, oldDate, newDate) -> {
            if (newDate != null && !newDate.isAfter(LocalDate.now())) {
                int age = Period.between(newDate, LocalDate.now()).getYears();
                lblAgeCalcule.setText("Âge : " + age + " ans");
            } else {
                lblAgeCalcule.setText("Âge : —");
            }
        });

        chkJugementSuppletif.selectedProperty().addListener((obs, oldVal, isSelected) -> {
            txtJugementSuppletif.setDisable(!isSelected);
            if (!isSelected) txtJugementSuppletif.clear();
        });
        txtJugementSuppletif.setDisable(true);

        btnToutEstAJourEleve.setOnAction(e -> allerAEtape(3, true));
        btnModifierProfilEleve.setOnAction(e -> verrouillerChampsProfil(false));
    }

    private void preparerAffichageEtape2() {
        bannerModeRevueEleve.setVisible(estAncienEleve);
        bannerModeRevueEleve.setManaged(estAncienEleve);
        verrouillerChampsProfil(estAncienEleve);
    }

    private void verrouillerChampsProfil(boolean lectureSeule) {
        txtNom.setEditable(!lectureSeule);
        txtPrenom.setEditable(!lectureSeule);
        comboSexe.setDisable(lectureSeule);
        comboSousSysteme.setDisable(lectureSeule);
        dateNaissance.setDisable(lectureSeule);
        txtLieuNaissance.setEditable(!lectureSeule);
        txtNationalite.setEditable(!lectureSeule);
        txtQuartier.setEditable(!lectureSeule);
        comboSituationFamiliale.setDisable(lectureSeule);
    }

    private void configurerEtape3Famille() {
        colRespOrdre.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().ordre)));
        colRespNom.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().nom + " " + d.getValue().prenom));
        colRespLien.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().lienParente));
        colRespTelephone.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().telephone));
        colRespRoles.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().resumerRoles()));

        colRespActions.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue()));
        colRespActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnRetirer = new Button();
            {
                FontIcon icon = new FontIcon("fth-trash-2");
                icon.setIconSize(13);
                btnRetirer.setGraphic(icon);
                btnRetirer.getStyleClass().addAll("btn-icon-light", "btn-danger-icon");
                btnRetirer.setOnAction(e -> {
                    ResponsableTemporaire item = getItem();
                    if (item != null) {
                        responsablesRattaches.remove(item);
                        verifierCoherenceFamille();
                    }
                });
            }

            @Override
            protected void updateItem(ResponsableTemporaire item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty || item == null ? null : btnRetirer);
            }
        });

        tableResponsablesRattaches.setItems(responsablesRattaches);

        btnNouveauParentRapide.setOnAction(e -> {
            parentSelectionneEnBase = null;
            viderFormulaireResponsable();
            String saisie = txtRechercheParent.getText();
            if (saisie != null && saisie.matches(".*\\d{4,}.*")) txtTelephoneParent.setText(saisie.trim());
            boxFormulaireResponsable.setVisible(true);
            boxFormulaireResponsable.setManaged(true);
        });

        btnAnnulerAjoutResponsable.setOnAction(e -> {
            boxFormulaireResponsable.setVisible(false);
            boxFormulaireResponsable.setManaged(false);
        });

        btnValiderResponsable.setOnAction(e -> ajouterOuMettreAJourResponsable());

        btnResponsablePlusTard.setOnAction(e -> {
            boolean confirme = AlertUtil.afficherConfirmation(
                    "Dossier provisoire",
                    "Le dossier sera enregistré en statut PROVISOIRE avec un rappel sous 30 jours.\n\nContinuer ?",
                    getStage());
            if (confirme) {
                dossierProvisoireForce = true;
                verifierCoherenceFamille();
                allerAEtape(4, true);
            }
        });

        btnCopierFratrie.setOnAction(e ->
                ToastNotification.info(getStage(), "Saisissez le nom/téléphone du parent dans la barre."));
    }

    private void preRemplirParent(Parent parent) {
        this.parentSelectionneEnBase = parent;
        txtNomParent.setText(parent.getNom());
        txtPrenomParent.setText(parent.getPrenom());
        txtTelephoneParent.setText(parent.getTelephone());
        txtWhatsAppParent.setText(parent.getWhatsapp());
        txtProfessionParent.setText(parent.getProfession());
        txtEmailParent.setText(parent.getEmail());
        boxFormulaireResponsable.setVisible(true);
        boxFormulaireResponsable.setManaged(true);
    }

    private void ajouterOuMettreAJourResponsable() {
        Window owner = getStage();
        if (!verifierNonVide(txtNomParent, "Nom du responsable", owner)) return;
        if (!verifierTelephone(txtTelephoneParent, owner, true)) return;
        if (comboLienParente.getValue() == null || comboLienParente.getValue().isBlank()) {
            AlertUtil.afficherAvertissement("Champ requis", "Sélectionnez le lien de parenté.", owner);
            comboLienParente.requestFocus();
            return;
        }

        if (chkResponsableFinancier.isSelected()) {
            boolean dejaPayeur = responsablesRattaches.stream().anyMatch(r -> r.estPayeur);
            if (dejaPayeur) {
                boolean remplacer = AlertUtil.afficherConfirmation("Payeur déjà défini",
                        "Un autre responsable est payeur principal. Transférer ce rôle ?", owner);
                if (remplacer) responsablesRattaches.forEach(r -> r.estPayeur = false);
                else chkResponsableFinancier.setSelected(false);
            }
        }

        ResponsableTemporaire resp = new ResponsableTemporaire();
        resp.parentExistant = parentSelectionneEnBase;
        resp.nom = txtNomParent.getText().trim();
        resp.prenom = txtPrenomParent.getText() != null ? txtPrenomParent.getText().trim() : "";
        resp.telephone = normaliserTelephoneCameroun(txtTelephoneParent.getText());
        resp.whatsapp = txtWhatsAppParent.getText() != null ? txtWhatsAppParent.getText().trim() : "";
        resp.profession = txtProfessionParent.getText() != null ? txtProfessionParent.getText().trim() : "";
        resp.email = txtEmailParent.getText() != null ? txtEmailParent.getText().trim() : "";
        resp.lienParente = comboLienParente.getValue();
        resp.statutVie = comboStatutVieParent.getValue();
        resp.ordre = comboOrdreContact.getValue() != null ? comboOrdreContact.getValue() : 1;
        resp.lienVerifie = chkLienVerifie.isSelected();
        resp.estResponsableLegal = chkResponsableLegal.isSelected();
        resp.estPayeur = chkResponsableFinancier.isSelected();
        resp.estContactUrgence = chkContactUrgence.isSelected();
        resp.peutRecuperer = chkPeutRecuperer.isSelected();
        resp.recoitMessages = chkRecoitMessages.isSelected();
        resp.recoitBulletins = chkRecoitBulletins.isSelected();

        responsablesRattaches.add(resp);
        tableResponsablesRattaches.refresh();
        verifierCoherenceFamille();

        boxFormulaireResponsable.setVisible(false);
        boxFormulaireResponsable.setManaged(false);
        viderFormulaireResponsable();
    }

    private void viderFormulaireResponsable() {
        txtNomParent.clear();
        txtPrenomParent.clear();
        txtTelephoneParent.clear();
        txtWhatsAppParent.clear();
        txtProfessionParent.clear();
        txtEmailParent.clear();
        comboLienParente.getSelectionModel().clearSelection();
        chkLienVerifie.setSelected(false);
    }

    private boolean verifierCoherenceFamille() {
        boolean aPayeur = responsablesRattaches.stream().anyMatch(r -> r.estPayeur);
        boolean aUrgence = responsablesRattaches.stream().anyMatch(r -> r.estContactUrgence);

        if (responsablesRattaches.isEmpty()) {
            lblCoherenceFamille.setStyle("-fx-text-fill: #F5A524; -fx-font-size: 12px; -fx-font-weight: bold;");
            lblCoherenceFamille.setText(dossierProvisoireForce
                    ? "⚠ Mode Provisoire activé (responsable à compléter sous 30j)"
                    : "⚠ Aucun responsable rattaché");
            return dossierProvisoireForce;
        }
        if (!aPayeur || !aUrgence) {
            lblCoherenceFamille.setStyle("-fx-text-fill: #F5A524; -fx-font-size: 12px; -fx-font-weight: bold;");
            lblCoherenceFamille.setText("⚠ Vérifiez qu'un payeur et un contact d'urgence sont cochés");
            return false;
        }
        lblCoherenceFamille.setStyle("-fx-text-fill: #16A34A; -fx-font-size: 12px; -fx-font-weight: bold;");
        lblCoherenceFamille.setText("✓ Payeur et contact d'urgence définis");
        return true;
    }

    private String normaliserTelephoneCameroun(String tel) {
        if (tel == null) return "";
        String digits = tel.replaceAll("[^0-9]", "");
        if (digits.startsWith("237") && digits.length() == 12) digits = digits.substring(3);
        return digits.length() == 9 ? "+237 " + digits : tel.trim();
    }

    private void configurerEtape4Scolarite() {
        comboClasse.getSelectionModel().selectedItemProperty().addListener((obs, oldClasse, newClasse) -> {
            if (newClasse != null) {
                int cap = newClasse.getCapacite() != 0 ? newClasse.getCapacite() : 50;
                lblCapaciteClasse.setText("Capacité classe : " + cap + " places max");
                bannerAlerteClasse.setVisible(false);
                bannerAlerteClasse.setManaged(false);
            } else {
                lblCapaciteClasse.setText("Effectif classe : — / —");
            }
        });
    }

    private void preparerAffichageEtape4() {
        cardEligibiliteAncien.setVisible(estAncienEleve);
        cardEligibiliteAncien.setManaged(estAncienEleve);
    }

    private void configurerEtape5Finances() {
        colFraisLibelle.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().libelle));
        colFraisObligatoire.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().obligatoire ? "Obligatoire" : "Optionnel"));
        colFraisMontant.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().montant.toPlainString() + " FCFA"));
        colFraisEcheance.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().echeance));

        tableFraisInscription.setItems(fraisCalculés);

        chkEncaisserMaintenant.selectedProperty().addListener((obs, oldVal, isSelected) -> {
            gridEncaissementImmediat.setVisible(isSelected);
            gridEncaissementImmediat.setManaged(isSelected);
            if (!isSelected) {
                txtMontantVerse.clear();
                txtReferencePaiement.clear();
            }
        });

        txtMontantRemise.textProperty().addListener((obs, o, n) -> recalculerTotauxFinanciers());
    }

    private void preparerAffichageEtape5() {
        responsablesRattaches.stream().filter(r -> r.estPayeur).findFirst().ifPresentOrElse(
                p -> lblPayeurFacture.setText("Facturé à : " + p.nom + " " + p.prenom + " (" + p.telephone + ")"),
                () -> lblPayeurFacture.setText("Facturé à : Non désigné (Dossier provisoire)"));

        fraisCalculés.clear();
        boolean estReinscription = "REINSCRIPTION".equals(comboTypeInscription.getValue());
        fraisCalculés.add(new LigneFraisTemporaire(
                estReinscription ? "Frais de réinscription" : "Frais d'inscription & dossier",
                true, new BigDecimal(estReinscription ? "15000" : "25000"), "À l'inscription"));
        fraisCalculés.add(new LigneFraisTemporaire("Scolarité — 1ère Tranche", true, new BigDecimal("60000"), "Octobre 2026"));
        fraisCalculés.add(new LigneFraisTemporaire("Scolarité — 2ème Tranche", true, new BigDecimal("50000"), "Janvier 2027"));
        fraisCalculés.add(new LigneFraisTemporaire("APEE / Assurance scolaire", true, new BigDecimal("5000"), "À l'inscription"));

        if (chkTransportScolaire.isSelected())
            fraisCalculés.add(new LigneFraisTemporaire("Transport scolaire (T1)", false, new BigDecimal("30000"), "Octobre 2026"));
        if (chkCantine.isSelected())
            fraisCalculés.add(new LigneFraisTemporaire("Cantine scolaire (T1)", false, new BigDecimal("25000"), "Octobre 2026"));

        recalculerTotauxFinanciers();
    }

    private void recalculerTotauxFinanciers() {
        BigDecimal brut = fraisCalculés.stream().map(f -> f.montant).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal remise = BigDecimal.ZERO;
        try {
            if (txtMontantRemise.getText() != null && !txtMontantRemise.getText().isBlank()) {
                remise = new BigDecimal(txtMontantRemise.getText().trim());
            }
        } catch (NumberFormatException ignored) {}
        if (remise.compareTo(brut) > 0) remise = brut;
        BigDecimal net = brut.subtract(remise);

        lblTotalBrut.setText(brut.toPlainString() + " FCFA");
        lblTotalRemise.setText(remise.toPlainString() + " FCFA");
        lblTotalNet.setText(net.toPlainString() + " FCFA");
    }

    private void configurerEtape6Pieces() {
        List<CheckBox> pieces = List.of(chkPieceActeNaissance, chkPiecePhotos, chkPieceBulletin, chkPieceMedical, chkPieceCniParent);
        pieces.forEach(chk -> chk.selectedProperty().addListener((obs, o, n) -> mettreAJourStatutDossierFinal()));
    }

    private void preparerAffichageEtape6() {
        recapEleveNom.setText((txtNom.getText() + " " + txtPrenom.getText()).trim());
        recapEleveMatricule.setText(txtMatricule.getText());

        Classe classe = comboClasse.getValue();
        recapClasse.setText(comboAnnee.getValue() + " — " + (classe != null ? classe.getNomClasse() : "Non affectée"));
        recapTypeRegime.setText(comboTypeInscription.getValue() + " / " + comboRegime.getValue());

        responsablesRattaches.stream().filter(r -> r.estPayeur).findFirst().ifPresentOrElse(p -> {
            recapTuteurNom.setText(p.nom + " " + p.prenom + " (" + p.lienParente + ")");
            recapTuteurTel.setText(p.telephone);
        }, () -> {
            recapTuteurNom.setText("À compléter (Provisoire)");
            recapTuteurTel.setText("—");
        });

        recapFactureNette.setText(lblTotalNet.getText());
        if (chkEncaisserMaintenant.isSelected() && txtMontantVerse.getText() != null && !txtMontantVerse.getText().isBlank()) {
            recapVersementInitial.setText(txtMontantVerse.getText().trim() + " FCFA (" + comboModePaiement.getValue() + ")");
        } else {
            recapVersementInitial.setText("0 FCFA (En attente de paiement)");
        }

        mettreAJourStatutDossierFinal();
    }

    private void mettreAJourStatutDossierFinal() {
        boolean dossierComplet = chkPieceActeNaissance.isSelected()
                && chkPiecePhotos.isSelected()
                && chkPieceBulletin.isSelected()
                && chkPieceCniParent.isSelected()
                && !responsablesRattaches.isEmpty();

        if (dossierComplet) {
            badgeStatutDossierFinal.setStyle("-fx-background-color: #DCFCE7; -fx-text-fill: #166534; -fx-padding: 4 10; -fx-background-radius: 6; -fx-font-weight: bold;");
            badgeStatutDossierFinal.setText("STATUT : DOSSIER COMPLET (INSCRIT)");
        } else {
            badgeStatutDossierFinal.setStyle("-fx-background-color: #FEF3E2; -fx-text-fill: #92400E; -fx-padding: 4 10; -fx-background-radius: 6; -fx-font-weight: bold;");
            badgeStatutDossierFinal.setText("STATUT : PROVISOIRE (Pièces ou responsable à compléter)");
        }
    }

    private ResponsableTemporaire creerResponsableProvisoireParDefaut() {
        ResponsableTemporaire r = new ResponsableTemporaire();
        r.nom = "A_COMPLETER";
        r.prenom = "Responsable Provisoire";
        r.telephone = "+237 600000000";
        r.lienParente = "Tuteur légal";
        r.estPayeur = true;
        r.estContactUrgence = true;
        return r;
    }

    private void fermerModal() {
        arreterAutoSave();
        Stage stage = getStage();
        if (stage != null) stage.close();
    }

    private Stage getStage() {
        return (contenuEtape != null && contenuEtape.getScene() != null)
                ? (Stage) contenuEtape.getScene().getWindow()
                : null;
    }

    /* ============================================================
       CLASSES INTERNES
       ============================================================ */
    public static class ResponsableTemporaire {
        Parent parentExistant;
        String nom;
        String prenom;
        String telephone;
        String whatsapp;
        String profession;
        String email;
        String lienParente;
        String statutVie = "EN_VIE";
        int ordre = 1;
        boolean lienVerifie;
        boolean estResponsableLegal;
        boolean estPayeur;
        boolean estContactUrgence;
        boolean peutRecuperer;
        boolean recoitMessages;
        boolean recoitBulletins;

        static ResponsableTemporaire depuisLienExistant(ParentEleve l) {
            ResponsableTemporaire r = new ResponsableTemporaire();
            r.nom = "Parent rattaché";
            r.prenom = "(" + l.getIdParent() + ")";
            r.telephone = "Enregistré";
            r.lienParente = l.getLienParente();
            r.estResponsableLegal = l.isEstResponsableLegal();
            r.estPayeur = l.isEstResponsableFinancier();
            r.estContactUrgence = l.isEstContactUrgence();
            r.peutRecuperer = l.isPeutRecuperer();
            return r;
        }

        String resumerRoles() {
            List<String> roles = new ArrayList<>();
            if (estResponsableLegal) roles.add("Légal");
            if (estPayeur) roles.add("Payeur");
            if (estContactUrgence) roles.add("Urgence");
            if (peutRecuperer) roles.add("Récupération");
            if (recoitMessages) roles.add("SMS");
            return roles.isEmpty() ? "Aucun rôle" : String.join(" • ", roles);
        }
    }

    public static class LigneFraisTemporaire {
        String libelle;
        boolean obligatoire;
        BigDecimal montant;
        String echeance;

        public LigneFraisTemporaire(String libelle, boolean obligatoire, BigDecimal montant, String echeance) {
            this.libelle = libelle;
            this.obligatoire = obligatoire;
            this.montant = montant;
            this.echeance = echeance;
        }
    }
}