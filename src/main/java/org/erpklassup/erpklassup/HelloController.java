package org.erpklassup.erpklassup;

import javafx.animation.*;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Cursor;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;
import org.erpklassup.erpklassup.controllers.actionPage.GRH.ChangementMotDePasseModalController;
import org.erpklassup.erpklassup.dao.RBAC.SessionUtilisateurDAO;
import org.erpklassup.erpklassup.service.RBAC.AppExecutor;
import org.erpklassup.erpklassup.service.RBAC.AuditService;
import org.erpklassup.erpklassup.service.RBAC.SessionManager;
import org.erpklassup.erpklassup.util.*;
import org.kordamp.ikonli.javafx.FontIcon;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;

import java.io.IOException;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.prefs.Preferences;

public class HelloController implements Initializable {

    @FXML private StackPane contentArea;
    @FXML private StackPane sidebarContainer;
    @FXML private Region    resizeHandle;

    @FXML private Button btnDashboard;
    @FXML private Button btnStudents;
    @FXML private Button btnPresences;
    @FXML private Button btnClasses;
    @FXML private Button btnNotes;
    @FXML private Button btnPaiement;
    @FXML private Button btnComptabilite;
    @FXML private Button btnPersonnel;
    @FXML private Button btnPaie;
    @FXML private Button btnMessages;
    @FXML private Button btnDocuments;
    @FXML private Button btnSettings;
    @FXML private Button btnUtilisateurs;
    @FXML private Button btnLogout;

    @FXML private VBox sousMenuStudents;
    @FXML private VBox sousMenuPresences;
    @FXML private VBox sousMenuNotes;
    @FXML private VBox sousMenuPaiement;
    @FXML private VBox sousMenuSettings;

    @FXML private FontIcon chevronStudents;
    @FXML private FontIcon chevronPresences;
    @FXML private FontIcon chevronNotes;
    @FXML private FontIcon chevronPaiement;
    @FXML private FontIcon chevronSettings;
    // ===== 4. FINANCES ET CAISSE =====
    @FXML private Button btnGuichet;
    @FXML private Button btnDashboardFinance;

    @FXML private Button btnFacturation;
    @FXML private Button btnCaisse;
    @FXML private Button btnRecouvrement;
    @FXML private Button btnParamFinance;
    @FXML private Button btnEtatsFinance;

    @FXML private VBox sousMenuFacturation;
    @FXML private VBox sousMenuCaisse;
    @FXML private VBox sousMenuRecouvrement;
    @FXML private VBox sousMenuParamFinance;
    @FXML private VBox sousMenuEtatsFinance;

    @FXML private FontIcon chevronFacturation;
    @FXML private FontIcon chevronCaisse;
    @FXML private FontIcon chevronRecouvrement;
    @FXML private FontIcon chevronParamFinance;
    @FXML private FontIcon chevronEtatsFinance;

    @FXML private Region dotCaisseOuverte;
    @FXML private Label badgeImpayes;

    /* ============================================================
       SERVICES
       ============================================================ */
    private final AuditService auditService = new AuditService();

    /* ============================================================
       ÉTAT
       ============================================================ */
    private final Map<String, Boolean> sousMenusState = new HashMap<>();
    private final Preferences prefs = Preferences.userNodeForPackage(HelloController.class);

    private double lastMouseX;

    private ViewRegistry viewRegistry;
    private Button currentActiveButton = null;

    /** Chemin de la page courante (pour rechargement i18n). */
    private String cheminPageCourante = "/org/erpklassup/erpklassup/view/GRH/TabRH.fxml";

    /** Écouteur i18n stocké (pour pouvoir se désabonner). */
    private final Runnable ecouteurI18n = this::onChangementLangue;

    /* ============================================================
       INITIALISATION
       ============================================================ */
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        this.viewRegistry = new ViewRegistry(contentArea, 5);

        AppExecutor.get().submit(() ->
                new SessionUtilisateurDAO().nettoyerSessionsObsoletes(30)
        );

        Platform.runLater(this::verifierMotDePasseTemporaire);

