// controllers/actionPage/Finance/TarificationFormController.java
package org.erpklassup.erpklassup.controllers.actionPage.Finance;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.erpklassup.erpklassup.models.Finance.Tarification;
import org.erpklassup.erpklassup.models.Finance.TrancheTarification;
import org.erpklassup.erpklassup.models.Finance.TypeFrais;
import org.erpklassup.erpklassup.models.module2.AnneeScolaire;
import org.erpklassup.erpklassup.models.module2.Filiere;
import org.erpklassup.erpklassup.models.module2.Niveau;
import org.erpklassup.erpklassup.service.Finance.TarificationService;
import org.erpklassup.erpklassup.service.Finance.TypeFraisService;
import org.erpklassup.erpklassup.service.RBAC.AuditService;
import org.erpklassup.erpklassup.service.RBAC.SessionManager;
import org.erpklassup.erpklassup.service.module2.AcademiqueService;
import org.erpklassup.erpklassup.util.ToastNotification;
import org.erpklassup.erpklassup.util.ValidationUtil;
import org.kordamp.ikonli.javafx.FontIcon;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URL;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class TarificationFormController implements Initializable {

    @FXML private FontIcon iconModal;
    @FXML private Label lblTitreModal;
    @FXML private Label lblSousTitreModal;

    @FXML private ComboBox<AnneeScolaire> comboAnnee;
    @FXML private ComboBox<TypeFrais> comboTypeFrais;
    @FXML private ComboBox<Niveau> comboNiveau;
    @FXML private ComboBox<Filiere> comboFiliere;
    @FXML private ComboBox<String> comboTypeInscription;
    @FXML private TextField txtMontant;

    @FXML private ToggleButton btnUnique;
    @FXML private ToggleButton btnTranches;
    @FXML private VBox zoneUnique;
    @FXML private DatePicker dateEcheance;
    @FXML private VBox zoneTranches;
    @FXML private VBox listeTranches;
    @FXML private Button btnAjouterTranche;
    @FXML private Button btnRepartir;
    @FXML private Label lblRepartition;

    @FXML private Label errMontant;
    @FXML private Label errGlobal;

    @FXML private Button btnAnnuler;
    @FXML private Button btnEnregistrer;

    private final TarificationService tarificationService = new TarificationService();
    private final TypeFraisService typeFraisService = new TypeFraisService();
    private final AcademiqueService academiqueService = new AcademiqueService();
    private final AuditService auditService = new AuditService();

    private String idEcoleCourante;
    private Runnable callbackRefresh;
    private Tarification tarificationEnEdition;   // null = création
    private boolean modeLectureSeule = false;

    private String idTranchePrincipale;

    /* ============================================================
       INITIALISATION
       ============================================================ */
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        idEcoleCourante = SessionManager.getInstance().getIdEcoleCourante();

        comboTypeInscription.setItems(FXCollections.observableArrayList(
                "TOUS", "NOUVELLE", "REINSCRIPTION", "TRANSFERT"));
        comboTypeInscription.getSelectionModel().selectFirst();

        ValidationUtil.forcerMontantFormate(txtMontant);
        txtMontant.textProperty().addListener((obs, a, n) -> actualiserRepartition());

        ToggleGroup mode = new ToggleGroup();
        btnUnique.setToggleGroup(mode);
        btnTranches.setToggleGroup(mode);
        mode.selectedToggleProperty().addListener((obs, ancien, nouveau) -> {
            if (nouveau == null) mode.selectToggle(ancien);
            else afficherMode(nouveau == btnTranches);
        });
        btnUnique.setSelected(true);
        afficherMode(false);

        btnAjouterTranche.setOnAction(e -> ajouterLigne(null));
        btnRepartir.setOnAction(e -> repartirEgalement());

        for (Label l : new Label[]{errMontant, errGlobal}) {
            l.setVisible(false);
            l.setManaged(false);
        }
    }

    /**
     * Point d'entrée unique.
     * @param modeLectureSeule true → l'interface est verrouillée, "Enregistrer" disparaît,
     *                          "Annuler" devient "Fermer". Utilisé pour "Voir les détails".
     */
    public void initData(String idEcole, Tarification existant, Runnable onRefresh,
                         boolean modeLectureSeule) {
        idEcoleCourante = idEcole != null ? idEcole
                : SessionManager.getInstance().getIdEcoleCourante();
        callbackRefresh = onRefresh;
        tarificationEnEdition = existant;
        this.modeLectureSeule = modeLectureSeule;

        configurerAnneeActive();
        btnEnregistrer.setDisable(true);

        chargerReferentiels(() -> {
            if (existant != null) configurerModeEdition(existant);
            else configurerModeCreation();

            if (modeLectureSeule) {
                appliquerModeLectureSeule();
            } else {
                btnEnregistrer.setDisable(false);
            }
        });
    }

    /** Surcharge de commodité — mode édition (lecture seule = false). */
    public void initData(String idEcole, Tarification existant, Runnable onRefresh) {
        initData(idEcole, existant, onRefresh, false);
    }

    /* ============================================================
       MODE LECTURE SEULE
       ============================================================ */
    private void appliquerModeLectureSeule() {
        lblTitreModal.setText("Détails du tarif");
        lblSousTitreModal.setText("Consultation uniquement - lecture seule");

        // Verrouiller tous les champs
        comboAnnee.setDisable(true);
        comboTypeFrais.setDisable(true);
        comboNiveau.setDisable(true);
        comboFiliere.setDisable(true);
        comboTypeInscription.setDisable(true);
        txtMontant.setEditable(false);
        txtMontant.setDisable(true);
        btnUnique.setDisable(true);
        btnTranches.setDisable(true);
        dateEcheance.setDisable(true);
        btnAjouterTranche.setDisable(true);
        btnAjouterTranche.setVisible(false);
        btnAjouterTranche.setManaged(false);
        btnRepartir.setDisable(true);
        btnRepartir.setVisible(false);
        btnRepartir.setManaged(false);
        lblRepartition.setVisible(false);
        lblRepartition.setManaged(false);

        // Verrouiller les lignes de tranches (champs + bouton supprimer)
        for (Node n : listeTranches.getChildren()) {
            if (n instanceof LigneTranche ligne) {
                ligne.appliquerLectureSeule();
            }
        }

        // Le bouton Enregistrer disparaît
        btnEnregistrer.setVisible(false);
        btnEnregistrer.setManaged(false);

        // Le bouton Annuler devient Fermer
        btnAnnuler.setText("Fermer");
        btnAnnuler.setOnAction(e -> fermerModal());
    }

    /** Empêche toute modification de la ligne de tranche. */
    private void verrouillerLigne(LigneTranche ligne) {
        ligne.libelle.setEditable(false);
        ligne.libelle.setDisable(true);
        ligne.montant.setEditable(false);
        ligne.montant.setDisable(true);
        ligne.echeance.setDisable(true);
        ligne.supprimer.setVisible(false);
        ligne.supprimer.setManaged(false);
    }

    /* ============================================================
       MODE DE PAIEMENT ET TRANCHES
       ============================================================ */
    private void afficherMode(boolean parTranches) {
        visible(zoneUnique, !parTranches);
        visible(zoneTranches, parTranches);

        if (parTranches && listeTranches.getChildren().isEmpty()) {
            TrancheTarification premiere = new TrancheTarification(
                    "Tranche 1", null, dateEcheance.getValue());
            premiere.setIdTrancheTarification(idTranchePrincipale);
            ajouterLigne(premiere);
            ajouterLigne(null);
        }
        actualiserRepartition();
    }

    private void visible(Node noeud, boolean valeur) {
        noeud.setVisible(valeur);
        noeud.setManaged(valeur);
    }

    private void ajouterLigne(TrancheTarification tranche) {
        LigneTranche ligne = new LigneTranche(tranche);
        if (ligne.libelle.getText().isBlank()) {
            ligne.libelle.setText("Tranche " + (listeTranches.getChildren().size() + 1));
        }
        ligne.supprimer.setOnAction(e -> {
            listeTranches.getChildren().remove(ligne);
            actualiserRepartition();
        });
        ligne.montant.textProperty().addListener((obs, a, n) -> actualiserRepartition());
        listeTranches.getChildren().add(ligne);

        if (modeLectureSeule) verrouillerLigne(ligne);

        actualiserRepartition();
    }

    private List<LigneTranche> lignes() {
        return listeTranches.getChildren().stream().map(n -> (LigneTranche) n).toList();
    }

    private void repartirEgalement() {
        BigDecimal total = ValidationUtil.lireMontantFormate(txtMontant);
        List<LigneTranche> lignes = lignes();
        if (total == null || lignes.isEmpty()) {
            ToastNotification.avertissement(getStage(), "Saisissez d'abord le montant total.");
            return;
        }
        BigDecimal nombre = BigDecimal.valueOf(lignes.size());
        BigDecimal part = total.divide(nombre, 0, RoundingMode.DOWN);
        BigDecimal reste = total.subtract(part.multiply(nombre));

        for (int i = 0; i < lignes.size(); i++) {
            ValidationUtil.ecrireMontantFormate(lignes.get(i).montant,
                    i == 0 ? part.add(reste) : part);
        }
    }

    private void actualiserRepartition() {
        if (modeLectureSeule) return;   // pas de calcul en lecture seule

        BigDecimal total = ValidationUtil.lireMontantFormate(txtMontant);
        BigDecimal somme = BigDecimal.ZERO;
        for (LigneTranche l : lignes()) {
            BigDecimal m = ValidationUtil.lireMontantFormate(l.montant);
            if (m != null) somme = somme.add(m);
        }

        lblRepartition.getStyleClass().removeAll("equilibre", "ecart");
        if (total == null) {
            lblRepartition.setText("Saisissez le montant total.");
            return;
        }
        int ecart = total.compareTo(somme);
        String difference = enTexte(total.subtract(somme).abs());
        lblRepartition.setText(ecart == 0 ? "Le montant est entièrement réparti."
                : ecart > 0 ? "Reste à répartir : " + difference + " FCFA"
                  : "Dépassement : " + difference + " FCFA");
        lblRepartition.getStyleClass().add(ecart == 0 ? "equilibre" : "ecart");
    }

    private String enTexte(BigDecimal montant) {
        return String.format(java.util.Locale.FRANCE, "%,.0f", montant);
    }

    /** Une ligne de saisie ; conserve l'identifiant de la tranche existante. */
    private static final class LigneTranche extends HBox {
        private final String idTranche;
        private final TextField libelle = new TextField();
        private final TextField montant = new TextField();
        private final DatePicker echeance = new DatePicker();
        private final Button supprimer = new Button();

        private LigneTranche(TrancheTarification source) {
            super(8);
            idTranche = source != null ? source.getIdTrancheTarification() : null;

            libelle.getStyleClass().add("input");
            libelle.setMaxWidth(Double.MAX_VALUE);
            libelle.setPrefWidth(100);
            HBox.setHgrow(libelle, Priority.ALWAYS);

            montant.getStyleClass().add("input");
            montant.setPrefWidth(120);
            montant.setMinWidth(120);
            ValidationUtil.forcerMontantFormate(montant);

            echeance.getStyleClass().add("date-picker-custom");
            echeance.setPrefWidth(140);
            echeance.setMinWidth(140);

            supprimer.setGraphic(new FontIcon("fth-trash-2"));
            supprimer.getStyleClass().addAll("btn-icon-light", "btn-danger-icon");
            supprimer.setTooltip(new Tooltip("Retirer cette tranche"));
            supprimer.setMinWidth(34);

            if (source != null) {
                libelle.setText(source.getLibelle() != null ? source.getLibelle() : "");
                ValidationUtil.ecrireMontantFormate(montant, source.getMontant());
                echeance.setValue(source.getDateEcheance());
            }
            getChildren().addAll(libelle, montant, echeance, supprimer);
        }

        private void appliquerLectureSeule() {
            libelle.setEditable(false);
            libelle.setDisable(true);
            montant.setEditable(false);
            montant.setDisable(true);
            echeance.setDisable(true);
            supprimer.setVisible(false);
            supprimer.setManaged(false);
        }

        private TrancheTarification versModele() {
            TrancheTarification tr = new TrancheTarification(libelle.getText().trim(),
                    ValidationUtil.lireMontantFormate(montant), echeance.getValue());
            tr.setIdTrancheTarification(idTranche);
            return tr;
        }
    }

    /* ============================================================
       ANNÉE ACTIVE ET RÉFÉRENTIELS
       ============================================================ */
    private void configurerAnneeActive() {
        AnneeScolaire active = SessionManager.getInstance().getAnneeActive();
        comboAnnee.setDisable(true);
        if (active == null) {
            comboAnnee.setPromptText("Aucune année active");
            return;
        }
        comboAnnee.setItems(FXCollections.observableArrayList(active));
        comboAnnee.setCellFactory(lv -> cellule(AnneeScolaire::getLibelle, "—"));
        comboAnnee.setButtonCell(comboAnnee.getCellFactory().call(null));
        comboAnnee.getSelectionModel().select(active);
    }

    private <T> ListCell<T> cellule(java.util.function.Function<T, String> texte, String vide) {
        return new ListCell<>() {
            @Override protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? vide : texte.apply(item));
            }
        };
    }

    private void chargerReferentiels(Runnable apres) {
        typeFraisService.listerParEcoleAsync(idEcoleCourante,
                types -> Platform.runLater(() -> {
                    comboTypeFrais.setItems(FXCollections.observableArrayList(
                            types != null ? types : List.of()));
                    comboTypeFrais.setCellFactory(lv -> cellule(TypeFrais::getLibelle, "Sélectionner…"));
                    comboTypeFrais.setButtonCell(comboTypeFrais.getCellFactory().call(null));
                    chargerNiveaux(apres);
                }),
                err -> signaler("Erreur types de frais : ", err));
    }

    private void chargerNiveaux(Runnable apres) {
        academiqueService.listerNiveauxParEcoleAsync(idEcoleCourante,
                niveaux -> Platform.runLater(() -> {
                    comboNiveau.setItems(FXCollections.observableArrayList(
                            niveaux != null ? niveaux : List.of()));
                    comboNiveau.setCellFactory(lv -> cellule(Niveau::getNomNiveau, "Sélectionner…"));
                    comboNiveau.setButtonCell(comboNiveau.getCellFactory().call(null));
                    chargerFilieres(apres);
                }),
                err -> signaler("Erreur niveaux : ", err));
    }

    private void chargerFilieres(Runnable apres) {
        academiqueService.listerFilieresParEcoleAsync(idEcoleCourante,
                filieres -> Platform.runLater(() -> {
                    List<Filiere> liste = new ArrayList<>();
                    liste.add(null);
                    if (filieres != null) liste.addAll(filieres);
                    comboFiliere.setItems(FXCollections.observableArrayList(liste));
                    comboFiliere.setCellFactory(lv -> cellule(Filiere::getNomFiliere, "Toutes les filières"));
                    comboFiliere.setButtonCell(comboFiliere.getCellFactory().call(null));
                    comboFiliere.getSelectionModel().selectFirst();
                    apres.run();
                }),
                err -> signaler("Erreur filières : ", err));
    }

    private void signaler(String prefixe, Throwable err) {
        Platform.runLater(() ->
                ToastNotification.erreur(getStage(), prefixe + err.getMessage()));
    }

    /* ============================================================
       CRÉATION / ÉDITION
       ============================================================ */
    private void configurerModeCreation() {
        lblTitreModal.setText("Nouveau tarif");
        lblSousTitreModal.setText("Associez un type de frais à un niveau");
    }

    private void configurerModeEdition(Tarification t) {
        lblTitreModal.setText("Modifier le tarif");
        lblSousTitreModal.setText("Modifiez les informations puis enregistrez");

        selectionnerParId(comboTypeFrais, t.getIdTypeFrais(), TypeFrais::getIdTypeFrais);
        selectionnerParId(comboNiveau, t.getIdNiveau(), Niveau::getId);
        selectionnerParId(comboFiliere, t.getIdFiliere(), Filiere::getId);
        comboTypeInscription.setValue(t.getTypeInscriptionCible());
        ValidationUtil.ecrireMontantFormate(txtMontant, t.getMontant());

        List<TrancheTarification> tranches = t.getTranches();
        if (tranches.isEmpty()) return;
        idTranchePrincipale = tranches.get(0).getIdTrancheTarification();

        if (t.estPaiementUnique()) {
            dateEcheance.setValue(tranches.get(0).getDateEcheance());
        } else {
            tranches.forEach(this::ajouterLigne);
            btnTranches.setSelected(true);
        }
    }

    private <T> void selectionnerParId(ComboBox<T> combo, String id,
                                       java.util.function.Function<T, String> idExtractor) {
        if (id == null) return;
        for (T item : combo.getItems()) {
            if (item != null && id.equals(idExtractor.apply(item))) {
                combo.setValue(item);
                return;
            }
        }
    }

    /* ============================================================
       ACTIONS
       ============================================================ */
    @FXML
    private void handleAnnuler() {
        fermerModal();
    }

    @FXML
    private void handleEnregistrer() {
        if (modeLectureSeule) return;

        if (!validerFormulaire()) return;

        Tarification t = construireTarification();
        boolean creation = tarificationEnEdition == null;
        btnEnregistrer.setDisable(true);

        Runnable succes = () -> Platform.runLater(() -> {
            auditService.tracerActionAsync("FINANCE",
                    creation ? "CREATION_TARIFICATION" : "MODIF_TARIFICATION",
                    creation ? "Tarif créé pour niveau " + t.getIdNiveau()
                            : "Tarif modifié : " + t.getIdTarification());
            ToastNotification.succes(getStage(), creation ? "Tarif créé." : "Tarif mis à jour.");
            if (callbackRefresh != null) callbackRefresh.run();
            fermerModal();
        });
        java.util.function.Consumer<Throwable> echec = err -> Platform.runLater(() -> {
            btnEnregistrer.setDisable(false);
            ToastNotification.erreur(getStage(), err.getMessage());
        });

        if (creation) tarificationService.creerAsync(t, succes, echec);
        else tarificationService.modifierAsync(t, succes, echec);
    }

    private boolean validerFormulaire() {
        if (comboAnnee.getValue() == null && tarificationEnEdition == null)
            return refuser("Aucune année scolaire active.", comboAnnee);
        if (comboTypeFrais.getValue() == null)
            return refuser("Sélectionnez un type de frais.", comboTypeFrais);
        if (comboNiveau.getValue() == null)
            return refuser("Sélectionnez un niveau.", comboNiveau);
        if (ValidationUtil.lireMontantFormate(txtMontant) == null)
            return refuser("Saisissez le montant total.", txtMontant);
        if (btnTranches.isSelected() && lignes().size() < 2)
            return refuser("Ajoutez au moins deux tranches ou choisissez le paiement unique.",
                    btnAjouterTranche);
        return true;
    }

    private boolean refuser(String message, Node champ) {
        ToastNotification.avertissement(getStage(), message);
        champ.requestFocus();
        return false;
    }

    private Tarification construireTarification() {
        Tarification t = new Tarification();
        t.setIdEcole(idEcoleCourante);
        t.setIdAnnee(tarificationEnEdition != null
                ? tarificationEnEdition.getIdAnnee() : comboAnnee.getValue().getId());
        t.setIdTypeFrais(comboTypeFrais.getValue().getIdTypeFrais());
        t.setIdNiveau(comboNiveau.getValue().getId());
        t.setIdFiliere(comboFiliere.getValue() != null ? comboFiliere.getValue().getId() : null);
        t.setTypeInscriptionCible(comboTypeInscription.getValue());
        t.setMontant(ValidationUtil.lireMontantFormate(txtMontant));

        if (tarificationEnEdition != null) {
            t.setIdTarification(tarificationEnEdition.getIdTarification());
            t.setVersion(tarificationEnEdition.getVersion());
        }

        if (btnTranches.isSelected()) {
            t.setTranches(lignes().stream().map(LigneTranche::versModele).toList());
        } else {
            LocalDate date = dateEcheance.getValue();
            TrancheTarification unique =
                    new TrancheTarification("Paiement unique", t.getMontant(), date);
            unique.setIdTrancheTarification(idTranchePrincipale);
            t.setTranches(List.of(unique));
        }
        return t;
    }

    private Stage getStage() {
        return txtMontant.getScene() != null ? (Stage) txtMontant.getScene().getWindow() : null;
    }

    private void fermerModal() {
        Stage stage = getStage();
        if (stage != null) stage.close();
    }
}