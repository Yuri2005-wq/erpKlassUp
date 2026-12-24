// controllers/actionPage/Finance/TypeFraisController.java
package org.erpklassup.erpklassup.controllers.actionPage.Finance;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.erpklassup.erpklassup.models.Finance.TypeFrais;
import org.erpklassup.erpklassup.service.Finance.TypeFraisService;
import org.erpklassup.erpklassup.service.RBAC.AuditService;
import org.erpklassup.erpklassup.service.RBAC.SessionManager;
import org.erpklassup.erpklassup.util.AlertUtil;
import org.erpklassup.erpklassup.util.AutoRefreshService;
import org.erpklassup.erpklassup.util.ModalUtil;
import org.erpklassup.erpklassup.util.ToastNotification;
import org.erpklassup.erpklassup.util.VueDisposable;
import org.kordamp.ikonli.javafx.FontIcon;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class TypeFraisController implements Initializable, VueDisposable {

    /* ============================================================
       CHAMPS FXML
       ============================================================ */
    @FXML private StackPane rootStack;
    @FXML private TextField searchField;
    @FXML private Button btnClearSearch;
    @FXML private Button btnNouveau;

    @FXML private TableView<TypeFrais> tableTypesFrais;
    @FXML private TableColumn<TypeFrais, String> colCode;
    @FXML private TableColumn<TypeFrais, String> colLibelle;
    @FXML private TableColumn<TypeFrais, String> colCategorie;
    @FXML private TableColumn<TypeFrais, String> colBeneficiaire;
    @FXML private TableColumn<TypeFrais, Boolean> colObligatoire;

    @FXML private Label lblTotal;
    @FXML private Pagination paginationTypesFrais;

    /* ============================================================
       CONSTANTES & ÉTAT
       ============================================================ */
    private static final int ELEMENTS_PAR_PAGE = 20;
    private static final Duration PERIODE_REFRESH = Duration.seconds(15);

    private final TypeFraisService typeFraisService = new TypeFraisService();
    private final AuditService auditService = new AuditService();
    private final PauseTransition debounceRecherche = new PauseTransition(Duration.millis(350));

    private String idEcoleCourante;

    /** Service de rafraîchissement automatique (pattern JournalAuditTab). */
    private AutoRefreshService<List<TypeFrais>> autoRefresh;

    /* ============================================================
       INITIALISATION
       ============================================================ */
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        this.idEcoleCourante = SessionManager.getInstance().getIdEcoleCourante();

        tableTypesFrais.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        configurerTable();
        configurerRecherche();
        configurerPagination();
        configurerMenuContextuel();
        configurerActions();

        if (idEcoleCourante == null) {
            tableTypesFrais.setPlaceholder(new Label("Aucune école sélectionnée."));
            return;
        }

        initialiserServiceRafraichissementAuto();
    }

    @Override
    public void disposer() {
        debounceRecherche.stop();
        if (autoRefresh != null) {
            autoRefresh.dispose();
            autoRefresh = null;
        }
    }

    /* ============================================================
       AUTO-REFRESH — pattern JournalAuditTab
       ============================================================ */
    private void initialiserServiceRafraichissementAuto() {
        autoRefresh = new AutoRefreshService<List<TypeFrais>>(PERIODE_REFRESH)
                .loader(this::chargerTypesFraisPourRefresh)
                .onSuccess(this::appliquerResultatRefresh)
                .onFailure(err -> {
                    tableTypesFrais.setPlaceholder(
                            new Label("Erreur de chargement des types de frais."));
                    if (err != null) err.printStackTrace();
                })
                .start();

        tableTypesFrais.setPlaceholder(new Label("Chargement…"));
    }

    /**
     * Loader exécuté en arrière-plan par le ScheduledService.
     * Retourne la liste complète des types de frais de l'école.
     */
    private List<TypeFrais> chargerTypesFraisPourRefresh() {
        if (idEcoleCourante == null) return List.of();
        List<TypeFrais> liste = typeFraisService.listerParEcole(idEcoleCourante);
        return liste != null ? liste : List.of();
    }

    /**
     * Applique le résultat (thread JavaFX) :
     *  - filtre texte local
     *  - pagination
     *  - statistiques (compteur total)
     */
    private void appliquerResultatRefresh(List<TypeFrais> source) {
        if (source == null) source = List.of();

        String filtre = searchField != null && searchField.getText() != null
                ? searchField.getText().trim().toLowerCase() : "";

        List<TypeFrais> filtres = new ArrayList<>();
        for (TypeFrais tf : source) {
            if (filtre.isEmpty()
                    || contient(tf.getCodeFrais(), filtre)
                    || contient(tf.getLibelle(), filtre)
                    || contient(tf.getCategorie(), filtre)
                    || contient(tf.getBeneficiaire(), filtre)) {
                filtres.add(tf);
            }
        }

        int pageIndexActuel = paginationTypesFrais != null
                ? paginationTypesFrais.getCurrentPageIndex() : 0;

        int nombrePages = Math.max(1,
                (int) Math.ceil((double) filtres.size() / ELEMENTS_PAR_PAGE));

        if (paginationTypesFrais != null) {
            paginationTypesFrais.setPageCount(nombrePages);
            if (pageIndexActuel >= nombrePages) {
                paginationTypesFrais.setCurrentPageIndex(0);
                pageIndexActuel = 0;
            }
        }

        mettreAJourPageTable(filtres, pageIndexActuel);

        if (lblTotal != null) {
            lblTotal.setText(filtres.size()
                    + " type" + (filtres.size() > 1 ? "s" : "") + " de frais");
        }

        tableTypesFrais.setPlaceholder(new Label(
                filtres.isEmpty()
                        ? (filtre.isEmpty()
                           ? "Aucun type de frais configuré."
                           : "Aucun résultat pour « " + filtre + " ».")
                        : "Aucun type de frais."));
    }

    /**
     * Découpe la liste filtrée sur la page demandée et met à jour la table.
     */
    private void mettreAJourPageTable(List<TypeFrais> source, int pageIndex) {
        if (source.isEmpty()) {
            tableTypesFrais.setItems(FXCollections.observableArrayList());
            return;
        }

        int indexDebut = pageIndex * ELEMENTS_PAR_PAGE;
        int indexFin = Math.min(indexDebut + ELEMENTS_PAR_PAGE, source.size());

        if (indexDebut < source.size()) {
            tableTypesFrais.setItems(FXCollections.observableArrayList(
                    source.subList(indexDebut, indexFin)));
        } else {
            tableTypesFrais.setItems(FXCollections.observableArrayList());
        }
    }

    /** Relance immédiatement un cycle (sans attendre la période). */
    private void relancerServiceImmediatement() {
        if (autoRefresh != null) {
            autoRefresh.restartNow();
        }
    }

    /* ============================================================
       CONFIGURATION TABLE
       ============================================================ */
    private void configurerTable() {
        colCode.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getCodeFrais() != null ? d.getValue().getCodeFrais() : "-"));
        colLibelle.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getLibelle() != null ? d.getValue().getLibelle() : "-"));
        colCategorie.setCellValueFactory(d -> new SimpleStringProperty(
                formaterCategorie(d.getValue().getCategorie())));
        colBeneficiaire.setCellValueFactory(d -> new SimpleStringProperty(
                formaterBeneficiaire(d.getValue().getBeneficiaire())));

        colObligatoire.setCellValueFactory(d ->
                new SimpleBooleanProperty(d.getValue().isEstObligatoireInscription()));
        colObligatoire.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Boolean item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setGraphic(null); return; }
                Label badge = new Label(item ? "Oui" : "Non");
                badge.getStyleClass().addAll("event-tag",
                        item ? "tag-green" : "tag-blue");
                setGraphic(badge);
            }
        });

        tableTypesFrais.setItems(FXCollections.observableArrayList());
    }

    private String formaterCategorie(String categorie) {
        if (categorie == null) return "-";
        return switch (categorie) {
            case "SCOLARITE" -> "Scolarité";
            case "FRAIS_INSCRIPTION" -> "Frais d'inscription";
            case "APEE" -> "APEE";
            case "EXAMEN" -> "Examen";
            case "PENSION" -> "Pension";
            case "TRANSPORT" -> "Transport";
            case "CANTINE" -> "Cantine";
            case "TENUE" -> "Tenue";
            case "ASSURANCE" -> "Assurance";
            case "DIVERS" -> "Divers";
            default -> categorie;
        };
    }

    private String formaterBeneficiaire(String beneficiaire) {
        if (beneficiaire == null) return "-";
        return switch (beneficiaire) {
            case "ECOLE" -> "École";
            case "APEE" -> "APEE";
            default -> beneficiaire;
        };
    }

    /* ============================================================
       RECHERCHE — pattern JournalAuditTab
       ============================================================ */
    private void configurerRecherche() {
        debounceRecherche.setOnFinished(e -> relancerServiceImmediatement());

        if (searchField != null) {
            searchField.textProperty().addListener((obs, ancien, nouveau) -> {
                boolean aDutexte = nouveau != null && !nouveau.trim().isEmpty();
                debounceRecherche.playFromStart();
                if (btnClearSearch != null) btnClearSearch.setVisible(aDutexte);
            });
        }

        if (btnClearSearch != null) {
            btnClearSearch.setOnAction(e -> {
                searchField.clear();
                searchField.requestFocus();
            });
        }
    }

    /* ============================================================
       PAGINATION — pattern JournalAuditTab
       ============================================================ */
    private void configurerPagination() {
        if (paginationTypesFrais != null) {
            paginationTypesFrais.currentPageIndexProperty().addListener(
                    (obs, anciennePage, nouvellePage) -> {
                        List<TypeFrais> source = autoRefresh != null
                                ? autoRefresh.getDernierResultat()
                                : null;
                        if (source == null) source = List.of();

                        // On réapplique le filtre texte avant de découper
                        String filtre = searchField != null && searchField.getText() != null
                                ? searchField.getText().trim().toLowerCase() : "";
                        List<TypeFrais> filtres = new ArrayList<>();
                        for (TypeFrais tf : source) {
                            if (filtre.isEmpty()
                                    || contient(tf.getCodeFrais(), filtre)
                                    || contient(tf.getLibelle(), filtre)
                                    || contient(tf.getCategorie(), filtre)
                                    || contient(tf.getBeneficiaire(), filtre)) {
                                filtres.add(tf);
                            }
                        }
                        mettreAJourPageTable(filtres, nouvellePage.intValue());
                    });
        }
    }

    /* ============================================================
       MENU CONTEXTUEL — pattern ElevesController
       ============================================================ */
    private void configurerMenuContextuel() {
        tableTypesFrais.setRowFactory(tv -> {
            TableRow<TypeFrais> row = new TableRow<>();
            ContextMenu contextMenu = new ContextMenu();

            MenuItem itemModifier = new MenuItem("Modifier");
            itemModifier.setGraphic(new FontIcon("fth-edit-2"));
            itemModifier.setOnAction(e -> ouvrirModalEdition(row.getItem()));

            MenuItem itemSupprimer = new MenuItem("Supprimer");
            itemSupprimer.setGraphic(new FontIcon("fth-trash-2"));
            itemSupprimer.setStyle("-fx-text-fill: #EF4444;");
            itemSupprimer.setOnAction(e -> supprimerTypeFrais(row.getItem()));

            contextMenu.getItems().addAll(itemModifier, new SeparatorMenuItem(), itemSupprimer);

            row.contextMenuProperty().bind(
                    javafx.beans.binding.Bindings.when(row.emptyProperty())
                            .then((ContextMenu) null)
                            .otherwise(contextMenu)
            );

            row.setOnMouseClicked(event -> {
                if (!row.isEmpty()
                        && event.getButton() == MouseButton.PRIMARY
                        && event.getClickCount() == 2) {
                    ouvrirModalEdition(row.getItem());
                }
            });

            return row;
        });
    }

    /* ============================================================
       ACTIONS
       ============================================================ */
    private void configurerActions() {
        btnNouveau.setOnAction(e -> ouvrirModalCreation());
    }

    private void ouvrirModalCreation() {
        TypeFraisFormController ctrl = ModalUtil.ouvrirModal(
                getClass(),
                "/org/erpklassup/erpklassup/view/Finance/type-frais-modal-view.fxml",
                "Nouveau type de frais",
                getStage(),
                520, 640
        );
        if (ctrl != null) {
            ctrl.initData(idEcoleCourante, null, this::relancerServiceImmediatement);
        }
    }

    private void ouvrirModalEdition(TypeFrais tf) {
        if (tf == null) return;
        TypeFraisFormController ctrl = ModalUtil.ouvrirModal(
                getClass(),
                "/org/erpklassup/erpklassup/view/Finance/type-frais-modal-view.fxml",
                "Modifier le type de frais",
                getStage(),
                520, 640
        );
        if (ctrl != null) {
            ctrl.initData(idEcoleCourante, tf, this::relancerServiceImmediatement);
        }
    }

    private void supprimerTypeFrais(TypeFrais tf) {
        if (tf == null) return;

        if (typeFraisService.estUtilise(tf.getIdTypeFrais())) {
            ToastNotification.avertissement(getStage(),
                    "Ce type de frais est déjà utilisé sur une facture ou un tarif.");
            return;
        }

        boolean confirme = AlertUtil.afficherConfirmation(
                "Suppression",
                "Supprimer le type de frais « " + tf.getLibelle() + " » ?",
                getStage());
        if (!confirme) return;

        long version = tf.getVersion() != null ? tf.getVersion() : 1L;
        typeFraisService.supprimerAsync(idEcoleCourante, tf.getIdTypeFrais(), version,
                () -> Platform.runLater(() -> {
                    auditService.tracerActionAsync("FINANCE", "SUPPRESSION_TYPE_FRAIS",
                            "Type de frais supprimé : " + tf.getCodeFrais());
                    ToastNotification.succes(getStage(), "Type de frais supprimé.");
                    relancerServiceImmediatement();
                }),
                err -> Platform.runLater(() ->
                        ToastNotification.erreur(getStage(), err.getMessage()))
        );
    }

    /* ============================================================
       HELPERS
       ============================================================ */
    private boolean contient(String valeur, String recherche) {
        return valeur != null && valeur.toLowerCase().contains(recherche);
    }

    private Stage getStage() {
        return (rootStack != null && rootStack.getScene() != null)
                ? (Stage) rootStack.getScene().getWindow()
                : null;
    }
}