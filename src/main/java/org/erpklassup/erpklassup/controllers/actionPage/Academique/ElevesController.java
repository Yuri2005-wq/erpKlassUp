package org.erpklassup.erpklassup.controllers.actionPage.Academique;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.control.cell.CheckBoxTableCell;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.util.Duration;

import org.erpklassup.erpklassup.dto.EleveLigne;
import org.erpklassup.erpklassup.dto.FiltreEleve;
import org.erpklassup.erpklassup.enums.StatutEleve;
import org.erpklassup.erpklassup.models.module2.Classe;
import org.erpklassup.erpklassup.service.Academique.EleveService;
import org.erpklassup.erpklassup.service.AuditService;
import org.erpklassup.erpklassup.service.SessionManager;
import org.erpklassup.erpklassup.util.*;
import org.kordamp.ikonli.javafx.FontIcon;

import java.net.URL;
import java.util.HashSet;
import java.util.List;
import java.util.ResourceBundle;
import java.util.Set;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class ElevesController implements Initializable, VueDisposable {

    /* ============================================================
       CHAMPS FXML
       ============================================================ */
    @FXML private StackPane rootStack;
    @FXML private TextField searchEleveField;
    @FXML private Button clearSearchEleve;
    @FXML private ComboBox<Classe> filtreClasseCombo;
    @FXML private ComboBox<StatutEleve> filtreStatutCombo;
    @FXML private ToggleButton btnVueCartes;
    @FXML private ToggleButton btnVueTable;
    @FXML private Button btnNouveauEleve;
    @FXML private Button btnActionsGroupees;

    @FXML private Label statTotalEleves;
    @FXML private Label statActifs;
    @FXML private Label statNouveaux;
    @FXML private Label statInactifs;

    @FXML private ScrollPane scrollCartes;
    @FXML private FlowPane cartesPane;

    @FXML private VBox containerTable;
    @FXML private TableView<EleveLigne> tableEleves;
    @FXML private TableColumn<EleveLigne, Boolean> colSelect;
    @FXML private CheckBox checkAllEleves;
    @FXML private TableColumn<EleveLigne, EleveLigne> colEleve;
    @FXML private TableColumn<EleveLigne, String> colMatricule;
    @FXML private TableColumn<EleveLigne, String> colClasse;
    @FXML private TableColumn<EleveLigne, EleveLigne> colTuteur;
    @FXML private TableColumn<EleveLigne, EleveLigne> colContact;
    @FXML private TableColumn<EleveLigne, EleveLigne> colStatut;
    @FXML private TableColumn<EleveLigne, EleveLigne> colActions;
    @FXML private Label footerInfoEleves;
    @FXML private Pagination pagination;
    @FXML private VBox mainContent;

    /* ============================================================
       SERVICES & ÉTAT
       ============================================================ */
    private static final int TAILLE_PAGE = FiltreEleve.TAILLE_PAGE_DEFAUT;
    private static final Duration PERIODE_REFRESH = Duration.seconds(15);

    private final EleveService eleveService = new EleveService();
    private final AuditService auditService = new AuditService();

    private final PauseTransition debounceRecherche = new PauseTransition(Duration.millis(350));
    private final Runnable ecouteurPermissions = this::appliquerControlesAcces;

    private final Set<String> selectionnes = new HashSet<>();

    private String idEcoleCourante;
    private GestionnairePagination<EleveLigne> gestionnairePagination;
    private AutoRefreshService<List<EleveLigne>> autoRefresh;

    /* ============================================================
       INITIALISATION
       ============================================================ */
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // On utilise la nouvelle API non-dépréciée
        tableEleves.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        idEcoleCourante = SessionManager.getInstance().getIdEcoleCourante();

        gestionnairePagination = new GestionnairePagination<>(
                tableEleves, pagination, TAILLE_PAGE,
                EleveLigne::idEleve
        );

        configurerFiltres();
        configurerTable();
        configurerRecherche();
        configurerToggleVue();
        configurerMenuContextuel();

        btnNouveauEleve.setOnAction(e -> ouvrirModalCreation());
        btnActionsGroupees.setOnAction(this::ouvrirActionsGroupees);

        SessionManager.getInstance().ecouterChangementsPermissions(ecouteurPermissions);
        appliquerControlesAcces();

        if (idEcoleCourante == null) {
            afficherPlaceholder("Aucune école sélectionnée");
            return;
        }
        RechercheUtil.configurer(searchEleveField, clearSearchEleve, this::lancerRecherche);

        chargerClasses();
        lancerRecherche();
        demarrerRafraichissementAuto();
    }

    @Override
    public void disposer() {
        if (autoRefresh != null) {
            autoRefresh.dispose();
            autoRefresh = null;
        }
        SessionManager.getInstance().arreterEcoute(ecouteurPermissions);
    }

    /* ============================================================
       CONFIGURATION DE LA TABLE
       ============================================================ */
    /* ============================================================
       CONFIGURATION DE LA TABLE
       ============================================================ */
    /* ============================================================
       CONFIGURATION DE LA TABLE (DOUBLE-CLIC & MENU CONTEXTUEL)
       ============================================================ */
    private void configurerTable() {
        tableEleves.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tableEleves.setEditable(true);

        // ✅ 1. Double-clic géré directement sur le TableView (contourne le blocage des cellules)
        NavigationUtil.configurerDoubleClicNavigation(
                tableEleves,
                rootStack,
                mainContent,
                "/org/erpklassup/erpklassup/view/Academique/FicheEleve.fxml",
                (loader, actionRetour) -> {
                    // On récupère le contrôleur de la fiche élève pour lui passer ses données
                    FicheEleveController ctrl = loader.getController();
                    EleveLigne eleveSelectionne = tableEleves.getSelectionModel().getSelectedItem();

                    if (ctrl != null && eleveSelectionne != null) {
                        ctrl.initData(eleveSelectionne.idEleve(), actionRetour);
                    }
                }
        );

        // ✅ 2. RowFactory dédié uniquement au Menu Contextuel (Clic droit)
        tableEleves.setRowFactory(tv -> {
            TableRow<EleveLigne> row = new TableRow<>();
            ContextMenu contextMenu = new ContextMenu();

            MenuItem itemVoirDetails = new MenuItem("Voir les détails");
            itemVoirDetails.setGraphic(new FontIcon("fth-eye"));
            itemVoirDetails.setOnAction(e -> ouvrirFicheEleveFluide(row.getItem()));

            MenuItem itemDossier = new MenuItem("Dossier de l'élève");
            itemDossier.setGraphic(new FontIcon("fth-folder"));
            itemDossier.setOnAction(e -> {
                if (row.getItem() != null) {
                    ToastNotification.info((Stage) rootStack.getScene().getWindow(), "Ouverture du dossier de " + row.getItem().nomCompletAffiche());
                }
            });

            MenuItem itemModifier = new MenuItem("Modifier");
            itemModifier.setGraphic(new FontIcon("fth-edit-2"));
            itemModifier.setOnAction(e -> ouvrirModalEdition(row.getItem()));

            MenuItem itemSuspendre = new MenuItem("Suspendre / Désactiver");
            itemSuspendre.setGraphic(new FontIcon("fth-slash"));
            itemSuspendre.setOnAction(e -> {
                if (row.getItem() != null) {
                    ToastNotification.info((Stage) rootStack.getScene().getWindow(), "Suspension de " + row.getItem().nomCompletAffiche());
                }
            });

            MenuItem itemSupprimer = new MenuItem("Supprimer");
            FontIcon icDel = new FontIcon("fth-trash-2");
            icDel.getStyleClass().add("icon-red");
            itemSupprimer.setGraphic(icDel);
            itemSupprimer.setStyle("-fx-text-fill: #EF4444;");
            itemSupprimer.setOnAction(e -> supprimerEleve(row.getItem()));

            contextMenu.getItems().addAll(
                    itemVoirDetails,
                    itemDossier,
                    new SeparatorMenuItem(),
                    itemModifier,
                    itemSuspendre,
                    new SeparatorMenuItem(),
                    itemSupprimer
            );

            row.contextMenuProperty().bind(
                    javafx.beans.binding.Bindings.when(row.emptyProperty())
                            .then((ContextMenu) null)
                            .otherwise(contextMenu)
            );

            return row;
        });

        // ---------- Colonne SELECT ----------
        colSelect.setCellValueFactory(data -> {
            EleveLigne ligne = data.getValue();
            SimpleBooleanProperty prop = new SimpleBooleanProperty(
                    selectionnes.contains(ligne.idEleve()));
            prop.addListener((obs, ancien, nouveau) -> {
                if (Boolean.TRUE.equals(nouveau)) {
                    selectionnes.add(ligne.idEleve());
                } else {
                    selectionnes.remove(ligne.idEleve());
                    if (checkAllEleves.isSelected()) {
                        checkAllEleves.setSelected(false);
                    }
                }
            });
            return prop;
        });
        colSelect.setCellFactory(CheckBoxTableCell.forTableColumn(colSelect));
        colSelect.setEditable(true);

        checkAllEleves.setOnAction(e -> {
            boolean coche = checkAllEleves.isSelected();
            tableEleves.getItems().forEach(ligne -> {
                if (coche) {
                    selectionnes.add(ligne.idEleve());
                } else {
                    selectionnes.remove(ligne.idEleve());
                }
            });
            tableEleves.refresh();
        });

        // ---------- Colonne Élève ----------
        colEleve.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue()));
        colEleve.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(EleveLigne e, boolean empty) {
                super.updateItem(e, empty);
                if (empty || e == null) {
                    setGraphic(null);
                    return;
                }

                HBox box = new HBox(10);
                box.setAlignment(Pos.CENTER_LEFT);
                Node avatar = AvatarUtil.creer(e.photoPath(), e.nom(), e.prenom(), e.idEleve(), e.statusEleve());

                VBox texte = new VBox(2);
                Label lblNom = new Label(e.nomCompletAffiche());
                lblNom.setStyle("-fx-font-weight: bold; -fx-text-fill: #1E293B;");
                Label lblEmail = new Label(e.email() != null ? e.email() : "—");
                lblEmail.setStyle("-fx-text-fill: #64748B; -fx-font-size: 11px;");

                texte.getChildren().addAll(lblNom, lblEmail);
                box.getChildren().addAll(avatar, texte);
                setGraphic(box);
            }
        });

        // ---------- Colonne Matricule ----------
        colMatricule.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().matricule() != null ? d.getValue().matricule() : "—"));

        // ---------- Colonne Classe ----------
        colClasse.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().nomClasse() != null ? d.getValue().nomClasse() : "Non inscrit"));

        // ---------- Colonne Tuteur ----------
        colTuteur.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue()));
        colTuteur.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(EleveLigne e, boolean empty) {
                super.updateItem(e, empty);
                if (empty || e == null) { setGraphic(null); return; }
                VBox v = new VBox(2);
                Label nom = new Label(e.nomTuteur() != null ? e.nomTuteur() : "—");
                nom.setStyle("-fx-text-fill: #1E293B; -fx-font-weight: bold; -fx-font-size: 12px;");
                Label tel = new Label(e.telephoneTuteur() != null ? e.telephoneTuteur() : "");
                tel.setStyle("-fx-text-fill: #64748B; -fx-font-size: 11px;");
                v.getChildren().addAll(nom, tel);
                setGraphic(v);
            }
        });

        // ---------- Colonne Contact ----------
        colContact.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue()));
        colContact.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(EleveLigne e, boolean empty) {
                super.updateItem(e, empty);
                if (empty || e == null) { setGraphic(null); return; }
                setGraphic(new Label(e.telephoneEleve() != null ? e.telephoneEleve() : "—"));
            }
        });

        // ---------- Colonne Statut ----------
        colStatut.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue()));
        colStatut.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(EleveLigne e, boolean empty) {
                super.updateItem(e, empty);
                if (empty || e == null || e.statusEleve() == null) {
                    setGraphic(null);
                    return;
                }

                String st = e.statusEleve();
                Label badge = new Label(st);
                badge.getStyleClass().addAll("event-tag", switch (st) {
                    case "Actif" -> "tag-green";
                    case "Suspendu" -> "tag-orange";
                    case "Sorti" -> "tag-red";
                    default -> "tag-blue";
                });
                setGraphic(badge);
            }
        });

        // ---------- Colonne Actions ----------
        colActions.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue()));
        colActions.setCellFactory(col -> new TableCell<>() {
            private final Button btnVoir = new Button();
            private final Button btnEdit = new Button();
            private final Button btnDel = new Button();
            private final HBox box = new HBox(8, btnVoir, btnEdit, btnDel);

            {
                box.setAlignment(Pos.CENTER);

                FontIcon iconView = new FontIcon("fth-eye");
                iconView.setIconSize(14);
                iconView.setIconColor(Color.web("#0284C7"));
                btnVoir.setGraphic(iconView);
                btnVoir.getStyleClass().add("btn-icon-light");
                btnVoir.setTooltip(new Tooltip("Voir les détails"));
                btnVoir.setOnAction(e -> {
                    EleveLigne el = getItem();
                    if (el != null) ouvrirFicheEleveFluide(el);
                });

                FontIcon iconEdit = new FontIcon("fth-edit-2");
                iconEdit.setIconSize(14);
                iconEdit.setIconColor(Color.web("#D97706"));
                btnEdit.setGraphic(iconEdit);
                btnEdit.getStyleClass().add("btn-icon-light");
                btnEdit.setTooltip(new Tooltip("Modifier"));
                btnEdit.setOnAction(e -> {
                    EleveLigne el = getItem();
                    if (el != null) ouvrirFicheEleveFluide(el);
                });

                FontIcon iconDel = new FontIcon("fth-trash-2");
                iconDel.setIconSize(14);
                iconDel.getStyleClass().add("icon-red");
                btnDel.setGraphic(iconDel);
                btnDel.getStyleClass().add("btn-icon-light");
                btnDel.setTooltip(new Tooltip("Supprimer"));
                btnDel.setOnAction(e -> {
                    EleveLigne el = getItem();
                    if (el != null) supprimerEleve(el);
                });
            }

            @Override
            protected void updateItem(EleveLigne e, boolean empty) {
                super.updateItem(e, empty);
                setGraphic((empty || e == null) ? null : box);
            }
        });
    }

    /**
     * Ouvre la fiche élève avec une transition fluide de zoom avant (drill-in)
     */
    private void ouvrirFicheEleveFluide(EleveLigne eleve) {
        if (eleve == null) return;

        Task<Parent> loadTask = new Task<>() {
            @Override
            protected Parent call() throws Exception {
                FXMLLoader loader = I18nManager.getInstance().creerLoader(
                        getClass(),
                        "/org/erpklassup/erpklassup/view/Academique/FicheEleve.fxml"
                );
                Parent ficheView = loader.load();

                FicheEleveController ctrl = loader.getController();
                if (ctrl != null) {
                    ctrl.initData(eleve.idEleve(), () -> {
                        AnimationsUtil.retourAccueil(rootStack, mainContent);
                    });
                }
                return ficheView;
            }
        };

        loadTask.setOnSucceeded(e -> {
            Parent ficheView = loadTask.getValue();
            AnimationsUtil.entreeCategorie(rootStack, ficheView);
        });

        loadTask.setOnFailed(e -> {
            System.err.println("❌ Erreur chargement fiche élève : " + loadTask.getException().getMessage());
            AlertUtil.afficherErreur("Erreur", "Impossible d'ouvrir la fiche de l'élève.");
        });

        new Thread(loadTask).start();
    }

    /* ============================================================
       MENU CONTEXTUEL (CLIC DROIT)
       ============================================================ */
    private void configurerMenuContextuel() {
        tableEleves.setRowFactory(tv -> {
            TableRow<EleveLigne> row = new TableRow<>();
            ContextMenu contextMenu = new ContextMenu();

            MenuItem itemVoirDetails = new MenuItem("Voir les détails");
            itemVoirDetails.setGraphic(new FontIcon("fth-eye"));
            itemVoirDetails.setOnAction(e -> ouvrirModalEdition(row.getItem()));

            MenuItem itemDossier = new MenuItem("Dossier de " + (row.getItem() != null ? row.getItem().nom() : ""));
            itemDossier.setGraphic(new FontIcon("fth-folder"));
            itemDossier.setOnAction(e -> {
                ToastNotification.info((Stage) rootStack.getScene().getWindow(), "Ouverture du dossier de " + row.getItem().nomCompletAffiche());
            });

            MenuItem itemModifier = new MenuItem("Modifier");
            itemModifier.setGraphic(new FontIcon("fth-edit-2"));
            itemModifier.setOnAction(e -> ouvrirModalEdition(row.getItem()));

            MenuItem itemSuspendre = new MenuItem("Suspendre / Désactiver");
            itemSuspendre.setGraphic(new FontIcon("fth-slash"));
            itemSuspendre.setOnAction(e -> {
                ToastNotification.info((Stage) rootStack.getScene().getWindow(), "Suspension de " + row.getItem().nomCompletAffiche());
            });

            MenuItem itemSupprimer = new MenuItem("Supprimer");
            itemSupprimer.setGraphic(new FontIcon("fth-trash-2"));
            itemSupprimer.setStyle("-fx-text-fill: #EF4444;");
            itemSupprimer.setOnAction(e -> supprimerEleve(row.getItem()));

            contextMenu.getItems().addAll(
                    itemVoirDetails,
                    itemDossier,
                    new SeparatorMenuItem(),
                    itemModifier,
                    itemSuspendre,
                    new SeparatorMenuItem(),
                    itemSupprimer
            );

            row.contextMenuProperty().bind(
                    javafx.beans.binding.Bindings.when(row.emptyProperty())
                            .then((ContextMenu) null)
                            .otherwise(contextMenu)
            );

            return row;
        });
    }

    /* ============================================================
       ACTIONS GROUPÉES
       ============================================================ */
    private void ouvrirActionsGroupees(ActionEvent event) {
        if (selectionnes.isEmpty()) {
            AlertUtil.afficherInformation("Information", "Veuillez sélectionner au moins un élève.");
            return;
        }

        ContextMenu menu = new ContextMenu();

        MenuItem activer = new MenuItem("Activer la sélection");
        activer.setGraphic(new FontIcon("fth-check-circle"));
        activer.setOnAction(e -> changerStatutEnMasse(StatutEleve.ACTIF));

        MenuItem suspendre = new MenuItem("Suspendre la sélection");
        suspendre.setGraphic(new FontIcon("fth-slash"));
        suspendre.setOnAction(e -> changerStatutEnMasse(StatutEleve.SUSPENDU));

        MenuItem supprimer = new MenuItem("Supprimer la sélection");
        supprimer.setGraphic(new FontIcon("fth-trash-2"));
        supprimer.setStyle("-fx-text-fill: #EF4444;");
        supprimer.setOnAction(e -> {
            boolean confirmation = AlertUtil.afficherConfirmation(
                    "Suppression en masse",
                    "Êtes-vous sûr de vouloir supprimer les " + selectionnes.size() + " élèves sélectionnés ?",
                    tableEleves.getScene().getWindow()
            );
            if (confirmation) {
                eleveService.supprimerEnMasseAsync(idEcoleCourante, new HashSet<>(selectionnes),
                        () -> Platform.runLater(() -> {
                            ToastNotification.succes((Stage) rootStack.getScene().getWindow(),
                                    selectionnes.size() + " élève(s) supprimé(s).");
                            selectionnes.clear();
                            checkAllEleves.setSelected(false);
                            lancerRecherche();
                        }),
                        err -> Platform.runLater(() -> ToastNotification.erreur((Stage) rootStack.getScene().getWindow(), err.getMessage()))
                );
            }
        });

        menu.getItems().addAll(activer, suspendre, new SeparatorMenuItem(), supprimer);
        menu.show(btnActionsGroupees, Side.BOTTOM, 0, 4);
    }

    private void changerStatutEnMasse(StatutEleve statut) {
        Set<String> copiesIds = new HashSet<>(selectionnes);

        eleveService.changerStatutEnMasseAsync(idEcoleCourante, copiesIds, statut,
                () -> Platform.runLater(() -> {
                    ToastNotification.succes((Stage) rootStack.getScene().getWindow(),
                            "Statut mis à jour pour " + copiesIds.size() + " élève(s).");
                    selectionnes.clear();
                    checkAllEleves.setSelected(false);
                    lancerRecherche();
                }),
                err -> Platform.runLater(() -> ToastNotification.erreur((Stage) rootStack.getScene().getWindow(), err.getMessage()))
        );
    }

    /* ============================================================
       TOGGLE ENTRE VUE KANBAN ET VUE TABLEAU
       ============================================================ */
    private void configurerToggleVue() {
        btnVueCartes.selectedProperty().addListener((o, a, isCartes) -> {
            if (Boolean.TRUE.equals(isCartes)) {
                scrollCartes.setVisible(true);
                scrollCartes.setManaged(true);
                containerTable.setVisible(false);
                containerTable.setManaged(false);
            }
        });

        btnVueTable.selectedProperty().addListener((o, a, isTable) -> {
            if (Boolean.TRUE.equals(isTable)) {
                scrollCartes.setVisible(false);
                scrollCartes.setManaged(false);
                containerTable.setVisible(true);
                containerTable.setManaged(true);
            }
        });
    }

    /* ============================================================
       CONFIGURATION DES FILTRES & RECHERCHE
       ============================================================ */
    private void configurerFiltres() {
        ObservableList<StatutEleve> statuts = FXCollections.observableArrayList();
        statuts.add(null);
        statuts.addAll(StatutEleve.values());
        filtreStatutCombo.setItems(statuts);

        filtreStatutCombo.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(StatutEleve item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "Tous les statuts" : item.getLibelle());
            }
        });
        filtreStatutCombo.setButtonCell(filtreStatutCombo.getCellFactory().call(null));
        filtreStatutCombo.getSelectionModel().selectFirst();

        filtreClasseCombo.valueProperty().addListener((o, a, n) -> lancerRecherche());
        filtreStatutCombo.valueProperty().addListener((o, a, n) -> lancerRecherche());
    }

    private void chargerClasses() {
        eleveService.chargerClassesAsync(idEcoleCourante,
                classes -> Platform.runLater(() -> {
                    ObservableList<Classe> items = FXCollections.observableArrayList();
                    items.add(null);
                    if (classes != null) items.addAll(classes);

                    filtreClasseCombo.setCellFactory(lv -> new ListCell<>() {
                        @Override
                        protected void updateItem(Classe item, boolean empty) {
                            super.updateItem(item, empty);
                            setText(empty || item == null ? "Toutes les classes" : item.getNomClasse());
                        }
                    });
                    filtreClasseCombo.setButtonCell(filtreClasseCombo.getCellFactory().call(null));
                    filtreClasseCombo.setItems(items);
                    filtreClasseCombo.getSelectionModel().selectFirst();
                }),
                err -> System.err.println("❌ Erreur chargement classes : " + err.getMessage())
        );
    }

    private void configurerRecherche() {
        debounceRecherche.setOnFinished(e -> lancerRecherche());
        searchEleveField.textProperty().addListener((o, a, n) -> {
            if (clearSearchEleve != null) {
                clearSearchEleve.setVisible(n != null && !n.isBlank());
            }
            debounceRecherche.playFromStart();
        });

        if (clearSearchEleve != null) {
            clearSearchEleve.setOnAction(e -> searchEleveField.clear());
        }
    }

    /* ============================================================
       RECHERCHE & AUTO-REFRESH
       ============================================================ */
    private void demarrerRafraichissementAuto() {
        autoRefresh = new AutoRefreshService<List<EleveLigne>>(PERIODE_REFRESH)
                .loader(this::chargerElevesPourRefresh)
                .onSuccess(this::appliquerResultatRefresh)
                .onFailure(err -> System.err.println("❌ Erreur auto-refresh élèves : " + err.getMessage()))
                .start();
    }

    private List<EleveLigne> chargerElevesPourRefresh() {
        if (idEcoleCourante == null) return List.of();

        Classe classe = filtreClasseCombo.getSelectionModel().getSelectedItem();
        StatutEleve statut = filtreStatutCombo.getSelectionModel().getSelectedItem();
        String idClasse = (classe != null) ? classe.getIdClasse() : null;

        FiltreEleve filtre = new FiltreEleve(
                idEcoleCourante,
                null, // idDepartement
                idClasse,
                null, // idNiveau
                statut,
                searchEleveField.getText(),
                1,
                Integer.MAX_VALUE
        );

        var res = eleveService.rechercher(filtre);
        return res != null ? res.elements() : List.of();
    }

    private void lancerRecherche() {
        if (idEcoleCourante == null) return;

        Classe classe = filtreClasseCombo.getSelectionModel().getSelectedItem();
        StatutEleve statut = filtreStatutCombo.getSelectionModel().getSelectedItem();
        String idClasse = (classe != null) ? classe.getIdClasse() : null;

        FiltreEleve filtre = new FiltreEleve(
                idEcoleCourante,
                null,
                idClasse,
                null,
                statut,
                searchEleveField.getText(),
                1,
                TAILLE_PAGE
        );

        tableEleves.setPlaceholder(new Label("Chargement des élèves..."));

        eleveService.rechercherAsync(filtre,
                resultat -> Platform.runLater(() -> {
                    gestionnairePagination.mettreAJourDonnees(resultat.elements());
                    tableEleves.setPlaceholder(new Label("Aucun élève trouvé."));
                    footerInfoEleves.setText(resultat.total() + " élève(s)");

                    afficherCartesEleves(resultat.elements());
                    mettreAJourStatistiques(resultat.elements(), resultat.total());

                    selectionnes.clear();
                    checkAllEleves.setSelected(false);

                    if (autoRefresh != null && autoRefresh.isRunning()) {
                        autoRefresh.restartNow();
                    }
                }),
                err -> Platform.runLater(() -> {
                    tableEleves.setPlaceholder(new Label("Erreur de chargement."));
                    AlertUtil.afficherErreur("Erreur", err.getMessage());
                })
        );
    }

    private void appliquerResultatRefresh(List<EleveLigne> resultat) {
        if (resultat == null) return;
        ObservableList<EleveLigne> listeCourante = tableEleves.getItems();
        FusionListeUtil.fusionner(listeCourante, resultat, EleveLigne::idEleve);
        gestionnairePagination.mettreAJourDonnees(listeCourante);
        afficherCartesEleves(resultat);
    }

    /* ============================================================
       GÉNÉRATION DES CARTES KANBAN
       ============================================================ */
    private void afficherCartesEleves(List<EleveLigne> eleves) {
        if (cartesPane == null) return;
        cartesPane.getChildren().clear();

        if (eleves == null || eleves.isEmpty()) {
            afficherPlaceholder("Aucun élève enregistré");
            return;
        }

        for (EleveLigne e : eleves) {
            cartesPane.getChildren().add(creerCarteEleveMaquette(e));
        }
    }

    private Node creerCarteEleveMaquette(EleveLigne e) {
        VBox carte = new VBox(12);
        carte.setPrefWidth(275);
        carte.setMinWidth(275);
        carte.setMaxWidth(275);
        carte.setStyle("""
            -fx-background-color: white;
            -fx-background-radius: 14;
            -fx-padding: 16;
            -fx-cursor: hand;
            -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.06), 10, 0, 0, 4);
        """);

        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);

        Node photoAvatar = AvatarUtil.creer(e.photoPath(), e.nom(), e.prenom(), e.idEleve(), 60, e.statusEleve());

        VBox identityBox = new VBox(2);
        HBox.setHgrow(identityBox, Priority.ALWAYS);

        Label lblNom = new Label(e.nomCompletAffiche());
        lblNom.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: #1E293B;");

        Label lblClasse = new Label(e.nomClasse() != null ? e.nomClasse() : "Non inscrit");
        lblClasse.setStyle("-fx-text-fill: #64748B; -fx-font-size: 11.5px;");

        identityBox.getChildren().addAll(lblNom, lblClasse);

        Button btnMore = new Button();
        btnMore.setGraphic(new FontIcon("fth-more-horizontal"));
        btnMore.setStyle("-fx-background-color: transparent; -fx-cursor: hand; -fx-text-fill: #64748B;");
        btnMore.setOnAction(ev -> ouvrirMenuActionsLigne(btnMore, e));

        header.getChildren().addAll(photoAvatar, identityBox, btnMore);

        VBox detailsContainer = new VBox(10);
        detailsContainer.setStyle("""
            -fx-background-color: #F8FAFC;
            -fx-background-radius: 10;
            -fx-padding: 12;
        """);

        GridPane gridInfo = new GridPane();
        gridInfo.setHgap(30);
        gridInfo.setVgap(2);

        VBox tuteurBox = new VBox(2);
        Label lblTuteurTitle = new Label("Parent / Tuteur");
        lblTuteurTitle.setStyle("-fx-text-fill: #94A3B8; -fx-font-size: 10px;");
        Label lblTuteurVal = new Label(e.nomTuteur() != null ? e.nomTuteur() : "—");
        lblTuteurVal.setStyle("-fx-text-fill: #0F172A; -fx-font-weight: bold; -fx-font-size: 12px;");
        tuteurBox.getChildren().addAll(lblTuteurTitle, lblTuteurVal);

        VBox dateBox = new VBox(2);
        Label lblDateTitle = new Label("Date de naissance");
        lblDateTitle.setStyle("-fx-text-fill: #94A3B8; -fx-font-size: 10px;");
        Label lblDateVal = new Label(e.dateNaissance() != null ? e.dateNaissance().toString() : "—");
        lblDateVal.setStyle("-fx-text-fill: #0F172A; -fx-font-weight: bold; -fx-font-size: 12px;");
        dateBox.getChildren().addAll(lblDateTitle, lblDateVal);

        gridInfo.add(tuteurBox, 0, 0);
        gridInfo.add(dateBox, 1, 0);

        HBox matriculeRow = new HBox(6, createIcon("fth-hash"), new Label("Matricule : " + (e.matricule() != null ? e.matricule() : "—")));
        matriculeRow.setAlignment(Pos.CENTER_LEFT);
        ((Label) matriculeRow.getChildren().get(1)).setStyle("-fx-text-fill: #475569; -fx-font-size: 11.5px; -fx-font-weight: bold;");

        HBox telRow = new HBox(6, createIcon("fth-phone"), new Label(e.telephoneEleve() != null ? e.telephoneEleve() : "—"));
        telRow.setAlignment(Pos.CENTER_LEFT);
        ((Label) telRow.getChildren().get(1)).setStyle("-fx-text-fill: #475569; -fx-font-size: 11.5px;");

        HBox emailRow = new HBox(6, createIcon("fth-mail"), new Label(e.email() != null ? e.email() : "—"));
        emailRow.setAlignment(Pos.CENTER_LEFT);
        ((Label) emailRow.getChildren().get(1)).setStyle("-fx-text-fill: #475569; -fx-font-size: 11.5px;");

        detailsContainer.getChildren().addAll(gridInfo, new Separator(), matriculeRow, telRow, emailRow);

        carte.getChildren().addAll(header, detailsContainer);

        NavigationUtil.configurerDoubleClicCarte(
                carte,
                rootStack,
                mainContent,
                "/org/erpklassup/erpklassup/view/Academique/FicheEleve.fxml",
                (loader, actionRetour) -> {
                    FicheEleveController ctrl = loader.getController();
                    if (ctrl != null) {
                        ctrl.initData(e.idEleve(), actionRetour);
                    }
                }
        );

        return carte;
    }

    private FontIcon createIcon(String literal) {
        FontIcon ic = new FontIcon(literal);
        ic.setIconSize(12);
        ic.setIconColor(Color.web("#64748B"));
        return ic;
    }

    /* ============================================================
       MENU CONTEXTUEL KANBAN
       ============================================================ */
    private void ouvrirMenuActionsLigne(Button btnSource, EleveLigne e) {
        ContextMenu menu = new ContextMenu();

        MenuItem view = new MenuItem("Détails / Modifier");
        view.setGraphic(new FontIcon("fth-edit-2"));
        view.setOnAction(ev -> ouvrirModalEdition(e));
        menu.getItems().add(view);

        MenuItem dossier = new MenuItem("Dossier de " + e.nom());
        dossier.setGraphic(new FontIcon("fth-folder"));
        dossier.setOnAction(ev -> ToastNotification.info((Stage) rootStack.getScene().getWindow(), "Ouverture du dossier de " + e.nomCompletAffiche()));
        menu.getItems().add(dossier);

        menu.getItems().add(new SeparatorMenuItem());

        MenuItem del = new MenuItem("Supprimer");
        FontIcon icDel = new FontIcon("fth-trash-2");
        icDel.getStyleClass().add("icon-red");
        del.setGraphic(icDel);
        del.setStyle("-fx-text-fill: #EF4444;");
        del.setOnAction(ev -> supprimerEleve(e));
        menu.getItems().add(del);

        menu.show(btnSource, Side.BOTTOM, 0, 4);
    }

    /* ============================================================
       STATISTIQUES & HELPERS
       ============================================================ */
    private void mettreAJourStatistiques(List<EleveLigne> liste, long totalElements) {
        if (liste == null) return;
        long actifs = liste.stream().filter(EleveLigne::estActif).count();
        long inactifs = totalElements - actifs;

        statTotalEleves.setText(String.valueOf(totalElements));
        statActifs.setText(String.valueOf(actifs));
        statInactifs.setText(String.valueOf(inactifs));
        statNouveaux.setText("0"); // À calculer plus tard selon la date d'inscription
    }

    private void afficherPlaceholder(String msg) {
        cartesPane.getChildren().clear();
        VBox empty = new VBox(12);
        empty.setAlignment(Pos.CENTER);
        empty.getChildren().addAll(new FontIcon("fth-users"), new Label(msg));
        cartesPane.getChildren().add(empty);
    }

    private void appliquerControlesAcces() {
        // ControleAcces.appliquerAction(btnNouveauEleve, "eleve.creer");
    }

    /* ============================================================
       GESTION DES MODALES
       ============================================================ */
    private void ouvrirModalCreation() {
        WizardInscriptionController ctrl = ModalUtil.ouvrirModal(
                getClass(),
                "/org/erpklassup/erpklassup/view/Academique/WizardInscription.fxml",
                "Inscription d'un élève",
                tableEleves.getScene().getWindow(),
                1040,
                720
        );
        if (ctrl != null) {
            ctrl.initData(this.idEcoleCourante, this::lancerRecherche);
        }
    }

    private void ouvrirModalEdition(EleveLigne e) {
        if (e == null) return;
        ToastNotification.info((Stage) rootStack.getScene().getWindow(), "Ouverture de la modification de " + e.nomCompletAffiche() + " (à implémenter).");
    }

    private void supprimerEleve(EleveLigne e) {
        if (e == null) return;
        boolean ok = AlertUtil.afficherConfirmation("Suppression",
                "Êtes-vous sûr de vouloir supprimer l'élève " + e.nomCompletAffiche() + " ?",
                rootStack.getScene().getWindow());

        if (ok) {
            eleveService.supprimerAsync(idEcoleCourante, e.idEleve(),
                    () -> Platform.runLater(() -> {
                        auditService.tracerActionAsync("ACADEMIQUE", "SUPPRESSION_ELEVE", "Élève supprimé : " + e.nomCompletAffiche());
                        ToastNotification.succes((Stage) rootStack.getScene().getWindow(), "Élève supprimé.");
                        lancerRecherche();
                    }),
                    err -> Platform.runLater(() -> ToastNotification.erreur((Stage) rootStack.getScene().getWindow(), err.getMessage()))
            );
        }
    }




}