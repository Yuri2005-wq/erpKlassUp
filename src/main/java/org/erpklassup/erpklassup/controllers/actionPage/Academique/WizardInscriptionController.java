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
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;
import org.erpklassup.erpklassup.models.module2.AnneeScolaire;
import org.erpklassup.erpklassup.models.module2.Filiere;
import org.erpklassup.erpklassup.models.module2.Niveau;
import org.erpklassup.erpklassup.service.module2.AcademiqueService;
import org.erpklassup.erpklassup.service.module2.AnneeScolaireService;
import org.erpklassup.erpklassup.service.module2.ClasseService;
import javafx.util.StringConverter;
import java.util.function.Function;
import org.erpklassup.erpklassup.Database;
import org.erpklassup.erpklassup.dao.Academique.InscriptionDAO;
import org.erpklassup.erpklassup.dao.Academique.ParentDAO;
import org.erpklassup.erpklassup.dao.Academique.SanteEleveDAO;
import org.erpklassup.erpklassup.dto.BrouillonInscriptionDTO;
import org.erpklassup.erpklassup.dto.EleveLigne;
import org.erpklassup.erpklassup.dto.FiltreEleve;
import org.erpklassup.erpklassup.dto.ResponsableBrouillonDTO;
import org.erpklassup.erpklassup.models.Academique.*;
import org.erpklassup.erpklassup.models.module2.Classe;
import org.erpklassup.erpklassup.service.RBAC.AuditService;
import org.erpklassup.erpklassup.service.RBAC.SessionManager;
import org.erpklassup.erpklassup.service.Academique.*;
import org.erpklassup.erpklassup.util.*;
import org.kordamp.ikonli.javafx.FontIcon;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.Period;
import java.util.*;

