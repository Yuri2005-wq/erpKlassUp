package org.erpklassup.erpklassup.controllers.actionPage.Academique;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.ImageView;
import org.erpklassup.erpklassup.service.Academique.EleveService;
import org.erpklassup.erpklassup.util.ToastNotification;
import org.kordamp.ikonli.javafx.FontIcon;

import java.net.URL;
import java.util.ResourceBundle;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class FicheEleveController implements Initializable {

    @FXML private Button btnRetour;
    @FXML private Button btnExporterPdf;
    @FXML private Button btnModifier;
    @FXML private Label lblMatriculeTitre;

    @FXML private ImageView imgAvatar;
    @FXML private Label lblAvatarInitials;
    @FXML private Label lblNomComplet;
    @FXML private Label badgeStatut;
    @FXML private Label lblClasseSexe;
    @FXML private Label lblDateNaissance;
    @FXML private Label lblLieuNaissance;
    @FXML private Label lblNationalite;

    @FXML private Label lblMoyenneGenerale;
    @FXML private Label lblTotalAbsences;
    @FXML private Label lblRangClasse;

    @FXML private Label lblAdresse;
    @FXML private Label lblGroupeSanguin;
    @FXML private Label lblDateInscription;
    @FXML private Label lblMatricule;

    @FXML private Label lblParentNom;
    @FXML private Label lblParentLien;
    @FXML private Button btnAppelerParent;
    @FXML private Button btnEmailParent;

    @FXML private TableView<NoteLigneDto> tableNotes;
    @FXML private TableColumn<NoteLigneDto, String> colMatiere;
    @FXML private TableColumn<NoteLigneDto, Double> colNote;
    @FXML private TableColumn<NoteLigneDto, Integer> colCoef;
    @FXML private TableColumn<NoteLigneDto, String> colAppreciation;

    private final EleveService eleveService = new EleveService();
    private Runnable onRetourAction;
    private String idEleveCourant;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        configurerTableNotes();
    }

    private void configurerTableNotes() {
        if (colMatiere != null) colMatiere.setCellValueFactory(new PropertyValueFactory<>("matiere"));
        if (colNote != null) colNote.setCellValueFactory(new PropertyValueFactory<>("note"));
        if (colCoef != null) colCoef.setCellValueFactory(new PropertyValueFactory<>("coef"));
        if (colAppreciation != null) colAppreciation.setCellValueFactory(new PropertyValueFactory<>("appreciation"));
    }

    /**
     * Initialise les données de la fiche avec l'ID de l'élève et le callback pour le retour en arrière.
     */
    public void initData(String idEleve, Runnable onRetourAction) {
        this.idEleveCourant = idEleve;
        this.onRetourAction = onRetourAction;

        if (btnRetour != null) {
            btnRetour.setOnAction(e -> {
                if (this.onRetourAction != null) {
                    this.onRetourAction.run();
                }
            });
        }

        // Charger les informations détaillées de l'élève depuis le service
        chargerDonneesEleve(idEleve);
    }

    private void chargerDonneesEleve(String idEleve) {
        // Exemple de chargement des données (à adapter selon vos méthodes de service)
        // EleveDetailsDto details = eleveService.recupererDetails(idEleve);
        // Remplir les labels et tableaux ici...
    }

    // DTO interne pour alimenter le tableau des notes de la fiche
    public static class NoteLigneDto {
        private final String matiere;
        private final double note;
        private final int coef;
        private final String appreciation;

        public NoteLigneDto(String matiere, double note, int coef, String appreciation) {
            this.matiere = matiere;
            this.note = note;
            this.coef = coef;
            this.appreciation = appreciation;
        }

        public String getMatiere() { return matiere; }
        public double getNote() { return note; }
        public int getCoef() { return coef; }
        public String getAppreciation() { return appreciation; }
    }
}