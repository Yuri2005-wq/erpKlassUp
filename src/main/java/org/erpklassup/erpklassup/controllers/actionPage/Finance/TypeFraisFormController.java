// controllers/actionPage/Finance/TypeFraisFormController.java
package org.erpklassup.erpklassup.controllers.actionPage.Finance;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.stage.Stage;
import org.erpklassup.erpklassup.models.Finance.TypeFrais;
import org.erpklassup.erpklassup.service.Finance.TypeFraisService;
import org.erpklassup.erpklassup.service.RBAC.AuditService;
import org.erpklassup.erpklassup.service.RBAC.SessionManager;
import org.erpklassup.erpklassup.util.ToastNotification;
import org.erpklassup.erpklassup.util.ValidationUtil;
import org.kordamp.ikonli.javafx.FontIcon;

import java.net.URL;
import java.util.ResourceBundle;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class TypeFraisFormController implements Initializable {

    /* ============================================================
       CHAMPS FXML
       ============================================================ */
    @FXML private FontIcon iconModal;
    @FXML private Label lblTitreModal;
    @FXML private Label lblSousTitreModal;

    @FXML private TextField txtCode;
    @FXML private ComboBox<String> comboCategorie;

    @FXML private TextField txtLibelle;

    @FXML private ComboBox<String> comboBeneficiaire;
    @FXML private TextArea txtDescription;
    @FXML private CheckBox chkObligatoire;

    // Champs d'erreur présents dans le FXML mais plus utilisés :
    // on les laisse déclarés pour ne pas casser le FXML, mais ils restent masqués.
    @FXML private Label errCode;
    @FXML private Label errLibelle;
    @FXML private Label errGlobal;

    @FXML private Button btnAnnuler;
    @FXML private Button btnEnregistrer;

    /* ============================================================
       SERVICES & ÉTAT
       ============================================================ */
    private final TypeFraisService typeFraisService = new TypeFraisService();
    private final AuditService auditService = new AuditService();

    private String idEcoleCourante;
    private Runnable callbackRefresh;
    private TypeFrais typeFraisEnEdition;   // null = création

    /* ============================================================
       INITIALISATION
       ============================================================ */
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        this.idEcoleCourante = SessionManager.getInstance().getIdEcoleCourante();

        // Catégories autorisées par le CHECK SQL
        comboCategorie.setItems(FXCollections.observableArrayList(
                "SCOLARITE", "FRAIS_INSCRIPTION", "APEE", "EXAMEN",
                "PENSION", "TRANSPORT", "CANTINE", "TENUE", "ASSURANCE", "DIVERS"));

        // Bénéficiaires autorisés par le CHECK SQL
        comboBeneficiaire.setItems(FXCollections.observableArrayList("ECOLE", "APEE"));
        comboBeneficiaire.getSelectionModel().selectFirst();

        chkObligatoire.setSelected(true);

        // --- Validation & normalisation via ValidationUtil ---
        ValidationUtil.forcerMajuscules(txtCode);          // code TOUJOURS en majuscules
        ValidationUtil.forcerLongueurMax(txtCode, 20, getStage());
        ValidationUtil.trimAuBlur(txtCode);
        ValidationUtil.trimAuBlur(txtLibelle);
        ValidationUtil.forcerLongueurMax(txtLibelle, 100, getStage());

        // Les labels d'erreur ne sont plus utilisés : on les masque définitivement.
        masquerLabelsErreur();
    }

    private void masquerLabelsErreur() {
        if (errCode != null)    { errCode.setVisible(false);    errCode.setManaged(false); }
        if (errLibelle != null) { errLibelle.setVisible(false); errLibelle.setManaged(false); }
        if (errGlobal != null)  { errGlobal.setVisible(false);  errGlobal.setManaged(false); }
    }

    /**
     * Point d'entrée unique pour la création ou l'édition.
     * @param idEcole identifiant de l'école
     * @param existant null → création ; non null → édition
     * @param onRefresh callback appelé après succès
     */
    public void initData(String idEcole, TypeFrais existant, Runnable onRefresh) {
        this.idEcoleCourante = (idEcole != null) ? idEcole
                : SessionManager.getInstance().getIdEcoleCourante();
        this.callbackRefresh = onRefresh;
        this.typeFraisEnEdition = existant;

        if (existant != null) {
            configurerModeEdition(existant);
        } else {
            configurerModeCreation();
        }
    }

    private void configurerModeCreation() {
        lblTitreModal.setText("Nouveau type de frais");
        lblSousTitreModal.setText("Définissez la nature du frais");
        btnEnregistrer.setText("Enregistrer");
    }

    private void configurerModeEdition(TypeFrais tf) {
        lblTitreModal.setText("Modifier le type de frais");
        lblSousTitreModal.setText("Modifiez les informations puis enregistrez");

        txtCode.setText(tf.getCodeFrais());
        txtCode.setDisable(true);   // le code ne change pas après création
        txtLibelle.setText(tf.getLibelle());
        txtDescription.setText(tf.getDescription());
        comboCategorie.setValue(tf.getCategorie());
        comboBeneficiaire.setValue(tf.getBeneficiaire());
        chkObligatoire.setSelected(tf.isEstObligatoireInscription());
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

        TypeFrais tf = construireTypeFrais();
        btnEnregistrer.setDisable(true);

        if (typeFraisEnEdition == null) {
            // Création
            typeFraisService.creerAsync(tf,
                    () -> Platform.runLater(() -> {
                        auditService.tracerActionAsync("FINANCE", "CREATION_TYPE_FRAIS",
                                "Type de frais créé : " + tf.getCodeFrais() + " - " + tf.getLibelle());
                        ToastNotification.succes(getStage(), "Type de frais créé.");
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
            tf.setIdTypeFrais(typeFraisEnEdition.getIdTypeFrais());
            tf.setVersion(typeFraisEnEdition.getVersion());
            typeFraisService.modifierAsync(tf,
                    () -> Platform.runLater(() -> {
                        auditService.tracerActionAsync("FINANCE", "MODIF_TYPE_FRAIS",
                                "Type de frais modifié : " + tf.getCodeFrais());
                        ToastNotification.succes(getStage(), "Type de frais mis à jour.");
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
        // --- Code ---
        String code = txtCode.getText() != null ? txtCode.getText().trim() : "";
        if (code.isEmpty()) {
            ToastNotification.avertissement(getStage(), "Le code est obligatoire.");
            txtCode.requestFocus();
            return false;
        }
        if (code.length() > 20) {
            ToastNotification.avertissement(getStage(),
                    "Le code ne doit pas dépasser 20 caractères.");
            txtCode.requestFocus();
            return false;
        }
        if (typeFraisEnEdition == null
                && typeFraisService.existeCode(idEcoleCourante, code, null)) {
            ToastNotification.avertissement(getStage(),
                    "Ce code existe déjà pour cette école.");
            txtCode.requestFocus();
            return false;
        }

        // --- Libellé ---
        String libelle = txtLibelle.getText() != null ? txtLibelle.getText().trim() : "";
        if (libelle.isEmpty()) {
            ToastNotification.avertissement(getStage(), "Le libellé est obligatoire.");
            txtLibelle.requestFocus();
            return false;
        }
        if (libelle.length() > 100) {
            ToastNotification.avertissement(getStage(),
                    "Le libellé ne doit pas dépasser 100 caractères.");
            txtLibelle.requestFocus();
            return false;
        }

        // --- Catégorie ---
        if (comboCategorie.getValue() == null || comboCategorie.getValue().isBlank()) {
            ToastNotification.avertissement(getStage(), "Veuillez sélectionner une catégorie.");
            comboCategorie.requestFocus();
            return false;
        }

        // --- Bénéficiaire ---
        if (comboBeneficiaire.getValue() == null || comboBeneficiaire.getValue().isBlank()) {
            ToastNotification.avertissement(getStage(),
                    "Veuillez sélectionner un bénéficiaire.");
            comboBeneficiaire.requestFocus();
            return false;
        }

        return true;
    }

    private TypeFrais construireTypeFrais() {
        TypeFrais tf = new TypeFrais();
        tf.setIdEcole(idEcoleCourante);
        tf.setCodeFrais(txtCode.getText().trim().toUpperCase());
        tf.setLibelle(txtLibelle.getText().trim());
        tf.setDescription(texteOuNull(txtDescription.getText()));
        tf.setCategorie(comboCategorie.getValue());
        tf.setBeneficiaire(comboBeneficiaire.getValue());
        tf.setEstObligatoireInscription(chkObligatoire.isSelected());
        return tf;
    }

    private String texteOuNull(String s) {
        return (s != null && !s.isBlank()) ? s.trim() : null;
    }

    /* ============================================================
       HELPERS UI
       ============================================================ */
    private Stage getStage() {
        return (txtCode != null && txtCode.getScene() != null)
                ? (Stage) txtCode.getScene().getWindow()
                : null;
    }

    private void fermerModal() {
        Stage stage = getStage();
        if (stage != null) stage.close();
    }
}