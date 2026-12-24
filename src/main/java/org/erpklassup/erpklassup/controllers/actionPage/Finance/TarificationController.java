// controllers/actionPage/Finance/TarificationController.java
package org.erpklassup.erpklassup.controllers.actionPage.Finance;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.erpklassup.erpklassup.models.Finance.Tarification;
import org.erpklassup.erpklassup.models.Finance.TypeFrais;
import org.erpklassup.erpklassup.models.module2.AnneeScolaire;
import org.erpklassup.erpklassup.models.module2.Filiere;
import org.erpklassup.erpklassup.models.module2.Niveau;
import org.erpklassup.erpklassup.service.Finance.TarificationService;
import org.erpklassup.erpklassup.service.Finance.TypeFraisService;
import org.erpklassup.erpklassup.service.RBAC.AuditService;
import org.erpklassup.erpklassup.service.RBAC.SessionManager;
import org.erpklassup.erpklassup.service.module2.AcademiqueService;
import org.erpklassup.erpklassup.util.AlertUtil;
import org.erpklassup.erpklassup.util.AutoRefreshService;
import org.erpklassup.erpklassup.util.ModalUtil;
import org.erpklassup.erpklassup.util.ToastNotification;
import org.erpklassup.erpklassup.util.VueDisposable;
import org.kordamp.ikonli.javafx.FontIcon;

