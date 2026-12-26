// controllers/actionPage/Finance/GrilleTarifaireController.java
package org.erpklassup.erpklassup.controllers.actionPage.Finance;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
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
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class GrilleTarifaireController implements Initializable, VueDisposable {

    /* ============================================================
       CHAMPS FXML
       ============================================================ */
    @FXML private StackPane rootStack;
    @FXML private Button btnNouveauTypeFrais;
    @FXML private VBox listeTypesFrais;
    @FXML private Label lblTitreTarifs;
    @FXML private Label lblSousTitreTarifs;
    @FXML private Button btnNouveauTarif;
    @FXML private TableView<Tarification> tableTarifs;
    @FXML private TableColumn<Tarification, String> colNiveau;
    @FXML private TableColumn<Tarification, String> colFiliere;
    @FXML private TableColumn<Tarification, String> colMontant;
    @FXML private TableColumn<Tarification, String> colEcheance;
    @FXML private TableColumn<Tarification, String> colTypeInscription;

    /* ============================================================
       CONSTANTES & ÉTAT
       ============================================================ */
    private static final Duration PERIODE_REFRESH = Duration.seconds(15);
    private static final DateTimeFormatter FORMAT_DATE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final TypeFraisService typeFraisService = new TypeFraisService();
    private final TarificationService tarificationService = new TarificationService();
    private final AcademiqueService academiqueService = new AcademiqueService();
    private final AuditService auditService = new AuditService();

    private String idEcoleCourante;
    private AutoRefreshService<List<TypeFrais>> autoRefreshTypesFrais;
    private AutoRefreshService<List<Tarification>> autoRefreshTarifs;
    private TypeFrais typeFraisSelectionne;

    private final Map<String, String> cacheNiveau = new HashMap<>();
    private final Map<String, String> cacheFiliere = new HashMap<>();

    /* ============================================================
       INITIALISATION
       ============================================================ */
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        this.idEcoleCourante = SessionManager.getInstance().getIdEcoleCourante();

        configurerTableTarifs();

        // ✅ Câblage des boutons (c'était le problème : ces champs n'existaient pas)
        if (btnNouveauTypeFrais != null) {
            btnNouveauTypeFrais.setOnAction(e -> ouvrirModalCreationTypeFrais());
        }
        if (btnNouveauTarif != null) {
            btnNouveauTarif.setOnAction(e -> ouvrirModalCreationTarif());
        }

        if (idEcoleCourante == null) {
            tableTarifs.setPlaceholder(new Label("Aucune école sélectionnée."));
            return;
        }

        chargerReferentiels();
        initialiserAutoRefreshTypesFrais();
        initialiserAutoRefreshTarifs();
    }

    @Override
    public void disposer() {
        if (autoRefreshTypesFrais != null) {
            autoRefreshTypesFrais.dispose();
            autoRefreshTypesFrais = null;
        }
        if (autoRefreshTarifs != null) {
            autoRefreshTarifs.dispose();
            autoRefreshTarifs = null;
        }
    }

    /* ============================================================
       RÉFÉRENTIELS
       ============================================================ */
    private void chargerReferentiels() {
        academiqueService.listerNiveauxParEcoleAsync(idEcoleCourante,
                niveaux -> Platform.runLater(() -> {
                    if (niveaux != null) {
                        for (Niveau n : niveaux) cacheNiveau.put(n.getId(), n.getNomNiveau());
                    }
                    tableTarifs.refresh();
                    chargerFilieres();      // seulement après les niveaux
                }),
                err -> Platform.runLater(() -> {
                    System.err.println("Erreur niveaux : " + err.getMessage());
                    chargerFilieres();
                }));
    }

    private void chargerFilieres() {
        academiqueService.listerFilieresParEcoleAsync(idEcoleCourante,
                filieres -> Platform.runLater(() -> {
                    if (filieres != null) {
                        for (Filiere f : filieres) cacheFiliere.put(f.getId(), f.getNomFiliere());
                    }
                    tableTarifs.refresh();
                }),
                err -> Platform.runLater(() ->
                        System.err.println("Erreur filières : " + err.getMessage())));
    }

    /* ============================================================
       AUTO-REFRESH : types de frais (panneau gauche)
       ============================================================ */
    private void initialiserAutoRefreshTypesFrais() {
        autoRefreshTypesFrais = new AutoRefreshService<List<TypeFrais>>(PERIODE_REFRESH)
                .loader(() -> {
                    if (idEcoleCourante == null) return List.of();
                    List<TypeFrais> liste = typeFraisService.listerParEcole(idEcoleCourante);
                    return liste != null ? liste : List.of();
                })
                .onSuccess(this::afficherCartesTypesFrais)
                .onFailure(err -> {
                    if (err != null) System.err.println("Erreur chargement types de frais : " + err.getMessage());
                })
                .start();
    }

    /* ============================================================
       AUTO-REFRESH : tarifs du type sélectionné (panneau droit)
       ============================================================ */
    private void initialiserAutoRefreshTarifs() {
        autoRefreshTarifs = new AutoRefreshService<List<Tarification>>(PERIODE_REFRESH)
                .loader(() -> {
                    if (idEcoleCourante == null || typeFraisSelectionne == null) return List.of();
                    List<Tarification> tous = tarificationService.listerParEcole(idEcoleCourante);
                    if (tous == null) return List.of();

                    AnneeScolaire anneeActive = SessionManager.getInstance().getAnneeActive();
                    String idAnnee = (anneeActive != null) ? anneeActive.getId() : null;
                    String idTypeFrais = typeFraisSelectionne.getIdTypeFrais();

                    return tous.stream()
                            .filter(t -> idTypeFrais.equals(t.getIdTypeFrais()))
                            .filter(t -> idAnnee == null || idAnnee.equals(t.getIdAnnee()))
                            .toList();
                })
                .onSuccess(this::appliquerResultatTarifs)
                .onFailure(err -> {
                    if (err != null) System.err.println("Erreur chargement tarifs : " + err.getMessage());
                })
                .start();
    }

    private void rafraichirTableTarifs() {
        if (autoRefreshTarifs != null) autoRefreshTarifs.restartNow();
    }

    /* ============================================================
       PANNEAU GAUCHE : cartes
       ============================================================ */
    private void afficherCartesTypesFrais(List<TypeFrais> types) {
        if (types == null) types = List.of();

        String idSelectionne = typeFraisSelectionne != null
                ? typeFraisSelectionne.getIdTypeFrais() : null;

        if (idSelectionne != null) {
            boolean existeEncore = types.stream()
                    .anyMatch(t -> idSelectionne.equals(t.getIdTypeFrais()));
            if (!existeEncore) {
                typeFraisSelectionne = null;
                viderPanneauDroit();
            }
        }

        listeTypesFrais.getChildren().clear();

        if (types.isEmpty()) {
            Label vide = new Label("Aucun type de frais configuré.");
            vide.setStyle("-fx-text-fill: #94A3B8; -fx-padding: 20;");
            listeTypesFrais.getChildren().add(vide);
            return;
        }

        for (TypeFrais tf : types) {
            listeTypesFrais.getChildren().add(creerCarteTypeFrais(tf,
                    tf.getIdTypeFrais().equals(idSelectionne)));
        }
    }

    private VBox creerCarteTypeFrais(TypeFrais tf, boolean selectionne) {
        VBox carte = new VBox(8.0);
        carte.setStyle(selectionne
                ? "-fx-background-color: #EFF6FF; -fx-background-radius: 10; -fx-padding: 14; " +
                  "-fx-border-color: #3B82F6; -fx-border-radius: 10; -fx-border-width: 1.5; -fx-cursor: hand;"
                : "-fx-background-color: #FFFFFF; -fx-background-radius: 10; -fx-padding: 14; " +
                  "-fx-border-color: #E2E8F0; -fx-border-radius: 10; -fx-border-width: 1; -fx-cursor: hand;");

        HBox header = new HBox(10.0);
        header.setAlignment(Pos.CENTER_LEFT);

        FontIcon icone = new FontIcon("fth-tag");
        icone.setIconSize(18);
        icone.getStyleClass().add("icon-orange");

        VBox textes = new VBox(2.0);
        Label lblLibelle = new Label(tf.getLibelle() != null ? tf.getLibelle() : "Sans libellé");
        lblLibelle.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: #16213A;");
        Label lblMeta = new Label(
                (tf.getCodeFrais() != null ? tf.getCodeFrais() : "-")
                        + " · " + formaterCategorie(tf.getCategorie()));
        lblMeta.setStyle("-fx-text-fill: #64748B; -fx-font-size: 11px;");
        textes.getChildren().addAll(lblLibelle, lblMeta);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label badge = new Label(tf.isEstObligatoireInscription() ? "Obligatoire" : "Facultatif");
        badge.getStyleClass().addAll("event-tag",
                tf.isEstObligatoireInscription() ? "tag-orange" : "tag-blue");

        header.getChildren().addAll(icone, textes, spacer, badge);

        HBox actions = new HBox(8.0);
        actions.setAlignment(Pos.CENTER_LEFT);

        Button btnModifier = new Button();
        FontIcon iconEdit = new FontIcon("fth-edit-2");
        iconEdit.setIconSize(13);
        btnModifier.setGraphic(iconEdit);
        btnModifier.getStyleClass().add("btn-icon-light");
        btnModifier.setOnAction(e -> ouvrirModalEditionTypeFrais(tf));

        Button btnSupprimer = new Button();
        FontIcon iconTrash = new FontIcon("fth-trash-2");
        iconTrash.setIconSize(13);
        btnSupprimer.setGraphic(iconTrash);
        btnSupprimer.getStyleClass().addAll("btn-icon-light", "btn-danger-icon");
        btnSupprimer.setOnAction(e -> supprimerTypeFrais(tf));

        actions.getChildren().addAll(btnModifier, btnSupprimer);
        carte.getChildren().addAll(header, actions);

        carte.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY) {
                selectionnerTypeFrais(tf);
            }
        });

        return carte;
    }

    /* ============================================================
       SÉLECTION
       ============================================================ */
    private void selectionnerTypeFrais(TypeFrais tf) {
        this.typeFraisSelectionne = tf;

        AnneeScolaire anneeActive = SessionManager.getInstance().getAnneeActive();
        if (lblTitreTarifs != null) {
            lblTitreTarifs.setText("Tarifs - " + (tf.getLibelle() != null ? tf.getLibelle() : "-"));
        }
        if (lblSousTitreTarifs != null) {
            lblSousTitreTarifs.setText(
                    (tf.getCodeFrais() != null ? tf.getCodeFrais() : "-")
                            + " · " + (anneeActive != null ? anneeActive.getLibelle() : "Aucune année active"));
        }
        if (btnNouveauTarif != null) btnNouveauTarif.setDisable(false);

        if (autoRefreshTypesFrais != null
                && autoRefreshTypesFrais.getDernierResultat() != null) {
            afficherCartesTypesFrais(autoRefreshTypesFrais.getDernierResultat());
        }

        rafraichirTableTarifs();
    }

    private void viderPanneauDroit() {
        if (lblTitreTarifs != null) lblTitreTarifs.setText("Tarifs");
        if (lblSousTitreTarifs != null) lblSousTitreTarifs.setText("Sélectionnez un type de frais à gauche");
        if (btnNouveauTarif != null) btnNouveauTarif.setDisable(true);
        tableTarifs.setItems(FXCollections.observableArrayList());
        tableTarifs.setPlaceholder(new Label("Sélectionnez un type de frais pour voir ses tarifs."));
    }

    /* ============================================================
       TABLE DES TARIFS
       ============================================================ */
    private void configurerTableTarifs() {
        colNiveau.setCellValueFactory(d -> new SimpleStringProperty(
                cacheNiveau.getOrDefault(d.getValue().getIdNiveau(), "-")));
        colFiliere.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().getIdFiliere() == null
                        ? "Toutes"
                        : cacheFiliere.getOrDefault(d.getValue().getIdFiliere(), "-")));
        colMontant.setCellValueFactory(d -> new SimpleStringProperty(
                formaterMontant(d.getValue().getMontant())));
        colEcheance.setCellValueFactory(d -> new SimpleStringProperty(
                d.getValue().resumeEcheance()));
        colTypeInscription.setCellValueFactory(d -> new SimpleStringProperty(
                formaterTypeInscription(d.getValue().getTypeInscriptionCible())));

        tableTarifs.setRowFactory(tv -> {
            TableRow<Tarification> row = new TableRow<>();
            ContextMenu contextMenu = new ContextMenu();

            MenuItem itemVoir = new MenuItem("Voir les détails");
            itemVoir.setGraphic(new FontIcon("fth-eye"));
            itemVoir.setOnAction(e -> ouvrirModalVueTarif(row.getItem()));

            MenuItem itemModifier = new MenuItem("Modifier");
            itemModifier.setGraphic(new FontIcon("fth-edit-2"));
            itemModifier.setOnAction(e -> ouvrirModalEditionTarif(row.getItem()));

            MenuItem itemSupprimer = new MenuItem("Supprimer");
            itemSupprimer.setGraphic(new FontIcon("fth-trash-2"));
            itemSupprimer.setStyle("-fx-text-fill: #EF4444;");
            itemSupprimer.setOnAction(e -> supprimerTarif(row.getItem()));

            contextMenu.getItems().addAll(itemVoir, new SeparatorMenuItem(),
                    itemModifier, itemSupprimer);

            row.contextMenuProperty().bind(
                    javafx.beans.binding.Bindings.when(row.emptyProperty())
                            .then((ContextMenu) null)
                            .otherwise(contextMenu));

            row.setOnMouseClicked(event -> {
                if (!row.isEmpty()
                        && event.getButton() == MouseButton.PRIMARY
                        && event.getClickCount() == 2) {
                    ouvrirModalVueTarif(row.getItem());
                }
            });

            return row;
        });

        tableTarifs.setItems(FXCollections.observableArrayList());
    }

    private void appliquerResultatTarifs(List<Tarification> tarifs) {
        if (tarifs == null) tarifs = List.of();
        tableTarifs.setItems(FXCollections.observableArrayList(tarifs));
        if (tarifs.isEmpty()) {
            tableTarifs.setPlaceholder(new Label(typeFraisSelectionne == null
                    ? "Sélectionnez un type de frais pour voir ses tarifs."
                    : "Aucun tarif défini pour cette année."));
        }
    }

    /* ============================================================
       ACTIONS : création / édition / suppression
       ============================================================ */
    private void ouvrirModalCreationTypeFrais() {
        TypeFraisFormController ctrl = ModalUtil.ouvrirModal(
                getClass(),
                "/org/erpklassup/erpklassup/view/Finance/type-frais-modal.fxml",
                "Nouveau type de frais",
                getStage(),
                520, 640
        );
        if (ctrl != null) {
            ctrl.initData(idEcoleCourante, null, () -> {
                if (autoRefreshTypesFrais != null) autoRefreshTypesFrais.restartNow();
            });
        }
    }

    private void ouvrirModalEditionTypeFrais(TypeFrais tf) {
        if (tf == null) return;
        TypeFraisFormController ctrl = ModalUtil.ouvrirModal(
                getClass(),
                "/org/erpklassup/erpklassup/view/Finance/type-frais-modal.fxml",   // ✅ formulaire (pas -view)
                "Modifier le type de frais",
                getStage(),
                520, 640
        );
        if (ctrl != null) {
            ctrl.initData(idEcoleCourante, tf, () -> {
                if (autoRefreshTypesFrais != null) autoRefreshTypesFrais.restartNow();
                rafraichirTableTarifs();
            });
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
                    if (autoRefreshTypesFrais != null) autoRefreshTypesFrais.restartNow();
                }),
                err -> Platform.runLater(() ->
                        ToastNotification.erreur(getStage(), err.getMessage()))
        );
    }

    private void ouvrirModalCreationTarif() {
        if (typeFraisSelectionne == null) {
            ToastNotification.avertissement(getStage(),
                    "Sélectionnez d'abord un type de frais à gauche.");
            return;
        }
        TarificationFormController ctrl = ModalUtil.ouvrirModal(
                getClass(),
                "/org/erpklassup/erpklassup/view/Finance/grille-modal.fxml",
                "Nouveau tarif",
                getStage(),
                580, 680
        );
        if (ctrl != null) {
            ctrl.initData(idEcoleCourante, null, this::rafraichirTableTarifs);
        }
    }

    private void ouvrirModalEditionTarif(Tarification t) {
        if (t == null) return;
        TarificationFormController ctrl = ModalUtil.ouvrirModal(
                getClass(),
                "/org/erpklassup/erpklassup/view/Finance/grille-modal.fxml",
                "Modifier le tarif",
                getStage(),
                580, 680
        );
        if (ctrl != null) {
            ctrl.initData(idEcoleCourante, t, this::rafraichirTableTarifs);
        }
    }







    private void ouvrirModalVueTarif(Tarification t) {
        if (t == null) return;
        TarificationFormController ctrl = ModalUtil.ouvrirModal(
                getClass(),
                "/org/erpklassup/erpklassup/view/Finance/grille-modal.fxml",      // ✅ même modal, mode lecture seule
                "Détails du tarif",
                getStage(),
                580, 680
        );
        if (ctrl != null) {
            // modeLectureSeule = true → champs verrouillés, "Enregistrer" masqué, "Annuler" → "Fermer"
            ctrl.initData(idEcoleCourante, t, this::rafraichirTableTarifs, true);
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
                "Suppression", "Supprimer ce tarif ?", getStage());
        if (!confirme) return;

        long version = t.getVersion() != null ? t.getVersion() : 1L;
        tarificationService.supprimerAsync(idEcoleCourante, t.getIdTarification(), version,
                () -> Platform.runLater(() -> {
                    auditService.tracerActionAsync("FINANCE", "SUPPRESSION_TARIFICATION",
                            "Tarif supprimé : " + t.getIdTarification());
                    ToastNotification.succes(getStage(), "Tarif supprimé.");
                    rafraichirTableTarifs();
                }),
                err -> Platform.runLater(() ->
                        ToastNotification.erreur(getStage(), err.getMessage()))
        );
    }

    /* ============================================================
       FORMATAGE
       ============================================================ */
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

    private String formaterCategorie(String c) {
        if (c == null) return "-";
        return switch (c) {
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
            default -> c;
        };
    }

    /* ============================================================
       HELPERS
       ============================================================ */
    private Stage getStage() {
        return (rootStack != null && rootStack.getScene() != null)
                ? (Stage) rootStack.getScene().getWindow()
                : null;
    }
}