        Platform.runLater(() -> {
            if (contentArea.getScene() != null && contentArea.getScene().getWindow() != null) {
                Stage stage = (Stage) contentArea.getScene().getWindow();
                SessionManager.getInstance().initialiserContexteGraphique(stage, this.viewRegistry);
                System.out.println("✅ [HelloController] ViewRegistry enregistré dans SessionManager");
            } else {
                System.err.println("⚠️ [HelloController] Impossible d'enregistrer le ViewRegistry : scène non prête");
            }

            installerMoniteurActivite(contentArea.getScene());
            SessionManager.getInstance().setOnInactiviteDetectee(this::gererDeconnexionInactivite);
        });

        setupSidebarResize();
        loadSousMenusState();

        I18nManager.getInstance().ecouterChangement(ecouteurI18n);

        loadPage(cheminPageCourante, btnPersonnel);
        Platform.runLater(this::configurerRaccourcisGlobaux);
    }

    /* ============================================================
       CHANGEMENT DE LANGUE
       ============================================================ */
    private void onChangementLangue() {
        System.out.println("🌍 [HelloController] Changement de langue → rechargement...");

        Platform.runLater(() -> {
            try {
                Stage stage = (Stage) contentArea.getScene().getWindow();

                String pageASauvegarder = (viewRegistry != null)
                        ? viewRegistry.getCheminVueCourante()
                        : cheminPageCourante;

                FXMLLoader loader = I18nManager.getInstance().creerLoader(
                        getClass(),
                        "/org/erpklassup/erpklassup/hello-view.fxml"
                );
                Parent nouvelleRacine = loader.load();

                stage.getScene().setRoot(nouvelleRacine);

                HelloController nouveauCtrl = loader.getController();
                if (nouveauCtrl != null && pageASauvegarder != null) {
                    Platform.runLater(() -> nouveauCtrl.rechargerPage(pageASauvegarder));
                }

                System.out.println("✅ [HelloController] Rechargement i18n terminé");

            } catch (Exception e) {
                System.err.println("❌ Erreur rechargement i18n : " + e.getMessage());
                e.printStackTrace();
            }
        });
    }

    public void rechargerPage(String fxmlPath) {
        if (fxmlPath == null || viewRegistry == null) return;
        viewRegistry.invaliderCache(fxmlPath);
        viewRegistry.afficherVue(fxmlPath);
        cheminPageCourante = fxmlPath;
    }

    public void dispose() {
        I18nManager.getInstance().arreterEcoute(ecouteurI18n);
    }

    /* ============================================================
       MONITEUR D'ACTIVITÉ
       ============================================================ */
    private void installerMoniteurActivite(Scene scene) {
        if (scene == null) return;

        EventHandler<MouseEvent> souris  = e -> SessionManager.getInstance().enregistrerActivite();
        EventHandler<KeyEvent>   clavier = e -> SessionManager.getInstance().enregistrerActivite();

        scene.addEventFilter(MouseEvent.MOUSE_PRESSED,  souris);
        scene.addEventFilter(MouseEvent.MOUSE_MOVED,    souris);
        scene.addEventFilter(MouseEvent.MOUSE_CLICKED,  souris);
        scene.addEventFilter(MouseEvent.MOUSE_DRAGGED,  souris);
        scene.addEventFilter(KeyEvent.KEY_PRESSED,      clavier);
        scene.addEventFilter(KeyEvent.KEY_TYPED,        clavier);

        System.out.println("✅ [HelloController] Moniteur d'activité installé");
    }

    /* ============================================================
       DÉCONNEXION POUR INACTIVITÉ
       ============================================================ */
    private void gererDeconnexionInactivite() {
        SessionManager sessionManager = SessionManager.getInstance();

        String nomUtilisateur = "Inconnu";
        if (sessionManager.getUtilisateurCourant() != null) {
            nomUtilisateur = sessionManager.getUtilisateurCourant().getNomComplet();
        }

        long minutesInactif = sessionManager.getMinutesInactivite();

        auditService.tracerActionAsync(
                "AUTHENTIFICATION",
                "DECONNEXION_INACTIVITE",
                "Déconnexion automatique pour inactivité (" + minutesInactif
                        + " min) — utilisateur : " + nomUtilisateur
        );

        if (viewRegistry != null) {
            viewRegistry.toutReinitialiser();
        }

        sessionManager.terminerSession();

        Stage stage = sessionManager.getStagePrincipal();
        if (stage == null && contentArea.getScene() != null) {
            stage = (Stage) contentArea.getScene().getWindow();
        }

        final Stage stageFinal = stage;

        if (stageFinal != null) {
            try {
                NavigationUtil.retournerAuLogin(stageFinal);

                PauseTransition pause = new PauseTransition(Duration.millis(600));
                pause.setOnFinished(e -> {
                    if (stageFinal.isShowing()) {
                        ToastNotification.avertissement(
                                stageFinal,
                                I18nManager.getInstance().t("session.inactivity.logout", minutesInactif)
                        );
                    }
                });
                pause.play();

            } catch (IOException e) {
                System.err.println("❌ Erreur redirection login (inactivité) : " + e.getMessage());
            }
        }
    }

    /* ============================================================
       SIDEBAR RESIZE
       ============================================================ */
    private void setupSidebarResize() {
        resizeHandle.setOnMouseEntered(e -> sidebarContainer.setCursor(Cursor.H_RESIZE));
        resizeHandle.setOnMouseExited(e  -> sidebarContainer.setCursor(Cursor.DEFAULT));
        resizeHandle.setOnMousePressed(e -> lastMouseX = e.getScreenX());
        resizeHandle.setOnMouseDragged(e -> {
            double deltaX = e.getScreenX() - lastMouseX;
            double newWidth = sidebarContainer.getPrefWidth() + deltaX;
            if (newWidth >= sidebarContainer.getMinWidth() && newWidth <= sidebarContainer.getMaxWidth()) {
                sidebarContainer.setPrefWidth(newWidth);
            }
            lastMouseX = e.getScreenX();
        });
    }

    /* ============================================================
       SOUS-MENUS
       ============================================================ */
    @FXML
    void toggleSousMenu(ActionEvent event) {
        Button sourceButton = (Button) event.getSource();
        String buttonId = sourceButton.getId();

        VBox sousMenu = null;
        FontIcon chevron = null;

        switch (buttonId) {
            case "btnStudents"       -> { sousMenu = sousMenuStudents;      chevron = chevronStudents; }
            case "btnPresences"      -> { sousMenu = sousMenuPresences;     chevron = chevronPresences; }
            case "btnNotes"          -> { sousMenu = sousMenuNotes;         chevron = chevronNotes; }
            case "btnFacturation"    -> { sousMenu = sousMenuFacturation;   chevron = chevronFacturation; }
            case "btnCaisse"         -> { sousMenu = sousMenuCaisse;        chevron = chevronCaisse; }
            case "btnRecouvrement"   -> { sousMenu = sousMenuRecouvrement;  chevron = chevronRecouvrement; }
            case "btnParamFinance"   -> { sousMenu = sousMenuParamFinance;  chevron = chevronParamFinance; }
            case "btnEtatsFinance"   -> { sousMenu = sousMenuEtatsFinance;  chevron = chevronEtatsFinance; }
            case "btnSettings"       -> { sousMenu = sousMenuSettings;      chevron = chevronSettings; }
        }

        if (sousMenu != null && chevron != null) {
            boolean isVisible = sousMenu.isVisible();

            animateSousMenu(sousMenu, chevron, !isVisible);
            sousMenusState.put(buttonId, !isVisible);
            saveSousMenusState();
        }
    }

    private void animateSousMenu(VBox sousMenu, FontIcon chevron, boolean show) {
        if (show) {
            sousMenu.setVisible(true);
            sousMenu.setManaged(true);
            rotateChevron(chevron, 0, 180);
            sousMenu.setOpacity(0);
            sousMenu.setTranslateY(-10);

            Timeline timeline = new Timeline(
                    new KeyFrame(Duration.ZERO,
                            new KeyValue(sousMenu.opacityProperty(),    0,   Interpolator.EASE_OUT),
                            new KeyValue(sousMenu.translateYProperty(), -10, Interpolator.EASE_OUT)
                    ),
                    new KeyFrame(Duration.millis(300),
                            new KeyValue(sousMenu.opacityProperty(),    1,   Interpolator.EASE_OUT),
                            new KeyValue(sousMenu.translateYProperty(), 0,   Interpolator.EASE_OUT)
                    )
            );
            timeline.play();
        } else {
            rotateChevron(chevron, 180, 0);

            Timeline timeline = new Timeline(
                    new KeyFrame(Duration.ZERO,
                            new KeyValue(sousMenu.opacityProperty(),    1,   Interpolator.EASE_IN),
                            new KeyValue(sousMenu.translateYProperty(), 0,   Interpolator.EASE_IN)
                    ),
                    new KeyFrame(Duration.millis(200),
                            new KeyValue(sousMenu.opacityProperty(),    0,   Interpolator.EASE_IN),
                            new KeyValue(sousMenu.translateYProperty(), -10, Interpolator.EASE_IN)
                    )
            );

            timeline.setOnFinished(e -> {
                sousMenu.setVisible(false);
                sousMenu.setManaged(false);
                sousMenu.setTranslateY(0);
            });

            timeline.play();
        }
    }

    private void rotateChevron(FontIcon chevron, double fromAngle, double toAngle) {
        if (chevron == null) return;
        Timeline timeline = new Timeline(
                new KeyFrame(Duration.ZERO,
                        new KeyValue(chevron.rotateProperty(), fromAngle, Interpolator.EASE_BOTH)
                ),
                new KeyFrame(Duration.millis(300),
                        new KeyValue(chevron.rotateProperty(), toAngle, Interpolator.EASE_BOTH)
                )
        );
        timeline.play();
    }

    private static final String[] SOUS_MENU_IDS = {
            "btnStudents", "btnPresences", "btnNotes",
            "btnFacturation", "btnCaisse", "btnRecouvrement",
            "btnParamFinance", "btnEtatsFinance", "btnSettings"
    };

    private void saveSousMenusState() {
        for (String id : SOUS_MENU_IDS) {
            prefs.putBoolean("sousMenu_" + id, sousMenusState.getOrDefault(id, false));
        }
    }

    private void loadSousMenusState() {
        Map<String, VBox>      menus    = Map.of(
                "btnStudents",     sousMenuStudents,
                "btnPresences",    sousMenuPresences,
                "btnNotes",        sousMenuNotes,
                "btnFacturation",  sousMenuFacturation,
                "btnCaisse",       sousMenuCaisse,
                "btnRecouvrement", sousMenuRecouvrement,
                "btnParamFinance", sousMenuParamFinance,
                "btnEtatsFinance", sousMenuEtatsFinance,
                "btnSettings",     sousMenuSettings
        );
        Map<String, FontIcon>  chevrons = Map.of(
                "btnStudents",     chevronStudents,
                "btnPresences",    chevronPresences,
                "btnNotes",        chevronNotes,
                "btnFacturation",  chevronFacturation,
                "btnCaisse",       chevronCaisse,
                "btnRecouvrement", chevronRecouvrement,
                "btnParamFinance", chevronParamFinance,
                "btnEtatsFinance", chevronEtatsFinance,
                "btnSettings",     chevronSettings
        );

        for (String id : SOUS_MENU_IDS) {
            boolean open = prefs.getBoolean("sousMenu_" + id, false);
            sousMenusState.put(id, open);
            if (open) {
                VBox v = menus.get(id);
                FontIcon c = chevrons.get(id);
                if (v != null) { v.setVisible(true); v.setManaged(true); }
                if (c != null) { c.setRotate(180); }
            }
        }
    }

    /* ============================================================
       NAVIGATION
       ============================================================ */
    @FXML void handleDashboardHome(ActionEvent e)       { loadPage("/org/erpklassup/erpklassup/view/Dashboard.fxml",           btnDashboard); }
    @FXML void handleNouvelleInscription(ActionEvent e) { loadPage("/org/erpklassup/erpklassup/view/nouvelle-inscription.fxml", btnStudents); }
    @FXML void handleListeEleves(ActionEvent e)         { loadPage("/org/erpklassup/erpklassup/view/Academique/TabAcademique.fxml", btnStudents); }
    @FXML void handleReinscriptions(ActionEvent e)      { loadPage("/org/erpklassup/erpklassup/view/reinscriptions.fxml",      btnStudents); }
    @FXML void handleDossiersEleves(ActionEvent e)      { loadPage("/org/erpklassup/erpklassup/view/dossiers-eleves.fxml",     btnStudents); }
    @FXML void handleFeuilleAppel(ActionEvent e)        { loadPage("/org/erpklassup/erpklassup/view/feuille-appel.fxml",       btnPresences); }
    @FXML void handleRetards(ActionEvent e)             { loadPage("/org/erpklassup/erpklassup/view/retards-absences.fxml",    btnPresences); }
    @FXML void handleStatsAssiduite(ActionEvent e)      { loadPage("/org/erpklassup/erpklassup/view/stats-assiduite.fxml",     btnPresences); }
    @FXML void handleClassesMenu(ActionEvent e)         { loadPage("/org/erpklassup/erpklassup/view/classes.fxml",             btnClasses); }
    @FXML void handleSaisieNotes(ActionEvent e)         { loadPage("/org/erpklassup/erpklassup/view/saisie-notes.fxml",        btnNotes); }
    @FXML void handleBulletins(ActionEvent e)           { loadPage("/org/erpklassup/erpklassup/view/bulletins.fxml",           btnNotes); }
    @FXML void handleExamens(ActionEvent e)             { loadPage("/org/erpklassup/erpklassup/view/examens.fxml",             btnNotes); }
    @FXML void handlePersonnel(ActionEvent e)           { loadPage("/org/erpklassup/erpklassup/view/GRH/TabRH.fxml",           btnPersonnel, "Ressources Humaines"); }
    @FXML void handlePaie(ActionEvent e)                { loadPage("/org/erpklassup/erpklassup/view/paie.fxml",                btnPaie, "Ressources Humaines"); }
    @FXML void handleMessages(ActionEvent e)            { loadPage("/org/erpklassup/erpklassup/view/GRH/tt.fxml",    btnMessages); }
    @FXML void handleDocuments(ActionEvent e)           { loadPage("/org/erpklassup/erpklassup/view/documents-officiels.fxml", btnDocuments); }

    /* ===== 4. FINANCES ET CAISSE ===== */

    // Accès directs
    @FXML void handleGuichet(ActionEvent e)             { loadPage("/org/erpklassup/erpklassup/view/Finance/guichet-paiement.fxml",     btnGuichet,          "Finances"); }
    @FXML void handleDashboardFinance(ActionEvent e)    { loadPage("/org/erpklassup/erpklassup/view/Finance/dashboard-finance.fxml",    btnDashboardFinance, "Finances"); }

    // Facturation
    @FXML void handleFactures(ActionEvent e)            { loadPage("/org/erpklassup/erpklassup/view/Finance/factures.fxml",             btnFacturation, "Facturation"); }
    @FXML void handleGenererFactures(ActionEvent e)     { loadPage("/org/erpklassup/erpklassup/view/Finance/generer-factures.fxml",     btnFacturation, "Facturation"); }
    @FXML void handleFacturePonctuelle(ActionEvent e)   { loadPage("/org/erpklassup/erpklassup/view/Finance/facture-ponctuelle.fxml",   btnFacturation, "Facturation"); }
    @FXML void handleAvoirs(ActionEvent e)              { loadPage("/org/erpklassup/erpklassup/view/Finance/avoirs.fxml",               btnFacturation, "Facturation"); }

    // Caisse
    @FXML void handleJournalCaisse(ActionEvent e)       { loadPage("/org/erpklassup/erpklassup/view/Finance/journal-caisse.fxml",       btnCaisse, "Caisse"); }
    @FXML void handleRecus(ActionEvent e)               { loadPage("/org/erpklassup/erpklassup/view/Finance/recus.fxml",                btnCaisse, "Caisse"); }
    @FXML void handleDepensesCaisse(ActionEvent e)      { loadPage("/org/erpklassup/erpklassup/view/Finance/depenses-caisse.fxml",      btnCaisse, "Caisse"); }
    @FXML void handleOuvertureCloture(ActionEvent e)    { loadPage("/org/erpklassup/erpklassup/view/Finance/ouverture-cloture.fxml",    btnCaisse, "Caisse"); }
    @FXML void handleRemiseEnBanque(ActionEvent e)      { loadPage("/org/erpklassup/erpklassup/view/Finance/remise-banque.fxml",        btnCaisse, "Caisse"); }

    // Recouvrement
    @FXML void handleImpayes(ActionEvent e)             { loadPage("/org/erpklassup/erpklassup/view/Finance/impayes.fxml",              btnRecouvrement, "Recouvrement"); }
    @FXML void handleRelances(ActionEvent e)            { loadPage("/org/erpklassup/erpklassup/view/Finance/relances.fxml",             btnRecouvrement, "Recouvrement"); }
    @FXML void handlePlansPaiement(ActionEvent e)       { loadPage("/org/erpklassup/erpklassup/view/Finance/plans-paiement.fxml",       btnRecouvrement, "Recouvrement"); }

    // Paramètres financiers
    @FXML void handleTypesFrais(ActionEvent e)          { loadPage("/org/erpklassup/erpklassup/view/Finance/type-frais-view.fxml",          btnParamFinance, "Paramètres financiers"); }
    @FXML void handleGrilleTarifaire(ActionEvent e)     { loadPage("/org/erpklassup/erpklassup/view/Finance/grille-tarifaire-view.fxml",     btnParamFinance, "Paramètres financiers"); }
    @FXML void handleEcheanciers(ActionEvent e)         { loadPage("/org/erpklassup/erpklassup/view/Finance/echeanciers.fxml",          btnParamFinance, "Paramètres financiers"); }
    @FXML void handleBoursesRemises(ActionEvent e)      { loadPage("/org/erpklassup/erpklassup/view/Finance/bourses-remises.fxml",      btnParamFinance, "Paramètres financiers"); }
    @FXML void handleModesPaiement(ActionEvent e)       { loadPage("/org/erpklassup/erpklassup/view/Finance/modes-paiement.fxml",       btnParamFinance, "Paramètres financiers"); }

    // États et rapports
    @FXML void handleGenerateurEtats(ActionEvent e)     { loadPage("/org/erpklassup/erpklassup/view/Finance/generateur-etats.fxml",     btnEtatsFinance, "États financiers"); }
    @FXML void handleCompteFinancierEleve(ActionEvent e){ loadPage("/org/erpklassup/erpklassup/view/Finance/compte-eleve.fxml",         btnEtatsFinance, "États financiers"); }
    @FXML void handleRapprochementMoMo(ActionEvent e)   { loadPage("/org/erpklassup/erpklassup/view/Finance/rapprochement-momo.fxml",   btnEtatsFinance, "États financiers"); }
    @FXML void handleExportComptable(ActionEvent e)     { loadPage("/org/erpklassup/erpklassup/view/Finance/export-comptable.fxml",     btnEtatsFinance, "États financiers"); }



    @FXML void handleSettings(ActionEvent e) {
        loadPage("/org/erpklassup/erpklassup/view/module2/parametreAcademique.fxml",
                btnSettings, "Paramètres");
    }

    @FXML void handleEcole(ActionEvent e) {
        ModalUtil.ouvrirModal(
                HelloController.class,
                "/org/erpklassup/erpklassup/view/ecoleView.fxml",
                "Configuration de l'école",
                btnSettings.getScene().getWindow(),
                1120,
                740
        );
    }

    @FXML void handleUtilisateurs(ActionEvent e) {
        loadPage("/org/erpklassup/erpklassup/view/RBAC/user.fxml",
                btnUtilisateurs, "Paramètres");
    }

    /* ============================================================
       DÉCONNEXION
       ============================================================ */
    @FXML
    void handleLogout(ActionEvent event) throws IOException {
        Window currentWindow = btnLogout.getScene().getWindow();

        boolean confirme = AlertUtil.afficherConfirmation(
                I18nManager.getInstance().t("logout.title"),
                I18nManager.getInstance().t("logout.confirm"),
                currentWindow
        );

        if (confirme) {
            SessionManager sessionManager = SessionManager.getInstance();

            String nomUtilisateur = "Inconnu";
            if (sessionManager.getUtilisateurCourant() != null) {
                nomUtilisateur = sessionManager.getUtilisateurCourant().getNomComplet();
            }

            auditService.tracerActionAsync(
                    "HABILITATION",
                    "DECONNEXION_UTILISATEUR",
                    "Utilisateur " + nomUtilisateur + " Déconnecté"
            );

            if (viewRegistry != null) {
                viewRegistry.toutReinitialiser();
            }
            sessionManager.terminerSession();

            dispose();

            retournerAuLogin((Stage) currentWindow);

            Stage stage = (Stage) currentWindow;
            PauseTransition pause = new PauseTransition(Duration.millis(600));
            pause.setOnFinished(e -> {
                if (stage.isShowing()) {
                    ToastNotification.info(stage,
                            I18nManager.getInstance().t("logout.success"));
                }
            });
            pause.play();
        }
    }

    public void retournerAuLogin(Stage currentStage) throws IOException {
        NavigationUtil.retournerAuLogin(currentStage);
    }

    /* ============================================================
       NAVIGATION — loadPage
       ============================================================ */

    /** Surcharge sans parent (pour les sections racines). */
    private void loadPage(String fxmlFile, Button activeButton) {
        loadPage(fxmlFile, activeButton, "");
    }

    /** Surcharge principale : avec parent explicite. */
    private void loadPage(String fxmlFile, Button activeButton, String parentLabel) {
        this.cheminPageCourante = fxmlFile;

        if (activeButton != null) {
            BreadcrumbManager.getInstance().definirSection(parentLabel, activeButton.getText());
        }

        viewRegistry.afficherVue(fxmlFile);

        if (currentActiveButton != null) {
            currentActiveButton.getStyleClass().remove("active");
        }
        if (activeButton != null) {
            if (!activeButton.getStyleClass().contains("active")) {
                activeButton.getStyleClass().add("active");
            }
            currentActiveButton = activeButton;
        }
    }

    private void verifierMotDePasseTemporaire() {
        SessionManager sm = SessionManager.getInstance();

        System.out.println("🔍 [HelloController] estConnecte = " + sm.estConnecte());
        System.out.println("🔍 [HelloController] isMotDePasseTemporaire = " + sm.isMotDePasseTemporaire());

        if (!sm.estConnecte()) return;
        if (!sm.isMotDePasseTemporaire()) return;


        // ✅ Récupération de la Window directement depuis contentArea (Node)
        if (contentArea == null || contentArea.getScene() == null) {
            System.err.println("⚠️ contentArea non prête pour ouvrir la modale");
            return;
        }
        javafx.stage.Window window = contentArea.getScene().getWindow();
        if (window == null) return;

        String fxmlPath = "/org/erpklassup/erpklassup/view/GRH/changement-mot-de-passe-modal.fxml";

        ChangementMotDePasseModalController ctrl = ModalUtil.ouvrirModal(
                getClass(),
                fxmlPath,
                "Changement de mot de passe obligatoire",
                window,                    // ✅ Window, pas Stage
                480, 520
        );

        if (ctrl != null) {
            ctrl.initData(
                    SessionManager.getInstance().getUtilisateurCourant(),
                    () -> {
                        SessionManager.getInstance().setMotDePasseTemporaire(false);
                        ToastNotification.succes(
                                (Stage) window,        // ✅ Window
                                "Vous pouvez maintenant utiliser l'application normalement."
                        );
                    }
            );
        }
    }

    /* ============================================================
   RACCOURCIS CLAVIER GLOBAUX
   ============================================================ */
    private void configurerRaccourcisGlobaux() {
        if (contentArea == null || contentArea.getScene() == null) {
            System.err.println("⚠️ [HelloController] Scène non prête pour les raccourcis");
            return;
        }

        Scene scene = contentArea.getScene();

        // --- Inscription rapide ---
        scene.getAccelerators().put(
                KeyCombination.keyCombination("Shortcut+N"),
                this::ouvrirModalNouvelleInscription
        );

        // --- Dashboard ---
        scene.getAccelerators().put(
                KeyCombination.keyCombination("Shortcut+D"),
                () -> loadPage("/org/erpklassup/erpklassup/view/Dashboard.fxml", btnDashboard)
        );

        // --- Liste des élèves ---
        scene.getAccelerators().put(
                KeyCombination.keyCombination("Shortcut+Shift+E"),
                () -> loadPage("/org/erpklassup/erpklassup/view/Academique/TabAcademique.fxml", btnStudents)
        );

        // --- Personnel ---
        scene.getAccelerators().put(
                KeyCombination.keyCombination("Shortcut+Shift+P"),
                () -> loadPage("/org/erpklassup/erpklassup/view/GRH/TabRH.fxml", btnPersonnel)
        );

        // --- Paramètres ---
        scene.getAccelerators().put(
                KeyCombination.keyCombination("Shortcut+,"),
                () -> loadPage("/org/erpklassup/erpklassup/view/module2/parametreAcademique.fxml",
                        btnSettings, "Paramètres")
        );

        // --- Rafraîchir la page courante ---
        scene.getAccelerators().put(
                KeyCombination.keyCombination("Shortcut+R"),
                () -> {
                    if (viewRegistry != null && cheminPageCourante != null) {
                        viewRegistry.invaliderCache(cheminPageCourante);
                        viewRegistry.afficherVue(cheminPageCourante);
                    }
                }
        );

        // --- Logout ---
        scene.getAccelerators().put(
                KeyCombination.keyCombination("Shortcut+Shift+Q"),
                () -> {
                    try {
                        handleLogout(null);
                    } catch (IOException e) {
                        System.err.println("Erreur déconnexion : " + e.getMessage());
                    }
                }
        );

        // --- Aide / liste des raccourcis ---
        scene.getAccelerators().put(
                KeyCombination.keyCombination("F1"),
                this::ouvrirAideRaccourcis
        );

        System.out.println("✅ [HelloController] Raccourcis globaux configurés");
    }

    /* ============================================================
   ACTIONS DES RACCOURCIS
   ============================================================ */
    private void ouvrirModalNouvelleInscription() {
        try {
            ModalUtil.ouvrirModal(
                    HelloController.class,
                    "/org/erpklassup/erpklassup/view/Academique/WizardInscription.fxml",
                    "Nouvelle inscription",
                    contentArea.getScene().getWindow(),
                    1040,
                    720
            );
        } catch (Exception e) {
            System.err.println("❌ Erreur ouverture inscription : " + e.getMessage());
            ToastNotification.erreur(
                    (Stage) contentArea.getScene().getWindow(),
                    "Impossible d'ouvrir le formulaire d'inscription."
            );
        }
    }

    private void ouvrirAideRaccourcis() {
        String contenu = """
            NAVIGATION
            ──────────────────────────────────────────
            Ctrl + N          Nouvelle inscription
            Ctrl + D          Tableau de bord
            Ctrl + Shift + E  Liste des élèves
            Ctrl + Shift + P  Personnel
            Ctrl + ,          Paramètres

            ACTIONS
            ──────────────────────────────────────────
            Ctrl + R          Rafraîchir la page
            Ctrl + Shift + Q  Déconnexion
            F1                Afficher cette aide

            LISTES ET TABLEAUX
            ──────────────────────────────────────────
            Ctrl + F          Rechercher
            Ctrl + K          Vue Kanban
            Ctrl + L          Vue Liste
            Suppr             Supprimer la ligne sélectionnée

            FORMULAIRES ET MODALES
            ──────────────────────────────────────────
            Échap             Fermer la modale
            Ctrl + S          Enregistrer le brouillon
            Ctrl + Entrée     Valider
            Ctrl + →          Étape suivante
            Ctrl + ←          Étape précédente
            """;

        AlertUtil.afficherInformation(
                "Raccourcis clavier",
                contenu,
                contentArea.getScene().getWindow()
        );
    }


    public void majBadgeImpayes(int nbImpayesPlus30j) {
        if (badgeImpayes == null) return;
        boolean visible = nbImpayesPlus30j > 0;
        badgeImpayes.setText(nbImpayesPlus30j > 99 ? "99+" : String.valueOf(nbImpayesPlus30j));
        badgeImpayes.setVisible(visible);
        badgeImpayes.setManaged(visible);
    }

    public void majEtatCaisse(boolean sessionOuverte, boolean sessionAutreCaissier) {
        if (dotCaisseOuverte == null) return;
        boolean visible = sessionOuverte || sessionAutreCaissier;
        dotCaisseOuverte.getStyleClass().remove("alerte");
        if (sessionAutreCaissier) dotCaisseOuverte.getStyleClass().add("alerte");
        dotCaisseOuverte.setVisible(visible);
        dotCaisseOuverte.setManaged(visible);
    }
}