import java.math.BigDecimal;
import java.net.URL;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class TarificationController implements Initializable, VueDisposable {

    /* ============================================================
       CHAMPS FXML
       ============================================================ */
    @FXML private StackPane rootStack;

    @FXML private TextField searchField;
    @FXML private Button btnClearSearch;
    @FXML private ComboBox<AnneeScolaire> comboAnnee;
    @FXML private ComboBox<Niveau> comboNiveau;
    @FXML private Button btnNouveau;

    @FXML private TableView<Tarification> tableTarifs;
    @FXML private TableColumn<Tarification, String> colTypeFrais;
    @FXML private TableColumn<Tarification, String> colNiveau;
    @FXML private TableColumn<Tarification, String> colFiliere;
    @FXML private TableColumn<Tarification, String> colMontant;
    @FXML private TableColumn<Tarification, String> colEcheance;
    @FXML private TableColumn<Tarification, String> colTypeInscription;

    @FXML private Label lblTotal;
    @FXML private Pagination paginationTarifs;

    /* ============================================================
       CONSTANTES & ÉTAT
       ============================================================ */
    private static final int ELEMENTS_PAR_PAGE = 20;
    private static final Duration PERIODE_REFRESH = Duration.seconds(15);
    private static final DateTimeFormatter FORMAT_DATE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final TarificationService tarificationService = new TarificationService();
    private final TypeFraisService typeFraisService = new TypeFraisService();
    private final AcademiqueService academiqueService = new AcademiqueService();
    private final AuditService auditService = new AuditService();
    private final PauseTransition debounceRecherche = new PauseTransition(Duration.millis(350));

    private String idEcoleCourante;
    private AutoRefreshService<List<Tarification>> autoRefresh;

    /** Liste filtrée courante (avant pagination) */
    private List<Tarification> dernierResultatFiltre = List.of();

    /** Cache des libellés */
    private final Map<String, String> cacheTypeFrais = new HashMap<>();
    private final Map<String, String> cacheNiveau = new HashMap<>();
    private final Map<String, String> cacheFiliere = new HashMap<>();

    /* ============================================================
       INITIALISATION
       ============================================================ */
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        this.idEcoleCourante = SessionManager.getInstance().getIdEcoleCourante();

        tableTarifs.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        configurerTable();
        configurerRecherche();
        configurerPagination();
        configurerFiltres();
        configurerMenuContextuel();
        configurerActions();
        configurerAnneeActive();

        if (idEcoleCourante == null) {
            tableTarifs.setPlaceholder(new Label("Aucune école sélectionnée."));
            return;
        }

        chargerReferentielsFiltres();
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
       ANNÉE ACTIVE (SessionManager) — verrouillée dans le ComboBox
       ============================================================ */
    private void configurerAnneeActive() {
        if (comboAnnee == null) return;

        AnneeScolaire anneeActive = SessionManager.getInstance().getAnneeActive();

        if (anneeActive == null) {
            comboAnnee.setItems(FXCollections.observableArrayList());
            comboAnnee.setDisable(true);
            comboAnnee.setPromptText("Aucune année active");
            return;
        }

        comboAnnee.setItems(FXCollections.observableArrayList(anneeActive));
        comboAnnee.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(AnneeScolaire item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "—" : item.getLibelle());
            }
        });
        comboAnnee.setButtonCell(comboAnnee.getCellFactory().call(null));
        comboAnnee.getSelectionModel().select(anneeActive);
        comboAnnee.setDisable(true);   // verrouillé sur l'année active
    }

    /* ============================================================
       RÉFÉRENTIELS (niveau + caches)
       ============================================================ */
    private void chargerReferentielsFiltres() {
        // --- Niveaux ---
        academiqueService.listerNiveauxParEcoleAsync(idEcoleCourante, niveaux -> Platform.runLater(() -> {
            List<Niveau> items = new ArrayList<>();
            items.add(null);
            if (niveaux != null) {
                items.addAll(niveaux);
                for (Niveau n : niveaux) cacheNiveau.put(n.getId(), n.getNomNiveau());
            }
            comboNiveau.setItems(FXCollections.observableArrayList(items));
            comboNiveau.setCellFactory(lv -> new ListCell<>() {
                @Override protected void updateItem(Niveau item, boolean empty) {
                    super.updateItem(item, empty);
                    setText(empty || item == null ? "Tous les niveaux" : item.getNomNiveau());
                }
            });
            comboNiveau.setButtonCell(comboNiveau.getCellFactory().call(null));
            comboNiveau.getSelectionModel().selectFirst();
        }), err -> Platform.runLater(() ->
                ToastNotification.erreur(getStage(), "Erreur niveaux : " + err.getMessage())));

        // --- Types de frais (pour libellés) ---
        typeFraisService.listerParEcoleAsync(idEcoleCourante, types -> Platform.runLater(() -> {
            if (types != null) {
                for (TypeFrais tf : types)
                    cacheTypeFrais.put(tf.getIdTypeFrais(), tf.getLibelle());
            }
            if (autoRefresh != null) autoRefresh.restartNow();
        }), err -> Platform.runLater(() -> {
            if (err != null) err.printStackTrace();
        }));

        // --- Filières (pour libellés) ---
        academiqueService.listerFilieresParEcoleAsync(idEcoleCourante, filieres -> Platform.runLater(() -> {
            if (filieres != null) {
                for (Filiere f : filieres)
                    cacheFiliere.put(f.getId(), f.getNomFiliere());
            }
            if (autoRefresh != null) autoRefresh.restartNow();
        }), err -> Platform.runLater(() -> {
            if (err != null) err.printStackTrace();
        }));
    }

    /* ============================================================
       AUTO-REFRESH
       ============================================================ */
    private void initialiserServiceRafraichissementAuto() {
        autoRefresh = new AutoRefreshService<List<Tarification>>(PERIODE_REFRESH)
                .loader(this::chargerTarifsPourRefresh)
                .onSuccess(this::appliquerResultatRefresh)
                .onFailure(err -> {
                    tableTarifs.setPlaceholder(
                            new Label("Erreur de chargement des tarifs."));
                    if (err != null) err.printStackTrace();
                })
                .start();

        tableTarifs.setPlaceholder(new Label("Chargement…"));
    }

    private List<Tarification> chargerTarifsPourRefresh() {
        if (idEcoleCourante == null) return List.of();
        List<Tarification> liste = tarificationService.listerParEcole(idEcoleCourante);
        return liste != null ? liste : List.of();
    }

    private void appliquerResultatRefresh(List<Tarification> source) {
        if (source == null) source = List.of();

        // Filtre année active (verrouillée dans comboAnnee)
        AnneeScolaire annee = comboAnnee != null
                ? comboAnnee.getSelectionModel().getSelectedItem() : null;
        String idAnnee = (annee != null) ? annee.getId() : null;

        // Filtre niveau
        Niveau niveau = comboNiveau != null
                ? comboNiveau.getSelectionModel().getSelectedItem() : null;
        String idNiveau = (niveau != null) ? niveau.getId() : null;

        // Filtre texte
        String filtre = searchField != null && searchField.getText() != null
                ? searchField.getText().trim().toLowerCase() : "";

        List<Tarification> filtres = new ArrayList<>();
        for (Tarification t : source) {
            boolean matchAnnee = idAnnee == null || idAnnee.equals(t.getIdAnnee());
            boolean matchNiveau = idNiveau == null || idNiveau.equals(t.getIdNiveau());
            boolean matchTexte = filtre.isEmpty()
                    || contient(cacheTypeFrais.get(t.getIdTypeFrais()), filtre)
                    || contient(cacheNiveau.get(t.getIdNiveau()), filtre)
                    || contient(cacheFiliere.get(t.getIdFiliere()), filtre)
                    || contient(formaterTypeInscription(t.getTypeInscriptionCible()), filtre)
                    || contient(formaterMontant(t.getMontant()), filtre);

            if (matchAnnee && matchNiveau && matchTexte) filtres.add(t);
        }

        this.dernierResultatFiltre = filtres;

        int pageIndexActuel = paginationTarifs != null
                ? paginationTarifs.getCurrentPageIndex() : 0;
        int nombrePages = Math.max(1,
                (int) Math.ceil((double) filtres.size() / ELEMENTS_PAR_PAGE));

        if (paginationTarifs != null) {
            paginationTarifs.setPageCount(nombrePages);
            if (pageIndexActuel >= nombrePages) {
                paginationTarifs.setCurrentPageIndex(0);
                pageIndexActuel = 0;
            }
        }

        mettreAJourPageTable(pageIndexActuel);

        if (lblTotal != null) {
            lblTotal.setText(filtres.size()
                    + " tarif" + (filtres.size() > 1 ? "s" : ""));
        }

        tableTarifs.setPlaceholder(new Label(
                filtres.isEmpty()
                        ? (filtre.isEmpty()
                           ? "Aucun tarif configuré pour cette année."
                           : "Aucun résultat pour « " + filtre + " ».")
                        : "Aucun tarif."));
    }

    private void mettreAJourPageTable(int pageIndex) {
        if (dernierResultatFiltre.isEmpty()) {
            tableTarifs.setItems(FXCollections.observableArrayList());
            return;
        }
        int indexDebut = pageIndex * ELEMENTS_PAR_PAGE;
        int indexFin = Math.min(indexDebut + ELEMENTS_PAR_PAGE,
                dernierResultatFiltre.size());
        if (indexDebut < dernierResultatFiltre.size()) {
            tableTarifs.setItems(FXCollections.observableArrayList(
                    dernierResultatFiltre.subList(indexDebut, indexFin)));
        } else {
            tableTarifs.setItems(FXCollections.observableArrayList());
        }
    }

    private void relancerServiceImmediatement() {
        if (autoRefresh != null) autoRefresh.restartNow();
    }

    /* ============================================================
       CONFIGURATION TABLE — avec icône fth-grid (icon-orange)
       ============================================================ */
    private void configurerTable() {
        // Colonne TYPE DE FRAIS : icône fth-grid + libellé
        colTypeFrais.setCellValueFactory(d -> new SimpleStringProperty(
                cacheTypeFrais.getOrDefault(d.getValue().getIdTypeFrais(), "-")));
        colTypeFrais.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String libelle, boolean empty) {
                super.updateItem(libelle, empty);
                if (empty || libelle == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                FontIcon icone = new FontIcon("fth-grid");
                icone.setIconSize(14);
                icone.getStyleClass().add("icon-orange");

                Label lbl = new Label(libelle);
                lbl.setStyle("-fx-text-fill: #1E293B;");

                HBox box = new HBox(8, icone, lbl);
                box.setAlignment(Pos.CENTER_LEFT);
                setGraphic(box);
                setText(null);
            }
        });

        colNiveau.setCellValueFactory(d -> new SimpleStringProperty(
                cacheNiveau.getOrDefault(d.getValue().getIdNiveau(), "-")));

        colFiliere.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getIdFiliere() == null
                        ? "Toutes"
                        : cacheFiliere.getOrDefault(d.getValue().getIdFiliere(), "-")));

        colMontant.setCellValueFactory(d -> new SimpleStringProperty(
                formaterMontant(d.getValue().getMontant())));

        colEcheance.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getDateEcheance() != null
                        ? d.getValue().getDateEcheance().format(FORMAT_DATE)
                        : "—"));

        colTypeInscription.setCellValueFactory(d -> new SimpleStringProperty(
                formaterTypeInscription(d.getValue().getTypeInscriptionCible())));

        tableTarifs.setItems(FXCollections.observableArrayList());
    }

    private String formaterMontant(BigDecimal montant) {
        if (montant == null) return "-";
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.FRANCE);
        nf.setMaximumFractionDigits(0);
        return nf.format(montant);
    }

    private String formaterTypeInscription(String cible) {
        if (cible == null) return "-";
        return switch (cible) {
            case "TOUS" -> "Tous";
            case "NOUVELLE" -> "Nouvelle";
            case "REINSCRIPTION" -> "Réinscription";
            case "TRANSFERT" -> "Transfert";
            default -> cible;
        };
    }

    /* ============================================================
       RECHERCHE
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
       PAGINATION
       ============================================================ */
    private void configurerPagination() {
        if (paginationTarifs != null) {
            paginationTarifs.currentPageIndexProperty().addListener(
                    (obs, anciennePage, nouvellePage) ->
                            mettreAJourPageTable(nouvellePage.intValue()));
        }
    }

    /* ============================================================
       FILTRES
       ============================================================ */
    private void configurerFiltres() {
        // comboAnnee est verrouillé sur l'année active → pas de listener nécessaire
        if (comboNiveau != null) {
            comboNiveau.valueProperty().addListener((o, a, n) -> relancerServiceImmediatement());
        }
    }

    /* ============================================================
       MENU CONTEXTUEL
       ============================================================ */
    private void configurerMenuContextuel() {
        tableTarifs.setRowFactory(tv -> {
            TableRow<Tarification> row = new TableRow<>();
            ContextMenu contextMenu = new ContextMenu();

            MenuItem itemModifier = new MenuItem("Modifier");
            itemModifier.setGraphic(new FontIcon("fth-edit-2"));
            itemModifier.setOnAction(e -> ouvrirModalEdition(row.getItem()));

            MenuItem itemSupprimer = new MenuItem("Supprimer");
            itemSupprimer.setGraphic(new FontIcon("fth-trash-2"));
            itemSupprimer.setStyle("-fx-text-fill: #EF4444;");
            itemSupprimer.setOnAction(e -> supprimerTarif(row.getItem()));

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
        TarificationFormController ctrl = ModalUtil.ouvrirModal(
                getClass(),
                "/org/erpklassup/erpklassup/view/Finance/grille-modal.fxml",
                "Nouveau tarif",
                getStage(),
                580, 680
        );
        if (ctrl != null) {
            ctrl.initData(idEcoleCourante, null, this::relancerServiceImmediatement);
        }
    }

    private void ouvrirModalEdition(Tarification t) {
        if (t == null) return;
        TarificationFormController ctrl = ModalUtil.ouvrirModal(
                getClass(),
                "/org/erpklassup/erpklassup/view/Finance/grille-modal.fxml",
                "Modifier le tarif",
                getStage(),
                580, 680
        );
        if (ctrl != null) {
            ctrl.initData(idEcoleCourante, t, this::relancerServiceImmediatement);
        }
    }

    private void supprimerTarif(Tarification t) {
        if (t == null) return;

        if (tarificationService.estUtilise(t.getIdTarification())) {
            ToastNotification.avertissement(getStage(),
                    "Ce tarif est déjà utilisé sur une facture ou une échéance.");
            return;
        }

        boolean confirme = AlertUtil.afficherConfirmation(
                "Suppression",
                "Supprimer ce tarif ?",
                getStage());
        if (!confirme) return;

        long version = t.getVersion() != null ? t.getVersion() : 1L;
        tarificationService.supprimerAsync(idEcoleCourante, t.getIdTarification(), version,
                () -> Platform.runLater(() -> {
                    auditService.tracerActionAsync("FINANCE", "SUPPRESSION_TARIFICATION",
                            "Tarif supprimé : " + t.getIdTarification());
                    ToastNotification.succes(getStage(), "Tarif supprimé.");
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