import static org.erpklassup.erpklassup.util.ValidationUtil.*;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class WizardInscriptionController implements Initializable {

    /* ============================================================
       EN-TÊTE & INDICATEUR D'ÉTAPES (5 ÉTAPES)
       ============================================================ */
    @FXML private Label lblTitreWizard;
    @FXML private Label badgeModeInscription;
    @FXML private Label lblEtapeActuelle;
    @FXML private Label lblStatutBrouillon;

    @FXML private Circle circleEtape1, circleEtape2, circleEtape3, circleEtape4, circleEtape5;
    @FXML private Label numEtape1, numEtape2, numEtape3, numEtape4, numEtape5;
    @FXML private Label labelEtape1, labelEtape2, labelEtape3, labelEtape4, labelEtape5;
    @FXML private Region connecteur1, connecteur2, connecteur3, connecteur4;

    @FXML private StackPane contenuEtape;
    @FXML private ScrollPane scrollEtape1, scrollEtape2, scrollEtape3, scrollEtape4, scrollEtape5;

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
    @FXML private ImageView imgPhoto;
    @FXML private VBox photoPlaceholder;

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
    @FXML private ComboBox<AnneeScolaire> comboAnnee;
    @FXML private ComboBox<String> comboTypeInscription;
    @FXML private ComboBox<Niveau> comboNiveau;
    @FXML private ComboBox<Classe> comboClasse;
    @FXML private ComboBox<Filiere> comboFiliere;
    @FXML private ComboBox<String> comboRegime;
    @FXML private DatePicker dateInscription;
    @FXML private CheckBox chkTransportScolaire;
    @FXML private CheckBox chkCantine;

    @FXML private HBox bannerAlerteClasse;
    @FXML private Label lblAlerteClasse;

    /* ============================================================
       ÉTAPE 5 : PIÈCES & VALIDATION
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
    private static final int TOTAL_ETAPES = 5;
    private int etapeCourante = 1;

    private final EleveService eleveService = new EleveService();
    private final InscriptionService inscriptionService = new InscriptionService();
    private final ParentEleveService parentEleveService = new ParentEleveService();
    private final InscriptionTransactionService transactionService = new InscriptionTransactionService();
    private final AuditService auditService = new AuditService();
    private final ParentDAO parentDAO = new ParentDAO();
    private final InscriptionDAO inscriptionDAO = new InscriptionDAO();
    private final SanteEleveDAO santeEleveDAO = new SanteEleveDAO();

    private String idEcoleCourante;
    private String idUtilisateurCourant;
    private Runnable callbackRefresh;
    private String idAnneeARestaurer, idNiveauARestaurer, idFiliereARestaurer, idClasseARestaurer;

    // État métier
    private final AnneeScolaireService anneeService = new AnneeScolaireService();
    private final AcademiqueService academiqueService = new AcademiqueService();
    private final ClasseService classeService = new ClasseService();

    private List<Classe> toutesLesClasses = List.of();
    private boolean synchronisation = false;   // évite les boucles

    private boolean estAncienEleve = false;
    private boolean dossierProvisoireForce = false;
    private Eleve eleveSelectionne;
    private Parent parentSelectionneEnBase;
    private Path photoChoisie;              // fichier choisi par l'utilisateur (pas encore copié)
    private String photoPathEnregistree;    // chemin relatif de la copie déjà faite pour photoChoisie
    private final ObservableList<ResponsableTemporaire> responsablesRattaches = FXCollections.observableArrayList();
    private final ParentService parentService = new ParentService();  // ← Ajoute en haut de la classe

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
        configurerReferentiels();
        configurerValidationsChamps();
        configurerRecherchesPattern();
        configurerEtape1Identification();
        configurerEtape2Profil();
        configurerEtape3Famille();
        configurerEtape4Scolarite();
        configurerEtape5Validation(); // Étape fusionnée : Pièces + Récap
        configurerBoutonsNavigation();

        mettreAJourIndicateurEtapes(1);
        demarrerAutoSave();
    }

    public void initData(String idEcole, Runnable onRefresh) {
        this.idEcoleCourante = (idEcole != null) ? idEcole : SessionManager.getInstance().getIdEcoleCourante();
        this.callbackRefresh = onRefresh;
        chargerDonneesReferentielles();
        Platform.runLater(() -> {
            verifierBrouillonExistant();
        });
    }

    public void initDataPreRempli(String idEcole, Eleve eleveExistant, Parent parentExistant, Runnable onRefresh) {
        initData(idEcole, onRefresh);
        if (eleveExistant != null) selectionnerAncienEleve(eleveExistant);
        if (parentExistant != null) preRemplirParent(parentExistant);
    }

    /* ============================================================
       VÉRIFICATION BROUILLON EXISTANT
       ============================================================ */
    private void verifierBrouillonExistant() {
        BrouillonInscriptionDTO brouillon = BrouillonLocalUtil.charger(idEcoleCourante);
        if (brouillon == null) return;

        boolean continuer = AlertUtil.afficherConfirmation(
                "Brouillon détecté",
                "Un brouillon d'inscription a été trouvé sur cet ordinateur. Voulez-vous continuer ?\n"
                        + "(Si vous cliquez sur Annuler, le brouillon sera supprimé.)",
                getStage()
        );

        if (continuer) {
            reprendreBrouillonLocal(brouillon);
        } else {
            BrouillonLocalUtil.supprimer(idEcoleCourante);
        }
    }

    private void reprendreBrouillon(Inscription brouillon) {
        this.idInscriptionBrouillon = brouillon.getIdInscription();
        lblStatutBrouillon.setText("● Reprise du brouillon");

        eleveService.chargerAsync(idEcoleCourante, brouillon.getIdEleve(),
                optEleve -> Platform.runLater(() -> {
                    if (optEleve.isEmpty()) return;
                    Eleve eleve = optEleve.get();
                    this.eleveSelectionne = eleve;
                    preRemplirEleve(eleve);

                    chargerResponsablesExistants(eleve.getIdEleve());
                }),
                err -> {});
    }

    private void supprimerBrouillonDefinitivement(String idInscription) {
        new Thread(() -> {
            try (Connection conn = Database.getConnexion()) {
                conn.setAutoCommit(false);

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
        return "2026-2027"; // TODO : brancher sur AnneeScolaireService
    }

    /* ============================================================
       CHARGEMENT DES DONNÉES RÉFÉRENTIELLES
       ============================================================ */

    /* ============================================================
       INITIALISATIONS
       ============================================================ */
    private void initialiserListesNavigation() {
        panneauxEtapes = List.of(scrollEtape1, scrollEtape2, scrollEtape3, scrollEtape4, scrollEtape5);
        cerclesEtapes = List.of(circleEtape1, circleEtape2, circleEtape3, circleEtape4, circleEtape5);
        numerosEtapes = List.of(numEtape1, numEtape2, numEtape3, numEtape4, numEtape5);
        labelsEtapes = List.of(labelEtape1, labelEtape2, labelEtape3, labelEtape4, labelEtape5);
        connecteursEtapes = List.of(connecteur1, connecteur2, connecteur3, connecteur4);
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

        dateInscription.setValue(LocalDate.now());
        txtNationalite.setText("Camerounaise");
    }

    private void configurerValidationsChamps() {
        forcerMajuscules(txtNom);
        forcerCasseTitre(txtPrenom);
        forcerMajuscules(txtNomParent);
        forcerCasseTitre(txtPrenomParent);
        forcerDatePassee(dateNaissance);
        forcerDatePassee(dateDelivranceActe);
        trimAuBlur(txtNom);
        trimAuBlur(txtPrenom);
        trimAuBlur(txtTelephoneParent);
    }

    private void configurerRecherchesPattern() {
        if (txtRechercheEleve != null) {
            RechercheUtil.configurer(txtRechercheEleve, btnClearSearch, this::executerRechercheEleve);
        }
        if (btnRechercherEleve != null) {
            btnRechercherEleve.setOnAction(e -> executerRechercheEleve());
        }

        // ✅ Ajout : vider les résultats ET le formulaire quand on clear la recherche élève
        btnClearSearch.setOnAction(e -> {
            txtRechercheEleve.clear();
            boxResultatsEleves.setVisible(false);
            boxResultatsEleves.setManaged(false);
            listResultatsEleves.getItems().clear();
            reinitialiserFormulaireEleve();  // ← LA CLÉ
        });

        // Pareil pour la recherche parent
        if (txtRechercheParent != null) {
            RechercheUtil.configurer(txtRechercheParent, btnClearSearchParent, this::executerRechercheParent);
        }

        btnClearSearchParent.setOnAction(e -> {
            txtRechercheParent.clear();
            masquerResultatsParents();
            viderFormulaireResponsable();
            boxFormulaireResponsable.setVisible(false);
            boxFormulaireResponsable.setManaged(false);
            parentSelectionneEnBase = null;
        });
    }

    private void executerRechercheEleve() {
        String requete = txtRechercheEleve.getText();
        if (requete == null || requete.trim().length() < 2 || idEcoleCourante == null) {
            boxResultatsEleves.setVisible(false);
            boxResultatsEleves.setManaged(false);
            return;
        }

        FiltreEleve filtre = new FiltreEleve(
                idEcoleCourante, null, null, null, null, requete.trim(), 1, 15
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
            masquerResultatsParents();
            return;
        }

        parentService.rechercherAsync(idEcoleCourante, requete.trim(),
                resultats -> Platform.runLater(() -> {
                    if (resultats == null || resultats.isEmpty()) {
                        masquerResultatsParents();
                        return;
                    }
                    // ✅ Mise à jour de l'affichage pour montrer le nom ET le téléphone
                    listResultatsParents.setCellFactory(lv -> new ListCell<>() {
                        @Override
                        protected void updateItem(Parent p, boolean empty) {
                            super.updateItem(p, empty);
                            if (empty || p == null) {
                                setText(null); setGraphic(null);
                            } else {
                                HBox row = new HBox(10);
                                row.setAlignment(Pos.CENTER_LEFT);
                                FontIcon icon = new FontIcon("fth-user");
                                icon.setIconSize(18);
                                icon.getStyleClass().add("icon-orange");

                                VBox v = new VBox(2);
                                Label nom = new Label(p.getNomComplet());
                                nom.setStyle("-fx-font-weight: bold; -fx-text-fill: #16213A;");
                                Label tel = new Label(p.getTelephone() != null ? p.getTelephone() : "—");
                                tel.setStyle("-fx-text-fill: #64748B; -fx-font-size: 12px;");

                                v.getChildren().addAll(nom, tel);
                                row.getChildren().addAll(icon, v);
                                setGraphic(row);
                            }
                        }
                    });
                    listResultatsParents.setItems(FXCollections.observableArrayList(resultats));
                    listResultatsParents.setVisible(true);
                    listResultatsParents.setManaged(true);
                }),
                err -> Platform.runLater(() -> {
                    masquerResultatsParents();
                })
        );
    }

    /* ============================================================
       AUTO-SAVE
       ============================================================ */
    private void demarrerAutoSave() {
        autoSaveTimeline = new Timeline(new KeyFrame(Duration.seconds(30), e -> {
            if (etapeCourante >= 2 && formulaireEstSuffisammentRempli()) {
                sauvegarderBrouillonLocal(true);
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
        Eleve eleve = eleveSelectionne;
        if (eleve == null) {
            eleve = new Eleve();
            eleve.setIdEleve(null);
            eleve.setVersion(null);
        }
        eleve.setIdEcole(idEcoleCourante);
        eleve.setMatricule(txtMatricule.getText().trim());
        eleve.setNom(txtNom.getText() != null ? txtNom.getText().trim() : "");
        eleve.setPrenom(txtPrenom.getText() != null ? txtPrenom.getText().trim() : "");
        eleve.setSexe(comboSexe.getValue());
        eleve.setDateNaissance(dateNaissance.getValue());
        eleve.setLieuNaissance(txtLieuNaissance.getText());
        eleve.setNationalite(txtNationalite.getText());
        if (eleve.getDateInscription() == null) {
            eleve.setDateInscription(dateInscription.getValue() != null ? dateInscription.getValue() : LocalDate.now());
        }
        eleve.setSituationFamiliale(comboSituationFamiliale.getValue());
        eleve.setNumeroActeNaissance(txtNumActeNaissance.getText());
        eleve.setCentreEtatCivil(txtCentreEtatCivil.getText());
        eleve.setNumeroJugementSupletif(chkJugementSuppletif.isSelected()
                ? texteOuNull(txtJugementSuppletif.getText()) : null);
        eleve.setAdresse(txtQuartier.getText());
        eleve.setAncienneEcole(txtEcoleOrigine.getText());
        eleve.setStatusEleve("Actif");

        if (photoChoisie != null) {
            try {
                // Générer l'UUID AVANT la photo → même id pour photo et élève
                if (eleve.getIdEleve() == null) {
                    eleve.setIdEleve(java.util.UUID.randomUUID().toString());
                }
                if (photoPathEnregistree == null) {
                    photoPathEnregistree = PhotoStorage.enregistrerPhotoEleve(
                            idEcoleCourante,
                            eleve.getIdEleve(),
                            eleve.getNom(),
                            eleve.getPrenom(),
                            photoChoisie);
                }
                eleve.setPhotoPath(photoPathEnregistree);
            } catch (IOException ex) {
                throw new IllegalStateException("Impossible d'enregistrer la photo : " + ex.getMessage(), ex);
            }
        }
        return eleve;
    }

    private Parent construireParentDepuisFormulaire(ResponsableTemporaire resp) {
        if (resp.parentExistant != null) {
            resp.parentModifie |= appliquerSaisie(resp.parentExistant, resp);
            return resp.parentExistant;
        }

        Parent parent = new Parent();
        parent.setIdParent(null);
        parent.setVersion(null);
        parent.setEstActif(true);
        parent.setIdEcole(idEcoleCourante);
        parent.setNom(resp.nom);
        parent.setPrenom(resp.prenom);
        parent.setTelephone(resp.telephone);
        parent.setWhatsapp(resp.whatsapp);
        parent.setProfession(resp.profession);
        parent.setEmail(resp.email);
        return parent;
    }

    private ParentEleve construireLienDepuisFormulaire(Eleve eleve, Parent parent, ResponsableTemporaire resp) {
        ParentEleve lien = resp.lienExistant;
        if (lien == null) {
            lien = new ParentEleve();
            lien.setIdParentEleve(null);
            lien.setVersion(null);
        }
//        ParentEleve lien = new ParentEleve();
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
        ins.setIdInscription(null);
        ins.setVersion(null);
        ins.setIdEcole(idEcoleCourante);
        ins.setIdEleve(eleve.getIdEleve());

        AnneeScolaire annee = comboAnnee.getValue();
        Classe classe = comboClasse.getValue();
        Niveau niveau = comboNiveau.getValue();
        Filiere filiere = comboFiliere.getValue();

        ins.setIdAnnee(annee != null ? annee.getId() : null);
        ins.setIdClasse(classe != null ? classe.getId() : null);
        ins.setIdNiveauDemande(niveau != null ? niveau.getId() : (classe != null ? classe.getIdNiveau() : null));
        ins.setIdFiliereDemandee(filiere != null ? filiere.getId() : (classe != null ? classe.getIdFiliere() : null));

        ins.setTypeInscription(comboTypeInscription.getValue());
        ins.setCanalInscription("PRESENTIEL");
        ins.setDateInscription(dateInscription.getValue() != null
                ? dateInscription.getValue().atTime(LocalTime.now().withNano(0))
                : LocalDateTime.now());
        ins.setValidePar(idUtilisateurCourant);

        ins.setRegime(comboRegime.getValue() != null ? comboRegime.getValue() : "EXTERNE");
        ins.setTransportScolaire(chkTransportScolaire.isSelected());
        ins.setCantine(chkCantine.isSelected());
        ins.setNumeroExeat(texteOuNull(txtNumeroExeat.getText()));
        ins.setMotifTransfert(texteOuNull(txtMotifTransfert.getText()));
        ins.setDateDelivranceActe(dateDelivranceActe.getValue());
        return ins;
    }

    private boolean formulaireEstSuffisammentRempli() {
        return txtNom.getText() != null && !txtNom.getText().isBlank()
                && txtPrenom.getText() != null && !txtPrenom.getText().isBlank()
                && txtMatricule.getText() != null && !txtMatricule.getText().isBlank();
    }

    /* ============================================================
       CONSTRUCTION DE LA DEMANDE POUR LE SERVICE TRANSACTIONNEL
       ============================================================ */
    private InscriptionTransactionService.DemandeInscription construireDemande() {
        Eleve eleve = construireEleveDepuisFormulaire();
        List<InscriptionTransactionService.Responsable> responsables = new ArrayList<>();
        for (ResponsableTemporaire resp : responsablesRattaches) {
            Parent parent = construireParentDepuisFormulaire(resp);
            ParentEleve lien = construireLienDepuisFormulaire(eleve, parent, resp);
            InscriptionTransactionService.OrigineResponsable origine =
                    (resp.parentExistant != null && !resp.parentModifie)
                            ? InscriptionTransactionService.OrigineResponsable.PARENT_EXISTANT
                            : InscriptionTransactionService.OrigineResponsable.PARENT_SAISI;
            responsables.add(new InscriptionTransactionService.Responsable(origine, parent, lien));
        }
        Inscription inscription = construireInscriptionDepuisFormulaire(eleve);

        // --- SANTÉ ---
        SanteEleve sante = new SanteEleve();
        sante.setGroupeSanguin(comboGroupeSanguin.getValue());
        sante.setAllergies(txtAllergies.getText());
        sante.setMaladiesChroniques(txtMaladiesChroniques.getText());
        sante.setUrgenceNom(txtUrgenceNom.getText());
        sante.setUrgenceTelephone(txtUrgenceTel.getText());

        boolean mettreAJour = eleveSelectionne != null && eleve.getIdEleve() != null;

        // --- PIÈCES MANQUANTES ---
        List<String> piecesManquantes = new ArrayList<>();
        if (!chkPieceActeNaissance.isSelected()) piecesManquantes.add("Acte de naissance");
        if (!chkPiecePhotos.isSelected()) piecesManquantes.add("Photos d'identité");
        if (!chkPieceBulletin.isSelected()) piecesManquantes.add("Bulletin / Certificat de scolarité");
        if (!chkPieceCniParent.isSelected()) piecesManquantes.add("CNI du responsable");

        return new InscriptionTransactionService.DemandeInscription(
                eleve, mettreAJour, responsables, inscription,
                dossierProvisoireForce, piecesManquantes, sante
        );
    }

    /* ============================================================
       SAUVEGARDE BROUILLON (Utilise le service transactionnel)
       ============================================================ */
    /**
     * Sauvegarde l'état actuel du formulaire dans un fichier JSON local.
     * Cette méthode ne touche JAMAIS à la base de données.
     *
     * @param silencieux Si true, n'affiche pas de toast de succès (utilisé par l'auto-save).
     */
    private void sauvegarderBrouillonLocal(boolean silencieux) {
        // 1. Vérification minimale : on ne sauvegarde que si l'élève a un début d'identité
        if (!formulaireEstSuffisammentRempli()) {
            if (!silencieux) {
                AlertUtil.afficherAvertissement("Formulaire incomplet",
                        "Renseignez au moins le nom, prénom et matricule pour enregistrer un brouillon.",
                        getStage());
            }
            return;
        }

        try {
            // 2. Création du DTO
            BrouillonInscriptionDTO dto = new BrouillonInscriptionDTO();

            // --- ÉLÈVE (Identité) ---
            dto.nom = txtNom.getText();
            dto.prenom = txtPrenom.getText();
            dto.sexe = comboSexe.getValue();
            dto.dateNaissance = dateNaissance.getValue() != null ? dateNaissance.getValue().toString() : null; // ISO-8601
            dto.lieuNaissance = txtLieuNaissance.getText();
            dto.matricule = txtMatricule.getText();
            dto.nationalite = txtNationalite.getText();
            dto.quartier = txtQuartier.getText();
            dto.situationFamiliale = comboSituationFamiliale.getValue();

            // --- ÉLÈVE (État civil) ---
            dto.numeroActeNaissance = txtNumActeNaissance.getText();
            dto.centreEtatCivil = txtCentreEtatCivil.getText();
            dto.jugementSuppletif = chkJugementSuppletif.isSelected();
            dto.numeroJugementSuppletif = txtJugementSuppletif.getText();
            dto.dateDelivranceActe = dateDelivranceActe.getValue() != null ? dateDelivranceActe.getValue().toString() : null;

            // --- ÉLÈVE (Santé) ---
            dto.groupeSanguin = comboGroupeSanguin.getValue();
            dto.urgenceNom = txtUrgenceNom.getText();
            dto.urgenceTel = txtUrgenceTel.getText();
            dto.allergies = txtAllergies.getText();
            dto.maladiesChroniques = txtMaladiesChroniques.getText();
            dto.alerteSante = chkAlerteSante.isSelected();

            // --- INSCRIPTION (Scolarité) ---
            dto.idAnnee = comboAnnee.getValue() != null ? comboAnnee.getValue().getId() : null;
            dto.idNiveauDemande = comboNiveau.getValue() != null ? comboNiveau.getValue().getId() : null;
            dto.idClasse = comboClasse.getValue() != null ? comboClasse.getValue().getId() : null;
            dto.typeInscription = comboTypeInscription.getValue();
            dto.idFiliere = comboFiliere.getValue() != null ? comboFiliere.getValue().getId() : null;
            dto.regime = comboRegime.getValue();
            dto.dateInscription = dateInscription.getValue() != null ? dateInscription.getValue().toString() : null;
            dto.transportScolaire = chkTransportScolaire.isSelected();
            dto.cantine = chkCantine.isSelected();

            // --- RESPONSABLES (Famille) ---
            dto.responsables = new ArrayList<>();
            for (ResponsableTemporaire r : responsablesRattaches) {
                // On crée un sous-DTO pour chaque responsable
                ResponsableBrouillonDTO dtoR = new ResponsableBrouillonDTO();
                dtoR.nom = r.nom;
                dtoR.prenom = r.prenom;
                dtoR.telephone = r.telephone;
                dtoR.whatsapp = r.whatsapp;
                dtoR.profession = r.profession;
                dtoR.email = r.email;
                dtoR.lienParente = r.lienParente;
                dtoR.statutVie = r.statutVie;
                dtoR.ordre = r.ordre;
                dtoR.lienVerifie = r.lienVerifie;
                dtoR.estResponsableLegal = r.estResponsableLegal;
                dtoR.estPayeur = r.estPayeur;
                dtoR.estContactUrgence = r.estContactUrgence;
                dtoR.peutRecuperer = r.peutRecuperer;
                dtoR.recoitMessages = r.recoitMessages;
                dtoR.recoitBulletins = r.recoitBulletins;

                // On garde l'ID du parent s'il existe déjà en base
                dtoR.idParentExistant = r.parentExistant != null ? r.parentExistant.getIdParent() : null;

                dto.responsables.add(dtoR);
            }

            // --- ÉTAT DU WIZARD ---
            dto.etapeCourante = this.etapeCourante;
            dto.idInscriptionBrouillon = this.idInscriptionBrouillon; // On garde l'ID s'il y en avait un
            dto.estAncienEleve = this.estAncienEleve;
            dto.idEleveSelectionne = this.eleveSelectionne != null ? this.eleveSelectionne.getIdEleve() : null;

            // 3. Sérialisation et écriture du fichier
            BrouillonLocalUtil.sauvegarder(dto, idEcoleCourante);

            // 4. Feedback visuel
            lblStatutBrouillon.setText("● Brouillon local enregistré à "
                    + LocalDateTime.now().toLocalTime().withNano(0));

            if (!silencieux) {
                ToastNotification.succes(getStage(), "Brouillon enregistré localement (sans BDD).");
            }

        } catch (Exception e) {
            System.err.println("Erreur de sérialisation du brouillon : " + e.getMessage());
            if (!silencieux) {
                AlertUtil.afficherErreur("Erreur brouillon",
                        "Impossible de sauvegarder le brouillon localement : " + e.getMessage(),
                        getStage());
            }
        }
    }

    /* ============================================================
       VALIDATION FINALE (Utilise le service transactionnel)
       ============================================================ */
    private void validerInscriptionFinaleAtomique() {
        btnTerminer.setDisable(true);

        final InscriptionTransactionService.DemandeInscription demande;
        try {
            demande = construireDemande();
        } catch (RuntimeException ex) {
            btnTerminer.setDisable(false);
            AlertUtil.afficherErreur("Échec inscription", ex.getMessage(), getStage());
            return;
        }
        if (idInscriptionBrouillon != null) {
            demande.inscription().setIdInscription(idInscriptionBrouillon);
        }

        transactionService.confirmerAsync(demande,
                resultat -> Platform.runLater(() -> {
                    arreterAutoSave();
                    BrouillonLocalUtil.supprimer(idEcoleCourante);
                    auditService.tracerActionAsync("ACADEMIQUE", "INSCRIPTION_ELEVE",
                            "Inscription : " + demande.eleve().getNomComplet()
                                    + " [" + demande.eleve().getMatricule() + "]");
                    ToastNotification.succes(getStage(), "Inscription enregistrée avec succès !");
                    if (callbackRefresh != null) callbackRefresh.run();
                    fermerModal();
                }),
                err -> Platform.runLater(() -> {
                    btnTerminer.setDisable(false);
                    AlertUtil.afficherErreur("Échec inscription", err.getMessage(), getStage());
                })
        );
    }

    /* ============================================================
       NAVIGATION
       ============================================================ */
    private void configurerBoutonsNavigation() {
        btnSuivant.setOnAction(e -> {
            if (validerEtapeCourante()) {
                sauvegarderBrouillonLocal(true);
                allerAEtape(etapeCourante + 1, true);
            }
        });

        btnPrecedent.setOnAction(e -> {
            if (etapeCourante > 1) allerAEtape(etapeCourante - 1, false);
        });

        btnSauvegarderBrouillon.setOnAction(e -> sauvegarderBrouillonLocal(false));

        btnAnnuler.setOnAction(e -> {
            boolean aDesDonnees = formulaireEstSuffisammentRempli();

            if (aDesDonnees) {
                int choix = AlertUtil.afficherChoixTriple(
                        "Fermer l'assistant",
                        "Vous avez commencé à remplir un dossier.\n\nQue souhaitez-vous faire ?",
                        getStage(),
                        "Enregistrer et fermer",   // Bouton 0 (Vert)
                        "Abandonner et supprimer", // Bouton 1 (Rouge)
                        "Continuer la saisie"      // Bouton 2 (Neutre)
                );

                if (choix == 0) {
                    sauvegarderBrouillonLocal(false);
                    fermerModal();
                } else if (choix == 1) {
                    BrouillonLocalUtil.supprimer(idEcoleCourante);
                    ToastNotification.succes(getStage(), "Brouillon supprimé.");
                    fermerModal();
                }
                // Si choix == 2, on ne fait rien (la fenêtre reste ouverte)

            } else {
                // Aucune donnée, on ferme direct
                fermerModal();
            }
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
                if (comboAnnee.getValue() == null) {
                    AlertUtil.afficherAvertissement("Année requise", "Veuillez sélectionner l'année scolaire.", owner);
                    comboAnnee.requestFocus();
                    yield false;
                }
                if (comboClasse.getValue() == null) {
                    AlertUtil.afficherAvertissement("Classe requise", "Veuillez sélectionner la classe.", owner);
                    comboClasse.requestFocus();
                    yield false;
                }
                yield true;
            }
            default -> true;
        };
    }

    /* ============================================================
       ÉTAPE 1 : IDENTIFICATION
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

        chargerResponsablesExistants(eleve.getIdEleve());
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

        photoChoisie = null;
        photoPathEnregistree = null;
        afficherPhoto(PhotoStorage.charger(eleve.getPhotoPath()));
        chargerSanteExistante(eleve);
    }

    private void genererMatriculeProvisoire() {
        if (txtMatricule.getText() == null || txtMatricule.getText().isBlank()) {
            String matricule = PersonnelUtils.genererMatriculeEleve(idEcoleCourante);
            txtMatricule.setText(matricule);
        }
    }

    /* ============================================================
       ÉTAPE 2 : PROFIL ÉLÈVE
       ============================================================ */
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

        btnChoisirPhoto.setOnAction(e -> choisirPhoto());
        afficherPhoto(null);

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
        btnChoisirPhoto.setDisable(lectureSeule);
    }

    /* ============================================================
       ÉTAPE 3 : FAMILLE
       ============================================================ */
    private void configurerEtape3Famille() {

        // Affichage des résultats parent
        listResultatsParents.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Parent p, boolean empty) {
                super.updateItem(p, empty);
                if (empty || p == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }

                HBox row = new HBox(10);
                row.setAlignment(Pos.CENTER_LEFT);

                // Icône
                FontIcon icon = new FontIcon("fth-user");
                icon.setIconSize(18);
                icon.getStyleClass().add("icon-orange");

                // Texte
                VBox v = new VBox(2);
                Label nom = new Label(p.getNomComplet() != null ? p.getNomComplet() : (p.getNom() + " " + p.getPrenom()));
                nom.setStyle("-fx-font-weight: bold; -fx-text-fill: #16213A;");
                Label tel = new Label(p.getTelephone() != null ? p.getTelephone() : "—");
                tel.setStyle("-fx-text-fill: #64748B; -fx-font-size: 12px;");
                v.getChildren().addAll(nom, tel);

                row.getChildren().addAll(icon, v);
                setGraphic(row);
            }
        });

// Au clic sur un résultat : pré-remplir le formulaire
        listResultatsParents.getSelectionModel().selectedItemProperty().addListener((obs, ancien, selected) -> {
            if (selected == null) return;
            // Hors de l'événement de sélection : on remplit le formulaire, puis on remplace la liste.
            Platform.runLater(() -> {
                preRemplirParent(selected);
                masquerResultatsParents();
            });
        });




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
        if (resp.ordre == 1 && responsablesRattaches.stream().anyMatch(r -> r.ordre == 1)) {
            AlertUtil.afficherAvertissement("Contact principal déjà défini",
                    "Un responsable a déjà l'ordre 1. Choisissez l'ordre 2, 3 ou 4.", owner);
            return;
        }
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
        parentSelectionneEnBase = null;   // sinon le prochain parent saisi serait confondu avec celui-ci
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
                    ? "Mode Provisoire activé (responsable à compléter sous 30j)"
                    : "Aucun responsable rattaché");
            return dossierProvisoireForce;
        }
        if (!aPayeur || !aUrgence) {
            lblCoherenceFamille.setStyle("-fx-text-fill: #F5A524; -fx-font-size: 12px; -fx-font-weight: bold;");
            lblCoherenceFamille.setText("Vérifiez qu'un payeur et un contact d'urgence sont cochés");
            return false;
        }
        lblCoherenceFamille.setStyle("-fx-text-fill: #16A34A; -fx-font-size: 12px; -fx-font-weight: bold;");
        lblCoherenceFamille.setText("Payeur et contact d'urgence définis");
        return true;
    }

    private String normaliserTelephoneCameroun(String tel) {
        if (tel == null) return "";
        String digits = tel.replaceAll("[^0-9]", "");
        if (digits.startsWith("237") && digits.length() == 12) digits = digits.substring(3);
        return digits.length() == 9 ? "+237 " + digits : tel.trim();
    }

    /* ============================================================
       ÉTAPE 4 : SCOLARITÉ
       ============================================================ */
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

    /* ============================================================
       ÉTAPE 5 : PIÈCES & VALIDATION
       ============================================================ */
    private void configurerEtape5Validation() {
        List<CheckBox> pieces = List.of(chkPieceActeNaissance, chkPiecePhotos, chkPieceBulletin, chkPieceMedical, chkPieceCniParent);
        pieces.forEach(chk -> chk.selectedProperty().addListener((obs, o, n) -> mettreAJourStatutDossierFinal()));
    }

    private void preparerAffichageEtape5() {
        AnneeScolaire annee = comboAnnee.getValue();

        recapEleveNom.setText((txtNom.getText() + " " + txtPrenom.getText()).trim());
        recapEleveMatricule.setText(txtMatricule.getText());

        Classe classe = comboClasse.getValue();
        recapClasse.setText((annee != null ? annee.getLibelle() : "-") + " - "
                + (classe != null ? classe.getNomClasse() : "Non affectée"));        recapTypeRegime.setText(comboTypeInscription.getValue() + " / " + comboRegime.getValue());

        responsablesRattaches.stream().filter(r -> r.estPayeur).findFirst().ifPresentOrElse(p -> {
            recapTuteurNom.setText(p.nom + " " + p.prenom + " (" + p.lienParente + ")");
            recapTuteurTel.setText(p.telephone);
        }, () -> {
            recapTuteurNom.setText("À compléter (Provisoire)");
            recapTuteurTel.setText("—");
        });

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
        ParentEleve lienExistant;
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
        boolean parentModifie;

        //        static ResponsableTemporaire depuisLienExistant(ParentEleve l) {
//            ResponsableTemporaire r = new ResponsableTemporaire();
//            r.nom = "Parent rattaché";
//            r.prenom = "(" + l.getIdParent() + ")";
//            r.telephone = "Enregistré";
//            r.lienParente = l.getLienParente();
//            r.estResponsableLegal = l.isEstResponsableLegal();
//            r.estPayeur = l.isEstResponsableFinancier();
//            r.estContactUrgence = l.isEstContactUrgence();
//            r.peutRecuperer = l.isPeutRecuperer();
//            return r;
//        }
        static ResponsableTemporaire depuisLienExistant(ParentEleve l, Parent p) {
            ResponsableTemporaire r = new ResponsableTemporaire();
            r.lienExistant = l;
            r.parentExistant = p;
            r.nom = p != null && p.getNom() != null ? p.getNom() : "Parent rattaché";
            r.prenom = p != null && p.getPrenom() != null ? p.getPrenom() : "";
            r.telephone = p != null && p.getTelephone() != null ? p.getTelephone() : "";
            r.whatsapp = p != null ? p.getWhatsapp() : null;
            r.profession = p != null ? p.getProfession() : null;
            r.email = p != null ? p.getEmail() : null;
            r.lienParente = l.getLienParente();
            r.ordre = l.isEstContactPrincipal() ? 1 : 2;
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

    private void reinitialiserFormulaireEleve() {
        // Remettre tous les champs à zéro
        txtNom.clear();
        txtPrenom.clear();
        comboSexe.getSelectionModel().clearSelection();
        comboSousSysteme.getSelectionModel().clearSelection();
        dateNaissance.setValue(null);
        txtLieuNaissance.clear();
        txtMatricule.clear();
        txtNationalite.setText("Camerounaise");
        txtQuartier.clear();
        comboSituationFamiliale.getSelectionModel().clearSelection();
        txtNumActeNaissance.clear();
        txtCentreEtatCivil.clear();
        dateDelivranceActe.setValue(null);
        chkJugementSuppletif.setSelected(false);
        txtJugementSuppletif.clear();
        comboGroupeSanguin.getSelectionModel().clearSelection();
        txtUrgenceNom.clear();
        txtUrgenceTel.clear();
        txtAllergies.clear();
        txtMaladiesChroniques.clear();

        txtEcoleOrigine.clear();
        txtNumeroExeat.clear();
        txtMotifTransfert.clear();
        photoChoisie = null;
        photoPathEnregistree = null;
        afficherPhoto(null);
        parentSelectionneEnBase = null;

        // Réinitialiser les drapeaux
        this.estAncienEleve = false;
        this.eleveSelectionne = null;
        this.idInscriptionBrouillon = null;

        // Réinitialiser le badge
        badgeModeInscription.setText("NOUVELLE INSCRIPTION");
        comboTypeInscription.setValue("NOUVELLE");

        // Cacher les alertes
        bannerAlerteIdentification.setVisible(false);
        bannerAlerteIdentification.setManaged(false);
        gridInfosTransfert.setVisible(false);
        gridInfosTransfert.setManaged(false);

        // Vider les responsables
        responsablesRattaches.clear();
        verifierCoherenceFamille();

        // Revenir à l'étape 1
        if (etapeCourante != 1) {
            allerAEtape(1, false);
        }
    }



    private void reprendreBrouillonLocal(org.erpklassup.erpklassup.dto.BrouillonInscriptionDTO dto) {
        if (dto == null) return;
        try {
            // Identité
            txtNom.setText(dto.nom);
            txtPrenom.setText(dto.prenom);
            if (dto.sexe != null) comboSexe.setValue(dto.sexe);
            if (dto.dateNaissance != null) dateNaissance.setValue(LocalDate.parse(dto.dateNaissance));
            txtLieuNaissance.setText(dto.lieuNaissance);
            txtMatricule.setText(dto.matricule);
            txtNationalite.setText(dto.nationalite);
            txtQuartier.setText(dto.quartier);
            if (dto.situationFamiliale != null) comboSituationFamiliale.setValue(dto.situationFamiliale);

            // État civil
            txtNumActeNaissance.setText(dto.numeroActeNaissance);
            txtCentreEtatCivil.setText(dto.centreEtatCivil);
            chkJugementSuppletif.setSelected(dto.jugementSuppletif);
            txtJugementSuppletif.setText(dto.numeroJugementSuppletif);
            if (dto.dateDelivranceActe != null) dateDelivranceActe.setValue(LocalDate.parse(dto.dateDelivranceActe));

            // Santé
            if (dto.groupeSanguin != null) comboGroupeSanguin.setValue(dto.groupeSanguin);
            txtUrgenceNom.setText(dto.urgenceNom);
            txtUrgenceTel.setText(dto.urgenceTel);
            txtAllergies.setText(dto.allergies);
            txtMaladiesChroniques.setText(dto.maladiesChroniques);
            chkAlerteSante.setSelected(dto.alerteSante);

            // Inscription
            // Inscription : les listes arrivent en asynchrone, on mémorise les identifiants
            idAnneeARestaurer = dto.idAnnee;
            idNiveauARestaurer = dto.idNiveauDemande;
            idFiliereARestaurer = dto.idFiliere;
            idClasseARestaurer = dto.idClasse;
            if (dto.typeInscription != null) comboTypeInscription.setValue(dto.typeInscription);
            if (dto.regime != null) comboRegime.setValue(dto.regime);
            if (dto.dateInscription != null) dateInscription.setValue(LocalDate.parse(dto.dateInscription));
            chkTransportScolaire.setSelected(dto.transportScolaire);
            chkCantine.setSelected(dto.cantine);
            appliquerRestaurations();

            if (dto.idClasse != null) {
                Platform.runLater(() -> comboClasse.getItems().stream()
                        .filter(c -> c.getIdClasse().equals(dto.idClasse))
                        .findFirst()
                        .ifPresent(comboClasse::setValue));
            }

            responsablesRattaches.clear();
            boolean ancienAvecDossier = dto.estAncienEleve && dto.idEleveSelectionne != null;
            if (ancienAvecDossier) {
                eleveService.chargerAsync(idEcoleCourante, dto.idEleveSelectionne,
                        opt -> Platform.runLater(() -> opt.ifPresent(e -> this.eleveSelectionne = e)),
                        err -> {});
                chargerResponsablesExistants(dto.idEleveSelectionne);
            } else if (dto.responsables != null) {
                for (ResponsableBrouillonDTO r : dto.responsables) {
                    ResponsableTemporaire resp = new ResponsableTemporaire();
                    resp.nom = r.nom;
                    resp.prenom = r.prenom;
                    resp.telephone = r.telephone;
                    resp.whatsapp = r.whatsapp;
                    resp.profession = r.profession;
                    resp.email = r.email;
                    resp.lienParente = r.lienParente;
                    resp.statutVie = r.statutVie;
                    resp.ordre = r.ordre;
                    resp.lienVerifie = r.lienVerifie;
                    resp.estResponsableLegal = r.estResponsableLegal;
                    resp.estPayeur = r.estPayeur;
                    resp.estContactUrgence = r.estContactUrgence;
                    resp.peutRecuperer = r.peutRecuperer;
                    resp.recoitMessages = r.recoitMessages;
                    resp.recoitBulletins = r.recoitBulletins;
                    responsablesRattaches.add(resp);
                }
            }

            tableResponsablesRattaches.refresh();
            verifierCoherenceFamille();

            // État du wizard
            this.idInscriptionBrouillon = dto.idInscriptionBrouillon;
            this.estAncienEleve = dto.estAncienEleve;
            if (dto.etapeCourante > 1) {
                mettreAJourIndicateurEtapes(dto.etapeCourante);
                this.etapeCourante = dto.etapeCourante;
                switch (dto.etapeCourante) {
                    case 2 -> preparerAffichageEtape2();
                    case 4 -> preparerAffichageEtape4();
                    case 5 -> preparerAffichageEtape5();
                }
                for (int i = 0; i < panneauxEtapes.size(); i++) {
                    boolean visible = (i + 1) == dto.etapeCourante;
                    panneauxEtapes.get(i).setVisible(visible);
                    panneauxEtapes.get(i).setManaged(visible);
                }
            }

            badgeModeInscription.setText("REPRISE BROUILLON LOCAL");
            lblStatutBrouillon.setText("● Brouillon local restauré");
        } catch (Exception e) {
            System.err.println("Erreur restauration brouillon : " + e.getMessage());
            AlertUtil.afficherErreur("Erreur", "Impossible de restaurer le brouillon : " + e.getMessage(), getStage());
        }
    }

    private void effacerBrouillonLocal() {
        org.erpklassup.erpklassup.util.BrouillonLocalUtil.supprimer(idEcoleCourante);
        lblStatutBrouillon.setText("● Aucun brouillon");
    }

    private void chargerResponsablesExistants(String idEleve) {
        parentEleveService.listerParEleveAsync(idEcoleCourante, idEleve,
                liens -> {
                    Thread t = new Thread(() -> {
                        List<ResponsableTemporaire> charges = new ArrayList<>();
                        for (ParentEleve l : liens) {
                            Parent p = parentDAO.findById(l.getIdParent()).orElse(null);
                            charges.add(ResponsableTemporaire.depuisLienExistant(l, p));
                        }
                        Platform.runLater(() -> {
                            responsablesRattaches.setAll(charges);
                            verifierCoherenceFamille();
                        });
                    }, "charger-responsables");
                    t.setDaemon(true);
                    t.start();
                },
                err -> Platform.runLater(() ->
                        ToastNotification.erreur(getStage(), "Chargement des responsables : " + err.getMessage())));
    }


    /* ============================================================
       PHOTO, SANTÉ ET OUTILS DE SAISIE
       ============================================================ */
    private static String texteOuNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private void choisirPhoto() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Choisir la photo de l'élève");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg"));
        File f = fc.showOpenDialog(getStage());
        if (f == null) return;
        if (f.length() > PhotoStorage.TAILLE_MAX_OCTETS) {
            AlertUtil.afficherAvertissement("Photo trop volumineuse", "La photo ne doit pas dépasser 2 Mo.", getStage());
            return;
        }
        Image apercu = new Image(f.toURI().toString(), 240, 240, true, true);
        if (apercu.isError()) {
            AlertUtil.afficherAvertissement("Photo illisible", "Ce fichier n'est pas une image valide.", getStage());
            return;
        }
        photoChoisie = f.toPath();
        photoPathEnregistree = null;
        afficherPhoto(apercu);
    }

    private void afficherPhoto(Image image) {
        boolean present = image != null && !image.isError();
        imgPhoto.setImage(present ? image : null);
        imgPhoto.setVisible(present);
        imgPhoto.setManaged(present);
        photoPlaceholder.setVisible(!present);
        photoPlaceholder.setManaged(!present);
    }

    /** Charge le dossier santé d'un élève existant dans le formulaire (lecture hors thread JavaFX). */
    private void chargerSanteExistante(Eleve eleve) {
        if (eleve == null || eleve.getIdEleve() == null) return;
        final String idEcole = eleve.getIdEcole() != null ? eleve.getIdEcole() : idEcoleCourante;
        final String idEleve = eleve.getIdEleve();
        Thread t = new Thread(() -> {
            Optional<SanteEleve> opt = santeEleveDAO.findByEleve(idEcole, idEleve);
            Platform.runLater(() -> opt.ifPresent(s -> {
                if (s.getGroupeSanguin() != null) comboGroupeSanguin.setValue(s.getGroupeSanguin());
                txtAllergies.setText(s.getAllergies());
                txtMaladiesChroniques.setText(s.getMaladiesChroniques());
                txtUrgenceNom.setText(s.getUrgenceNom());
                txtUrgenceTel.setText(s.getUrgenceTelephone());
            }));
        }, "charger-sante");
        t.setDaemon(true);
        t.start();
    }

    private void masquerResultatsParents() {
        listResultatsParents.setVisible(false);
        listResultatsParents.setManaged(false);
        // setItems remet la sélection à zéro proprement, contrairement à getItems().clear()
        listResultatsParents.setItems(FXCollections.observableArrayList());
    }

    /** Reporte la saisie du formulaire sur un parent existant ; renvoie true si quelque chose a changé. */
    private boolean appliquerSaisie(Parent p, ResponsableTemporaire r) {
        boolean modifie = false;
        String nom = texteOuNull(r.nom), prenom = texteOuNull(r.prenom), tel = texteOuNull(r.telephone),
                wa = texteOuNull(r.whatsapp), prof = texteOuNull(r.profession), mail = texteOuNull(r.email);
        if (!Objects.equals(texteOuNull(p.getNom()), nom)) { p.setNom(nom); modifie = true; }
        if (!Objects.equals(texteOuNull(p.getPrenom()), prenom)) { p.setPrenom(prenom); modifie = true; }
        if (!Objects.equals(texteOuNull(p.getTelephone()), tel)) { p.setTelephone(tel); modifie = true; }
        if (!Objects.equals(texteOuNull(p.getWhatsapp()), wa)) { p.setWhatsapp(wa); modifie = true; }
        if (!Objects.equals(texteOuNull(p.getProfession()), prof)) { p.setProfession(prof); modifie = true; }
        if (!Objects.equals(texteOuNull(p.getEmail()), mail)) { p.setEmail(mail); modifie = true; }
        return modifie;
    }

    private void configurerReferentiels() {
        StringConverter<AnneeScolaire> convAnnee = new StringConverter<>() {
            @Override public String toString(AnneeScolaire a) {
                if (a == null) return "—";
                return a.getStatut() != null && a.getStatut() != AnneeScolaire.Statut.EN_COURS
                        ? a.getLibelle() + " (" + a.getStatut().getLibelle() + ")" : a.getLibelle();
            }
            @Override public AnneeScolaire fromString(String s) { return null; }
        };
        comboAnnee.setConverter(convAnnee);
        comboAnnee.setButtonCell(boutonCellule(convAnnee));

        StringConverter<Niveau> convNiveau = new StringConverter<>() {
            @Override public String toString(Niveau n) {
                return n == null ? "Tous les niveaux" : (n.getNomNiveau() != null ? n.getNomNiveau() : "Niveau sans nom");
            }
            @Override public Niveau fromString(String s) { return null; }
        };
        comboNiveau.setConverter(convNiveau);
        comboNiveau.setButtonCell(boutonCellule(convNiveau));

        StringConverter<Filiere> convFiliere = new StringConverter<>() {
            @Override public String toString(Filiere f) { return f == null ? "Toutes les filières" : f.getCodeFiliere(); }
            @Override public Filiere fromString(String s) { return null; }
        };
        comboFiliere.setConverter(convFiliere);
        comboFiliere.setButtonCell(boutonCellule(convFiliere));

        comboClasse.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(Classe c, boolean empty) {
                super.updateItem(c, empty);
                setText(empty || c == null ? null : c.getNomClasse() + " (Cap. " + c.getCapacite() + ")");
            }
        });
        comboClasse.setButtonCell(comboClasse.getCellFactory().call(null));

        // Année → on recharge les classes de cette année
        comboAnnee.valueProperty().addListener((o, ancienne, nouvelle) -> {
            toutesLesClasses = List.of();
            filtrerClasses();
            chargerClassesPourAnnee();
        });
        // Niveau / filière → filtrage local des classes
        comboNiveau.valueProperty().addListener((o, a, n) -> { if (!synchronisation) filtrerClasses(); });
        comboFiliere.valueProperty().addListener((o, a, n) -> { if (!synchronisation) filtrerClasses(); });
        // Classe choisie → le niveau suit
        comboClasse.valueProperty().addListener((o, a, classe) -> {
            if (synchronisation || classe == null) return;
            Niveau n = chercher(comboNiveau.getItems(), classe.getIdNiveau(), Niveau::getId);
            if (n != null && n != comboNiveau.getValue()) {
                synchronisation = true;
                try { comboNiveau.setValue(n); } finally { synchronisation = false; }
            }
        });
    }

    private void chargerDonneesReferentielles() {
        if (idEcoleCourante == null) return;

        anneeService.listerAnneesAsync(idEcoleCourante,
                annees -> Platform.runLater(() -> {
                    // Années ouvertes aux inscriptions (même règle que SessionManager.isModeLectureSeule)
                    List<AnneeScolaire> ouvertes = annees == null ? List.of() : annees.stream()
                            .filter(a -> a.getStatut() == AnneeScolaire.Statut.EN_COURS
                                         || a.getStatut() == AnneeScolaire.Statut.PREPARATION)
                            .toList();
                    comboAnnee.setItems(FXCollections.observableArrayList(ouvertes));
                    appliquerRestaurations();
                }),
                err -> Platform.runLater(() ->
                        ToastNotification.erreur(getStage(), "Erreur chargement années : " + err.getMessage())));

        academiqueService.listerNiveauxParEcoleSansJetonAsync(idEcoleCourante,
                niveaux -> Platform.runLater(() -> {
                    ObservableList<Niveau> liste = FXCollections.observableArrayList();
                    liste.add(null);                                   // « Tous les niveaux »
                    if (niveaux != null) liste.addAll(niveaux);
                    comboNiveau.setItems(liste);
                    appliquerRestaurations();
                }),
                err -> Platform.runLater(() ->
                        ToastNotification.erreur(getStage(), "Erreur chargement niveaux : " + err.getMessage())));

        academiqueService.listerFilieresParEcoleSansJetonAsync(idEcoleCourante,
                filieres -> Platform.runLater(() -> {
                    ObservableList<Filiere> liste = FXCollections.observableArrayList();
                    liste.add(null);                                   // « Toutes les filières »
                    if (filieres != null) liste.addAll(filieres);
                    comboFiliere.setItems(liste);
                    appliquerRestaurations();
                }),
                err -> Platform.runLater(() ->
                        ToastNotification.erreur(getStage(), "Erreur chargement filières : " + err.getMessage())));
    }

    private void chargerClassesPourAnnee() {
        AnneeScolaire annee = comboAnnee.getValue();
        if (annee == null || idEcoleCourante == null) return;
        final String idAnnee = annee.getId();

        classeService.rechercherAsync(idEcoleCourante, idAnnee, null, null,
                classes -> Platform.runLater(() -> {
                    AnneeScolaire courante = comboAnnee.getValue();
                    if (courante == null || !idAnnee.equals(courante.getId())) return; // réponse périmée
                    toutesLesClasses = classes == null ? List.of() : List.copyOf(classes);
                    appliquerRestaurations();
                }),
                err -> Platform.runLater(() ->
                        ToastNotification.erreur(getStage(), "Erreur chargement classes : " + err.getMessage())));
    }

    private void filtrerClasses() {
        Niveau niveau = comboNiveau.getValue();
        Filiere filiere = comboFiliere.getValue();

        List<Classe> filtrees = toutesLesClasses.stream()
                .filter(c -> niveau == null || Objects.equals(niveau.getId(), c.getIdNiveau()))
                .filter(c -> filiere == null || Objects.equals(filiere.getId(), c.getIdFiliere()))
                .toList();

        String idVoulu = idClasseARestaurer != null ? idClasseARestaurer
                : (comboClasse.getValue() != null ? comboClasse.getValue().getId() : null);
        Classe retenue = chercher(filtrees, idVoulu, Classe::getId);

        synchronisation = true;
        try {
            comboClasse.setItems(FXCollections.observableArrayList(filtrees));
            comboClasse.setValue(retenue);
        } finally {
            synchronisation = false;
        }
        if (retenue != null || !toutesLesClasses.isEmpty()) idClasseARestaurer = null;
    }

    /** Applique l'année par défaut et les valeurs du brouillon dès que les listes sont disponibles. */
    private void appliquerRestaurations() {
        List<AnneeScolaire> annees = comboAnnee.getItems();
        if (!annees.isEmpty()) {
            AnneeScolaire choix = chercher(annees, idAnneeARestaurer, AnneeScolaire::getId);
            if (choix == null && comboAnnee.getValue() == null) {
                choix = chercher(annees, SessionManager.getInstance().getIdAnneeActive(), AnneeScolaire::getId);
                if (choix == null) {
                    choix = annees.stream().filter(AnneeScolaire::isEstCourante).findFirst().orElse(annees.get(0));
                }
            }
            idAnneeARestaurer = null;
            if (choix != null && choix != comboAnnee.getValue()) comboAnnee.setValue(choix);
        }
        if (idNiveauARestaurer != null && !comboNiveau.getItems().isEmpty()) {
            Niveau n = chercher(comboNiveau.getItems(), idNiveauARestaurer, Niveau::getId);
            idNiveauARestaurer = null;
            if (n != null) comboNiveau.setValue(n);
        }
        if (idFiliereARestaurer != null && !comboFiliere.getItems().isEmpty()) {
            Filiere f = chercher(comboFiliere.getItems(), idFiliereARestaurer, Filiere::getId);
            idFiliereARestaurer = null;
            if (f != null) comboFiliere.setValue(f);
        }
        filtrerClasses();
    }

    private static <T> T chercher(List<T> items, String id, Function<T, String> idDe) {
        if (id == null || items == null) return null;
        return items.stream().filter(x -> x != null && id.equals(idDe.apply(x))).findFirst().orElse(null);
    }

    private <T> ListCell<T> boutonCellule(StringConverter<T> converter) {
        return new ListCell<>() {
            @Override protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : converter.toString(item));
            }
        };
    }
}