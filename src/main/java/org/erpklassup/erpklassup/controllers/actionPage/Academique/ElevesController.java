package org.erpklassup.erpklassup.controllers.actionPage.Academique;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.control.cell.CheckBoxTableCell;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.util.Duration;

import org.erpklassup.erpklassup.dto.EleveLigne;
import org.erpklassup.erpklassup.dto.FiltreEleve;
import org.erpklassup.erpklassup.enums.StatutEleve;
import org.erpklassup.erpklassup.models.module2.AnneeScolaire;
import org.erpklassup.erpklassup.models.module2.Classe;
import org.erpklassup.erpklassup.models.module2.Niveau;
import org.erpklassup.erpklassup.service.Academique.EleveService;
import org.erpklassup.erpklassup.service.RBAC.AuditService;
import org.erpklassup.erpklassup.service.RBAC.SessionManager;
import org.erpklassup.erpklassup.service.module2.AcademiqueService;
import org.erpklassup.erpklassup.service.module2.AnneeScolaireService;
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
    @FXML private VBox mainContent;

    @FXML private ComboBox<AnneeScolaire> filtreAnneeCombo;
    @FXML private ComboBox<Niveau> filtreNiveauCombo;
    @FXML private ComboBox<Classe> filtreClasseCombo;
    @FXML private ComboBox<StatutEleve> filtreStatutCombo;

    @FXML private TextField searchEleveField;
    @FXML private Button clearSearchEleve;
    @FXML private ToggleButton btnVueCartes;
    @FXML private ToggleButton btnVueTable;
    @FXML private Button btnNouveauEleve;
    @FXML private Button btnActionsGroupees;

    @FXML private Label statTotalEleves;
    @FXML private Label statActifs;
    @FXML private Label statNouveaux;
    @FXML private Label statInactifs;

    @FXML private VBox cartesPane;
    @FXML private VBox containerTable;
    @FXML private TableView<EleveLigne> tableEleves;
    @FXML private TableColumn<EleveLigne, Boolean> colSelect;
    @FXML private CheckBox checkAllEleves;
    @FXML private TableColumn<EleveLigne, EleveLigne> colEleve;
    @FXML private TableColumn<EleveLigne, String> colMatricule;
    @FXML private TableColumn<EleveLigne, String> colClasse;
    @FXML private TableColumn<EleveLigne, String> colType;
    @FXML private TableColumn<EleveLigne, EleveLigne> colTuteur;
    @FXML private TableColumn<EleveLigne, EleveLigne> colContact;
    @FXML private TableColumn<EleveLigne, String> colDossier;
    @FXML private TableColumn<EleveLigne, EleveLigne> colStatut;
    @FXML private Label footerInfoGlobal; // ✅ Nouveau champ global
    @FXML private Pagination pagination;  // ✅ Pagination globale
    /* ============================================================
       SERVICES & ÉTAT
       ============================================================ */
    private static final int TAILLE_PAGE = FiltreEleve.TAILLE_PAGE_DEFAUT;
    private static final Duration PERIODE_REFRESH = Duration.seconds(15);

    private final EleveService eleveService = new EleveService();
    private final AnneeScolaireService anneeService = new AnneeScolaireService();
    private final AcademiqueService academiqueService = new AcademiqueService();
    private final AuditService auditService = new AuditService();

    private final PauseTransition debounceRecherche = new PauseTransition(Duration.millis(350));
    private final Runnable ecouteurPermissions = this::appliquerControlesAcces;
    private final Set<String> selectionnes = new HashSet<>();

    private String idEcoleCourante;
    private PaginationController<EleveLigne> paginationController;
    private KanbanFlowPane<EleveLigne> kanban;
    private AutoRefreshService<Void> autoRefresh;

    /* ============================================================
       INITIALISATION
       ============================================================ */
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        tableEleves.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        idEcoleCourante = SessionManager.getInstance().getIdEcoleCourante();

        // 1. ✅ INITIALISATION DU PAGINATION CONTROLLER EN PREMIER
        paginationController = new PaginationController<>(
                TAILLE_PAGE,
                this::chargerPageEleves,
                EleveLigne::idEleve,
                err -> Platform.runLater(() -> {
                    err.printStackTrace();
                    ToastNotification.erreur(getStage(), "Erreur chargement : " + err.getMessage());
                    tableEleves.setPlaceholder(new Label("Erreur : " + err.getMessage()));
                }),
                (page, estRefresh) -> Platform.runLater(() -> {
                    tableEleves.setPlaceholder(new Label("Aucun élève trouvé."));

                    // Mise à jour du texte dans les DEUX vues
                    String info = page.total() + " élève(s)-page " + page.page() + "/" + Math.max(1, paginationController.getTotalPages());
                    if (footerInfoGlobal != null) {
                        footerInfoGlobal.setText(info);
                    }

                    mettreAJourStatistiques(page);
                    if (pagination != null) pagination.setPageCount(Math.max(1, paginationController.getTotalPages()));
                })
        );

        // 2. ✅ LIER LA TABLE À LA LISTE PAGINÉE (PaginationController est maintenant créé)
        tableEleves.setItems(paginationController.getElementsPage());

        // 3. Initialisation du Kanban
        kanban = new KanbanFlowPane<>(this::creerCarteEleveMaquette);
        kanban.setItems(paginationController.getElementsPage());
        cartesPane.getChildren().setAll(kanban);
        VBox.setVgrow(kanban, Priority.ALWAYS);

        // 4. Pagination UI
        if (pagination != null) {
            pagination.currentPageIndexProperty().addListener((obs, o, n) -> paginationController.allerPage(n.intValue() + 1));
        }

        // 5. Configuration des composants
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

        RechercheUtil.configurer(searchEleveField, clearSearchEleve, paginationController::reset);

        // 6. Chargement initial des données
        chargerFiltresReferentiels();
        paginationController.allerPage(1);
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
       CHARGEMENT DES FILTRES (ANNÉE, NIVEAU, CLASSE)
       ============================================================ */
    private void chargerFiltresReferentiels() {
        // --- 1. Années ---
        anneeService.listerAnneesAsync(idEcoleCourante, annees -> Platform.runLater(() -> {
            try {
                ObservableList<AnneeScolaire> items = FXCollections.observableArrayList();
                items.add(null);
                if (annees != null) items.addAll(annees);

                filtreAnneeCombo.setItems(items);
                filtreAnneeCombo.setCellFactory(lv -> new ListCell<>() {
                    @Override protected void updateItem(AnneeScolaire item, boolean empty) {
                        super.updateItem(item, empty);
                        setText(empty || item == null ? "Toutes les années" : item.getLibelle());
                    }
                });
                filtreAnneeCombo.setButtonCell(filtreAnneeCombo.getCellFactory().call(null));
            } catch (Exception e) {
                System.err.println("Erreur initialisation années : " + e.getMessage());
                e.printStackTrace();
            }
        }), err -> System.err.println("Erreur années : " + err.getMessage()));

        // --- 2. Niveaux ---
        academiqueService.listerNiveauxParEcoleAsync(idEcoleCourante, niveaux -> Platform.runLater(() -> {
            try {
                ObservableList<Niveau> items = FXCollections.observableArrayList();
                items.add(null);
                if (niveaux != null) items.addAll(niveaux);

                filtreNiveauCombo.setItems(items);
                filtreNiveauCombo.setCellFactory(lv -> new ListCell<>() {
                    @Override protected void updateItem(Niveau item, boolean empty) {
                        super.updateItem(item, empty);
                        setText(empty || item == null ? "Tous les niveaux" : item.getNomNiveau());
                    }
                });
                filtreNiveauCombo.setButtonCell(filtreNiveauCombo.getCellFactory().call(null));
                filtreNiveauCombo.getSelectionModel().selectFirst();
            } catch (Exception e) {
                System.err.println("Erreur initialisation niveaux : " + e.getMessage());
                e.printStackTrace();
            }
        }), err -> System.err.println("Erreur niveaux : " + err.getMessage()));

        // --- 3. Classes (Chargement initial) ---
        chargerClasses();
    }

    private void chargerClasses() {
        AnneeScolaire annee = filtreAnneeCombo.getSelectionModel().getSelectedItem();
        String idAnnee = (annee != null) ? annee.getId() : null;

        eleveService.chargerClassesAsync(idEcoleCourante,
                classes -> Platform.runLater(() -> {
                    try {
                        ObservableList<Classe> items = FXCollections.observableArrayList();
                        items.add(null);

                        if (classes != null) {
                            if (idAnnee != null) {
                                classes.stream()
                                        .filter(c -> idAnnee.equals(c.getIdAnnee()))
                                        .forEach(items::add);
                            } else {
                                items.addAll(classes);
                            }
                        }

                        filtreClasseCombo.setCellFactory(lv -> new ListCell<>() {
                            @Override protected void updateItem(Classe item, boolean empty) {
                                super.updateItem(item, empty);
                                setText(empty || item == null ? "Toutes les classes" : item.getNomClasse());
                            }
                        });
                        filtreClasseCombo.setButtonCell(filtreClasseCombo.getCellFactory().call(null));
                        filtreClasseCombo.setItems(items);
                        filtreClasseCombo.getSelectionModel().selectFirst();
                    } catch (Exception e) {
                        System.err.println("Erreur initialisation classes : " + e.getMessage());
                        e.printStackTrace();
                    }
                }),
                err -> System.err.println("Erreur classes : " + err.getMessage())
        );
    }

    /* ============================================================
       CONFIGURATION DES FILTRES
       ============================================================ */
    private void configurerFiltres() {
        ObservableList<StatutEleve> statuts = FXCollections.observableArrayList();
        statuts.add(null);
        statuts.addAll(StatutEleve.values());
        filtreStatutCombo.setItems(statuts);
        filtreStatutCombo.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(StatutEleve item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "Tous les statuts" : item.getLibelle());
            }
        });
        filtreStatutCombo.setButtonCell(filtreStatutCombo.getCellFactory().call(null));
        filtreStatutCombo.getSelectionModel().selectFirst();

        // Écouteurs de changement
        filtreAnneeCombo.valueProperty().addListener((o, a, n) -> {
            chargerClasses();
            paginationController.reset();
        });
        filtreNiveauCombo.valueProperty().addListener((o, a, n) -> paginationController.reset());
        filtreClasseCombo.valueProperty().addListener((o, a, n) -> paginationController.reset());
        filtreStatutCombo.valueProperty().addListener((o, a, n) -> paginationController.reset());
    }

    /* ============================================================
       LOADER DE PAGE (Connecté aux Filtres)
       ============================================================ */
    private PaginationController.Page<EleveLigne> chargerPageEleves(int page, int taille) {
        AnneeScolaire annee = filtreAnneeCombo != null ? filtreAnneeCombo.getSelectionModel().getSelectedItem() : null;
        Niveau niveau = filtreNiveauCombo != null ? filtreNiveauCombo.getSelectionModel().getSelectedItem() : null;
        Classe classe = filtreClasseCombo != null ? filtreClasseCombo.getSelectionModel().getSelectedItem() : null;
        StatutEleve statut = filtreStatutCombo != null ? filtreStatutCombo.getSelectionModel().getSelectedItem() : null;

        FiltreEleve filtre = new FiltreEleve(
                idEcoleCourante,
                (annee != null) ? annee.getId() : null,
                (niveau != null) ? niveau.getIdNiveau() : null,
                (classe != null) ? classe.getIdClasse() : null,
                statut,
                searchEleveField != null ? searchEleveField.getText() : null,
                page, taille
        );

        try {
            var res = eleveService.rechercher(filtre);
            return new PaginationController.Page<>(
                    res != null ? res.elements() : List.of(),
                    res != null ? res.total() : 0L,
                    page, taille
            );
        } catch (Exception e) {
            System.err.println("Erreur SQL lors de la recherche : " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }

    /* ============================================================
       CONFIGURATION DE LA TABLE
       ============================================================ */
    private void configurerTable() {
        tableEleves.setEditable(true);

        NavigationUtil.configurerDoubleClicNavigation(tableEleves, rootStack, mainContent,
                "/org/erpklassup/erpklassup/view/Academique/FicheEleve.fxml",
                (loader, actionRetour) -> {
                    FicheEleveController ctrl = loader.getController();
                    EleveLigne el = tableEleves.getSelectionModel().getSelectedItem();
                    if (ctrl != null && el != null) ctrl.initData(el.idEleve(), actionRetour);
                }
        );

        colSelect.setCellValueFactory(data -> {
            EleveLigne ligne = data.getValue();
            SimpleBooleanProperty prop = new SimpleBooleanProperty(selectionnes.contains(ligne.idEleve()));
            prop.addListener((obs, ancien, nouveau) -> {
                if (Boolean.TRUE.equals(nouveau)) selectionnes.add(ligne.idEleve());
                else selectionnes.remove(ligne.idEleve());
            });
            return prop;
        });
        colSelect.setCellFactory(CheckBoxTableCell.forTableColumn(colSelect));
        colSelect.setEditable(true);

        checkAllEleves.setOnAction(e -> {
            boolean coche = checkAllEleves.isSelected();
            tableEleves.getItems().forEach(ligne -> {
                if (coche) selectionnes.add(ligne.idEleve());
                else selectionnes.remove(ligne.idEleve());
            });
            tableEleves.refresh();
        });

        colEleve.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue()));
        colEleve.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(EleveLigne e, boolean empty) {
                super.updateItem(e, empty);
                if (empty || e == null) { setGraphic(null); return; }

                HBox box = new HBox(10);
                box.setAlignment(Pos.CENTER_LEFT);
                Node avatar = AvatarUtil.creer(e.photoPath(), e.nom(), e.prenom(), e.idEleve(), e.statusEleve());

                VBox texte = new VBox(2);
                Label lblNom = new Label(e.nomCompletAffiche());
                lblNom.setStyle("-fx-font-weight: bold; -fx-text-fill: #1E293B;");

                // ✅ Calcul de l'âge
                String ageTexte = "Âge inconnu";
                if (e.dateNaissance() != null) {
                    int age = java.time.Period.between(e.dateNaissance(), java.time.LocalDate.now()).getYears();
                    ageTexte = age + " ans";
                }

                // ✅ On affiche l'âge et l'adresse du parent
                Label lblAge = new Label(ageTexte + (e.email() != null && !e.email().isBlank() ? " · " + e.email() : ""));
                lblAge.setStyle("-fx-text-fill: #64748B; -fx-font-size: 11px;");

                texte.getChildren().addAll(lblNom, lblAge);
                box.getChildren().addAll(avatar, texte);
                setGraphic(box);
            }
        });

        colMatricule.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().matricule() != null ? d.getValue().matricule() : "-"));
        colClasse.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().nomClasse() != null ? d.getValue().nomClasse() : "Non inscrit"));
        colType.setCellValueFactory(d -> new SimpleStringProperty("Normal"));
        colDossier.setCellValueFactory(d -> new SimpleStringProperty("Complet"));

        colTuteur.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue()));
        colTuteur.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(EleveLigne e, boolean empty) {
                super.updateItem(e, empty);
                if (empty || e == null) { setGraphic(null); return; }
                VBox v = new VBox(2);
                Label nom = new Label(e.nomTuteur() != null ? e.nomTuteur() : "-");
                nom.setStyle("-fx-text-fill: #1E293B; -fx-font-weight: bold; -fx-font-size: 12px;");
                Label tel = new Label(e.telephoneTuteur() != null ? e.telephoneTuteur() : "");
                tel.setStyle("-fx-text-fill: #64748B; -fx-font-size: 11px;");
                v.getChildren().addAll(nom, tel);
                setGraphic(v);
            }
        });

        colContact.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue()));
        colContact.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(EleveLigne e, boolean empty) {
                super.updateItem(e, empty);
                if (empty || e == null) { setGraphic(null); return; }
                // ✅ On affiche le contact du parent
                String contact = e.telephoneEleve() != null ? e.telephoneEleve() : "-";
                setGraphic(new Label(contact));
            }
        });

        colStatut.setCellValueFactory(d -> new SimpleObjectProperty<>(d.getValue()));
        colStatut.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(EleveLigne e, boolean empty) {
                super.updateItem(e, empty);
                if (empty || e == null || e.statusEleve() == null) { setGraphic(null); return; }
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
    }

    /* ============================================================
       RECHERCHE & AUTO-REFRESH
       ============================================================ */
    private void configurerRecherche() {
        debounceRecherche.setOnFinished(e -> paginationController.reset());
        searchEleveField.textProperty().addListener((o, a, n) -> {
            if (clearSearchEleve != null) clearSearchEleve.setVisible(n != null && !n.isBlank());
            debounceRecherche.playFromStart();
        });
        if (clearSearchEleve != null) clearSearchEleve.setOnAction(e -> searchEleveField.clear());
    }

    private void configurerToggleVue() {
        btnVueCartes.selectedProperty().addListener((o, a, isCartes) -> {
            if (Boolean.TRUE.equals(isCartes)) {
                cartesPane.setVisible(true); cartesPane.setManaged(true);
                containerTable.setVisible(false); containerTable.setManaged(false);
                if (kanban != null) kanban.rafraichir();
            }
        });
        btnVueTable.selectedProperty().addListener((o, a, isTable) -> {
            if (Boolean.TRUE.equals(isTable)) {
                cartesPane.setVisible(false); cartesPane.setManaged(false);
                containerTable.setVisible(true); containerTable.setManaged(true);
            }
        });
    }

    private void demarrerRafraichissementAuto() {
        autoRefresh = new AutoRefreshService<Void>(PERIODE_REFRESH)
                .loader(() -> { paginationController.rafraichirPageCourante(); return null; })
                .onSuccess(v -> {})
                .onFailure(err -> System.err.println("Erreur auto-refresh : " + err.getMessage()))
                .start();
    }

    /* ============================================================
       STATS & UTILS
       ============================================================ */
    private void mettreAJourStatistiques(PaginationController.Page<EleveLigne> page) {
        if (page == null) return;
        long actifs = page.elements().stream().filter(EleveLigne::estActif).count();
        statTotalEleves.setText(String.valueOf(page.total()));
        statActifs.setText(String.valueOf(actifs));
        statInactifs.setText(String.valueOf(page.total() - actifs));
        statNouveaux.setText("0");
    }

    private void afficherPlaceholder(String msg) {
        if (cartesPane == null) return;
        VBox empty = new VBox(12);
        empty.setAlignment(Pos.CENTER);
        empty.getChildren().addAll(new FontIcon("fth-users"), new Label(msg));
        cartesPane.getChildren().setAll(empty);
    }

    private void appliquerControlesAcces() {}

    private Stage getStage() {
        return (rootStack != null && rootStack.getScene() != null) ? (Stage) rootStack.getScene().getWindow() : null;
    }

    /* ============================================================
       MENU CONTEXTUEL, ACTIONS & CARTES KANBAN
       ============================================================ */
    private void configurerMenuContextuel() {
        tableEleves.setRowFactory(tv -> {
            TableRow<EleveLigne> row = new TableRow<>();
            ContextMenu contextMenu = new ContextMenu();

            MenuItem itemVoirDetails = new MenuItem("Voir les détails");
            itemVoirDetails.setGraphic(new FontIcon("fth-eye"));
            itemVoirDetails.setOnAction(e -> {
                EleveLigne eleve = row.getItem();
                if (eleve != null) {
                    NavigationUtil.naviguerVersFiche(
                            rootStack, mainContent,
                            "/org/erpklassup/erpklassup/view/Academique/FicheEleve.fxml",
                            (loader, actionRetour) -> {
                                FicheEleveController ctrl = loader.getController();
                                if (ctrl != null) ctrl.initData(eleve.idEleve(), actionRetour);
                            }
                    );
                }
            });

            MenuItem itemModifier = new MenuItem("Modifier");
            itemModifier.setGraphic(new FontIcon("fth-edit-2"));
            itemModifier.setOnAction(e -> ouvrirModalEdition(row.getItem()));

            MenuItem itemSupprimer = new MenuItem("Supprimer");
            itemSupprimer.setGraphic(new FontIcon("fth-trash-2"));
            itemSupprimer.setStyle("-fx-text-fill: #EF4444;");
            itemSupprimer.setOnAction(e -> supprimerEleve(row.getItem()));

            contextMenu.getItems().addAll(itemVoirDetails, new SeparatorMenuItem(), itemModifier, itemSupprimer);

            row.contextMenuProperty().bind(
                    javafx.beans.binding.Bindings.when(row.emptyProperty())
                            .then((ContextMenu) null)
                            .otherwise(contextMenu)
            );
            return row;
        });
    }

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
            if (AlertUtil.afficherConfirmation("Suppression en masse", "Supprimer les " + selectionnes.size() + " élèves ?", getStage())) {
                int nb = selectionnes.size();
                eleveService.supprimerEnMasseAsync(idEcoleCourante, new HashSet<>(selectionnes),
                        () -> Platform.runLater(() -> {
                            ToastNotification.succes(getStage(), nb + " élève(s) supprimé(s).");
                            selectionnes.clear();
                            checkAllEleves.setSelected(false);
                            paginationController.rafraichirPageCourante();
                        }),
                        err -> Platform.runLater(() -> ToastNotification.erreur(getStage(), err.getMessage()))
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
                    ToastNotification.succes(getStage(), "Statut mis à jour pour " + copiesIds.size() + " élève(s).");
                    selectionnes.clear();
                    checkAllEleves.setSelected(false);
                    paginationController.rafraichirPageCourante();
                }),
                err -> Platform.runLater(() -> ToastNotification.erreur(getStage(), err.getMessage()))
        );
    }

    private Node creerCarteEleveMaquette(EleveLigne e) {
        VBox carte = new VBox(10);
        carte.setPrefWidth(280);
        carte.setMinWidth(280);
        carte.setMaxWidth(280);
        carte.setStyle("""
            -fx-background-color: white;
            -fx-background-radius: 12;
            -fx-padding: 14;
            -fx-cursor: hand;
            -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.05), 8, 0, 0, 3);
            -fx-border-color: #E2E8F0;
            -fx-border-radius: 12;
            -fx-border-width: 1;
        """);

        HBox header = new HBox(10);
        header.setAlignment(Pos.CENTER_LEFT);
        Node avatar = AvatarUtil.creer(e.photoPath(), e.nom(), e.prenom(), e.idEleve(), 45, e.statusEleve());
        VBox identityBox = new VBox(2);
        HBox.setHgrow(identityBox, Priority.ALWAYS);
        Label lblNom = new Label(e.nomCompletAffiche());
        lblNom.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: #1E293B;");
        Label lblClasse = new Label(e.nomClasse() != null ? e.nomClasse() : "Non inscrit");
        lblClasse.setStyle("-fx-text-fill: #F5A524; -fx-font-size: 11px; -fx-font-weight: bold;");
        identityBox.getChildren().addAll(lblNom, lblClasse);

        Button btnMore = new Button();
        btnMore.setGraphic(new FontIcon("fth-more-vertical"));
        btnMore.setStyle("-fx-background-color: transparent; -fx-cursor: hand; -fx-text-fill: #94A3B8;");
        btnMore.setOnAction(ev -> ouvrirMenuActionsLigne(btnMore, e));
        header.getChildren().addAll(avatar, identityBox, btnMore);

        Separator sep = new Separator();
        sep.setStyle("-fx-background-color: #F1F5F9;");

        GridPane grid = new GridPane();
        grid.setHgap(10); grid.setVgap(6);
        ColumnConstraints col1 = new ColumnConstraints(); col1.setPercentWidth(50);
        ColumnConstraints col2 = new ColumnConstraints(); col2.setPercentWidth(50);
        grid.getColumnConstraints().addAll(col1, col2);

        VBox tuteurBox = new VBox(1);
        Label lblTuteurTitle = new Label("Tuteur");
        lblTuteurTitle.setStyle("-fx-text-fill: #94A3B8; -fx-font-size: 10px;");
        Label lblTuteurVal = new Label(e.nomTuteur() != null ? e.nomTuteur() : "-");
        lblTuteurVal.setStyle("-fx-text-fill: #334155; -fx-font-size: 11.5px; -fx-font-weight: bold;");
        tuteurBox.getChildren().addAll(lblTuteurTitle, lblTuteurVal);

        VBox dateBox = new VBox(1);
        Label lblDateTitle = new Label("Naissance");
        lblDateTitle.setStyle("-fx-text-fill: #94A3B8; -fx-font-size: 10px;");
        Label lblDateVal = new Label(e.dateNaissance() != null ? e.dateNaissance().toString() : "-");
        lblDateVal.setStyle("-fx-text-fill: #334155; -fx-font-size: 11.5px; -fx-font-weight: bold;");
        dateBox.getChildren().addAll(lblDateTitle, lblDateVal);

        grid.add(tuteurBox, 0, 0);
        grid.add(dateBox, 1, 0);

        HBox footer = new HBox(12);
        footer.setAlignment(Pos.CENTER_LEFT);
        footer.setStyle("-fx-padding: 6 0 0 0;");

        Label matriculeBadge = new Label(e.matricule() != null ? e.matricule() : "-");
        matriculeBadge.setStyle("-fx-background-color: #F1F5F9; -fx-text-fill: #475569; -fx-font-size: 10.5px; -fx-font-weight: bold; -fx-padding: 2 6; -fx-background-radius: 4;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox actions = new HBox(8);
        actions.setAlignment(Pos.CENTER_RIGHT);
        if (e.telephoneTuteur() != null && !e.telephoneTuteur().isBlank()) {
            FontIcon telIcon = new FontIcon("fth-phone");
            telIcon.setIconSize(12);
            telIcon.setIconColor(Color.web("#10B981"));
            actions.getChildren().add(telIcon);
        }
        if (e.email() != null && !e.email().isBlank()) {
            FontIcon mailIcon = new FontIcon("fth-mail");
            mailIcon.setIconSize(12);
            mailIcon.setIconColor(Color.web("#3B82F6"));
            actions.getChildren().add(mailIcon);
        }
        footer.getChildren().addAll(matriculeBadge, spacer, actions);

        carte.getChildren().addAll(header, sep, grid, footer);

        NavigationUtil.configurerDoubleClicCarte(
                carte, rootStack, mainContent,
                "/org/erpklassup/erpklassup/view/Academique/FicheEleve.fxml",
                (loader, actionRetour) -> {
                    FicheEleveController ctrl = loader.getController();
                    if (ctrl != null) ctrl.initData(e.idEleve(), actionRetour);
                }
        );

        return carte;
    }

    private void ouvrirMenuActionsLigne(Button btnSource, EleveLigne e) {
        ContextMenu menu = new ContextMenu();

        MenuItem view = new MenuItem("Voir détails");
        view.setGraphic(new FontIcon("fth-eye"));
        view.setOnAction(ev -> {
            NavigationUtil.naviguerVersFiche(rootStack, mainContent,
                    "/org/erpklassup/erpklassup/view/Academique/FicheEleve.fxml",
                    (loader, actionRetour) -> {
                        FicheEleveController ctrl = loader.getController();
                        if (ctrl != null) ctrl.initData(e.idEleve(), actionRetour);
                    });
        });
        menu.getItems().add(view);

        MenuItem del = new MenuItem("Supprimer");
        del.setGraphic(new FontIcon("fth-trash-2"));
        del.setStyle("-fx-text-fill: #EF4444;");
        del.setOnAction(ev -> supprimerEleve(e));
        menu.getItems().add(del);

        menu.show(btnSource, Side.BOTTOM, 0, 4);
    }

    private void ouvrirModalCreation() {
        WizardInscriptionController ctrl = ModalUtil.ouvrirModal(
                getClass(),
                "/org/erpklassup/erpklassup/view/Academique/WizardInscription.fxml",
                "Inscription d'un élève",
                getStage(),
                1040, 720
        );
        if (ctrl != null) {
            ctrl.initData(this.idEcoleCourante, () -> paginationController.rafraichirPageCourante());
        }
    }

    private void ouvrirModalEdition(EleveLigne e) {
        if (e == null) return;
        ToastNotification.info(getStage(), "Ouverture de la modification de " + e.nomCompletAffiche() + " (à implémenter).");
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
                        ToastNotification.succes(getStage(), "Élève supprimé.");
                        paginationController.rafraichirPageCourante();
                    }),
                    err -> Platform.runLater(() -> ToastNotification.erreur(getStage(), err.getMessage()))
            );
        }
    }
}