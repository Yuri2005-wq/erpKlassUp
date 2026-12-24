// controllers/actionPage/Finance/TarificationFormController.java
package org.erpklassup.erpklassup.controllers.actionPage.Finance;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.stage.Stage;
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
import org.erpklassup.erpklassup.util.ToastNotification;
import org.erpklassup.erpklassup.util.ValidationUtil;
import org.kordamp.ikonli.javafx.FontIcon;

import java.math.BigDecimal;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class TarificationFormController implements Initializable {

    /* ============================================================
       CHAMPS FXML
       ============================================================ */
    @FXML private FontIcon iconModal;
    @FXML private Label lblTitreModal;
    @FXML private Label lblSousTitreModal;

    @FXML private ComboBox<AnneeScolaire> comboAnnee;
    @FXML private ComboBox<TypeFrais> comboTypeFrais;
    @FXML private ComboBox<Niveau> comboNiveau;
    @FXML private ComboBox<Filiere> comboFiliere;
    @FXML private TextField txtMontant;
    @FXML private DatePicker dateEcheance;
    @FXML private ComboBox<String> comboTypeInscription;

    // Labels d'erreur présents dans le FXML mais plus utilisés (masqués)
    @FXML private Label errAnnee;
    @FXML private Label errTypeFrais;
    @FXML private Label errNiveau;
    @FXML private Label errMontant;
    @FXML private Label errGlobal;

    @FXML private Button btnAnnuler;
    @FXML private Button btnEnregistrer;

    /* ============================================================
       SERVICES & ÉTAT
       ============================================================ */
    private final TarificationService tarificationService = new TarificationService();
    private final TypeFraisService typeFraisService = new TypeFraisService();
    private final AcademiqueService academiqueService = new AcademiqueService();
    private final AuditService auditService = new AuditService();

    private String idEcoleCourante;
    private Runnable callbackRefresh;
    private Tarification tarificationEnEdition;   // null = création

    /* ============================================================
       INITIALISATION
       ============================================================ */
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        this.idEcoleCourante = SessionManager.getInstance().getIdEcoleCourante();

        comboTypeInscription.setItems(FXCollections.observableArrayList(
                "TOUS", "NOUVELLE", "REINSCRIPTION", "TRANSFERT"));
        comboTypeInscription.getSelectionModel().selectFirst();

        // --- Validation & normalisation via ValidationUtil ---
        ValidationUtil.forcerMontantFormate(txtMontant);   // chiffres positifs + "1 000 000"
        ValidationUtil.trimAuBlur(txtMontant);

        masquerLabelsErreur();
    }

    private void masquerLabelsErreur() {
        if (errAnnee != null)      { errAnnee.setVisible(false);      errAnnee.setManaged(false); }
        if (errTypeFrais != null)  { errTypeFrais.setVisible(false);  errTypeFrais.setManaged(false); }
        if (errNiveau != null)     { errNiveau.setVisible(false);     errNiveau.setManaged(false); }
        if (errMontant != null)    { errMontant.setVisible(false);    errMontant.setManaged(false); }
        if (errGlobal != null)     { errGlobal.setVisible(false);     errGlobal.setManaged(false); }
    }

    /**
     * Point d'entrée unique pour la création ou l'édition.
     */
    public void initData(String idEcole, Tarification existant, Runnable onRefresh) {
        this.idEcoleCourante = (idEcole != null) ? idEcole
                : SessionManager.getInstance().getIdEcoleCourante();
        this.callbackRefresh = onRefresh;
        this.tarificationEnEdition = existant;

        // 1. Année active (SessionManager) — plus de chargement depuis le service
        configurerAnneeActive();

        // 2. Référentiels (type frais, niveaux, filières)
        chargerReferentiels(() -> {
            if (existant != null) configurerModeEdition(existant);
            else configurerModeCreation();
        });
    }

    /* ============================================================
       ANNÉE ACTIVE (SessionManager)
       ============================================================ */
    private void configurerAnneeActive() {
        AnneeScolaire anneeActive = SessionManager.getInstance().getAnneeActive();

        if (anneeActive == null) {
            comboAnnee.setItems(FXCollections.observableArrayList());
            comboAnnee.setDisable(true);
            comboAnnee.setPromptText("Aucune année active");
            return;
        }

        // On verrouille le ComboBox sur l'année active : seule valeur possible
        comboAnnee.setItems(FXCollections.observableArrayList(anneeActive));
        comboAnnee.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(AnneeScolaire item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "—" : item.getLibelle());
            }
        });
        comboAnnee.setButtonCell(comboAnnee.getCellFactory().call(null));
        comboAnnee.getSelectionModel().select(anneeActive);
        comboAnnee.setDisable(true);   // verrouillé : on ne peut pas changer l'année depuis le modal
    }

    /* ============================================================
       CHARGEMENT DES RÉFÉRENTIELS
       ============================================================ */
    private void chargerReferentiels(Runnable apresChargement) {
        // 1. Types de frais
        typeFraisService.listerParEcoleAsync(idEcoleCourante,
                types -> Platform.runLater(() -> {
                    comboTypeFrais.setItems(FXCollections.observableArrayList(
                            types != null ? types : List.of()));
                    configurerCellTypeFrais();

                    // 2. Niveaux
                    academiqueService.listerNiveauxParEcoleAsync(idEcoleCourante,
                            niveaux -> Platform.runLater(() -> {
                                comboNiveau.setItems(FXCollections.observableArrayList(
                                        niveaux != null ? niveaux : List.of()));
                                configurerCellNiveau();

                                // 3. Filières (optionnel)
                                academiqueService.listerFilieresParEcoleAsync(idEcoleCourante,
                                        filieres -> Platform.runLater(() -> {
                                            List<Filiere> listeF = new ArrayList<>();
                                            listeF.add(null);   // "Toutes les filières"
                                            if (filieres != null) listeF.addAll(filieres);
                                            comboFiliere.setItems(
                                                    FXCollections.observableArrayList(listeF));
                                            configurerCellFiliere();
                                            comboFiliere.getSelectionModel().selectFirst();

                                            if (apresChargement != null) apresChargement.run();
                                        }),
                                        err -> Platform.runLater(() -> {
                                            ToastNotification.erreur(getStage(),
                                                    "Erreur filières : " + err.getMessage());
                                            if (apresChargement != null) apresChargement.run();
                                        })
                                );
                            }),
                            err -> Platform.runLater(() -> {
                                ToastNotification.erreur(getStage(),
                                        "Erreur niveaux : " + err.getMessage());
                                if (apresChargement != null) apresChargement.run();
                            })
                    );
                }),
                err -> Platform.runLater(() -> {
                    ToastNotification.erreur(getStage(),
                            "Erreur types de frais : " + err.getMessage());
                    if (apresChargement != null) apresChargement.run();
                })
        );
    }

    private void configurerCellTypeFrais() {
        comboTypeFrais.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(TypeFrais item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "Sélectionner…" : item.getLibelle());
            }
        });
        comboTypeFrais.setButtonCell(comboTypeFrais.getCellFactory().call(null));
    }

    private void configurerCellNiveau() {
        comboNiveau.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(Niveau item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "Sélectionner…" : item.getNomNiveau());
            }
        });
        comboNiveau.setButtonCell(comboNiveau.getCellFactory().call(null));
    }

    private void configurerCellFiliere() {
        comboFiliere.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(Filiere item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "Toutes les filières" : item.getNomFiliere());
            }
        });
        comboFiliere.setButtonCell(comboFiliere.getCellFactory().call(null));
    }

    /* ============================================================
       MODE CRÉATION / ÉDITION
       ============================================================ */
    private void configurerModeCreation() {
        lblTitreModal.setText("Nouveau tarif");
        lblSousTitreModal.setText("Associez un type de frais à un niveau");
        btnEnregistrer.setText("Enregistrer");
    }

    private void configurerModeEdition(Tarification t) {
        lblTitreModal.setText("Modifier le tarif");
        lblSousTitreModal.setText("Modifiez les informations puis enregistrez");

        // Année : déjà verrouillée sur l'année active
        // (si le tarif édité appartient à une autre année, on prévient)
        AnneeScolaire active = SessionManager.getInstance().getAnneeActive();
        if (active != null && t.getIdAnnee() != null
                && !active.getId().equals(t.getIdAnnee())) {
            ToastNotification.avertissement(getStage(),
                    "Ce tarif appartient à une autre année que l'année active.");
        }

        selectionnerParId(comboTypeFrais, t.getIdTypeFrais(), TypeFrais::getIdTypeFrais);
        selectionnerParId(comboNiveau, t.getIdNiveau(), Niveau::getId);

        if (t.getIdFiliere() != null) {
            selectionnerParId(comboFiliere, t.getIdFiliere(), Filiere::getId);
        } else {
            comboFiliere.getSelectionModel().selectFirst();
        }

        // Montant formaté via ValidationUtil
        ValidationUtil.ecrireMontantFormate(txtMontant, t.getMontant());

        dateEcheance.setValue(t.getDateEcheance());
        comboTypeInscription.setValue(t.getTypeInscriptionCible());
    }

    private <T> void selectionnerParId(ComboBox<T> combo, String id,
                                       java.util.function.Function<T, String> idExtractor) {
        if (id == null || combo.getItems() == null) return;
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
        if (!validerFormulaire()) return;

        Tarification t;
        try {
            t = construireTarification();
        } catch (RuntimeException ex) {
            ToastNotification.erreur(getStage(), ex.getMessage());
            return;
        }

        btnEnregistrer.setDisable(true);

        if (tarificationEnEdition == null) {
            // Création
            tarificationService.creerAsync(t,
                    () -> Platform.runLater(() -> {
                        auditService.tracerActionAsync("FINANCE", "CREATION_TARIFICATION",
                                "Tarif créé pour niveau " + t.getIdNiveau());
                        ToastNotification.succes(getStage(), "Tarif créé.");
                        if (callbackRefresh != null) callbackRefresh.run();
                        fermerModal();
                    }),
                    err -> Platform.runLater(() -> {
                        btnEnregistrer.setDisable(false);
                        ToastNotification.erreur(getStage(), err.getMessage());
                    })
            );
        } else {
            // Modification
            t.setIdTarification(tarificationEnEdition.getIdTarification());
            t.setVersion(tarificationEnEdition.getVersion());
            tarificationService.modifierAsync(t,
                    () -> Platform.runLater(() -> {
                        auditService.tracerActionAsync("FINANCE", "MODIF_TARIFICATION",
                                "Tarif modifié : " + t.getIdTarification());
                        ToastNotification.succes(getStage(), "Tarif mis à jour.");
                        if (callbackRefresh != null) callbackRefresh.run();
                        fermerModal();
                    }),
                    err -> Platform.runLater(() -> {
                        btnEnregistrer.setDisable(false);
                        ToastNotification.erreur(getStage(), err.getMessage());
                    })
            );
        }
    }

    /* ============================================================
       VALIDATION — erreurs notifiées par toast uniquement
       ============================================================ */
    private boolean validerFormulaire() {
        if (comboAnnee.getValue() == null) {
            ToastNotification.avertissement(getStage(),
                    "Aucune année scolaire active. Contactez l'administrateur.");
            return false;
        }
        if (comboTypeFrais.getValue() == null) {
            ToastNotification.avertissement(getStage(),
                    "Veuillez sélectionner un type de frais.");
            comboTypeFrais.requestFocus();
            return false;
        }
        if (comboNiveau.getValue() == null) {
            ToastNotification.avertissement(getStage(),
                    "Veuillez sélectionner un niveau.");
            comboNiveau.requestFocus();
            return false;
        }

        BigDecimal montant = ValidationUtil.lireMontantFormate(txtMontant);
        if (montant == null) {
            ToastNotification.avertissement(getStage(), "Le montant est obligatoire.");
            txtMontant.requestFocus();
            return false;
        }
        if (montant.compareTo(BigDecimal.ZERO) < 0) {
            ToastNotification.avertissement(getStage(),
                    "Le montant doit être positif ou nul.");
            txtMontant.requestFocus();
            return false;
        }

        if (comboTypeInscription.getValue() == null
                || comboTypeInscription.getValue().isBlank()) {
            ToastNotification.avertissement(getStage(),
                    "Veuillez sélectionner un type d'inscription cible.");
            comboTypeInscription.requestFocus();
            return false;
        }

        return true;
    }

    private Tarification construireTarification() {
        BigDecimal montant = ValidationUtil.lireMontantFormate(txtMontant);
        if (montant == null) {
            throw new IllegalStateException("Le montant est obligatoire.");
        }

        Tarification t = new Tarification();
        t.setIdEcole(idEcoleCourante);
        t.setIdAnnee(comboAnnee.getValue().getId());
        t.setIdTypeFrais(comboTypeFrais.getValue().getIdTypeFrais());
        t.setIdNiveau(comboNiveau.getValue().getId());
        t.setIdFiliere(comboFiliere.getValue() != null
                ? comboFiliere.getValue().getId() : null);
        t.setMontant(montant);
        t.setDateEcheance(dateEcheance.getValue());
        t.setTypeInscriptionCible(comboTypeInscription.getValue());
        return t;
    }

    /* ============================================================
       HELPERS UI
       ============================================================ */
    private Stage getStage() {
        return (txtMontant != null && txtMontant.getScene() != null)
                ? (Stage) txtMontant.getScene().getWindow()
                : null;
    }

    private void fermerModal() {
        Stage stage = getStage();
        if (stage != null) stage.close();
    }
}