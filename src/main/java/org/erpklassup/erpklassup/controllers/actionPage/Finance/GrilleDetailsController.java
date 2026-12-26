// controllers/actionPage/Finance/GrilleDetailsController.java
package org.erpklassup.erpklassup.controllers.actionPage.Finance;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Stage;
import org.erpklassup.erpklassup.models.Finance.Tarification;
import org.erpklassup.erpklassup.models.Finance.TypeFrais;
import org.erpklassup.erpklassup.models.module2.AnneeScolaire;
import org.erpklassup.erpklassup.models.module2.Filiere;
import org.erpklassup.erpklassup.models.module2.Niveau;
import org.erpklassup.erpklassup.service.Finance.TarificationService;
import org.erpklassup.erpklassup.service.RBAC.SessionManager;
import org.erpklassup.erpklassup.service.module2.AcademiqueService;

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
public class GrilleDetailsController {

//    private static final DateTimeFormatter FORMAT_DATE =
//            DateTimeFormatter.ofPattern("dd/MM/yyyy");
//
//    @FXML private Label lblTitre;
//    @FXML private Label lblSousTitre;
//    @FXML private Label lblCode;
//    @FXML private Label lblCategorie;
//    @FXML private Label lblBeneficiaire;
//    @FXML private Label lblDescription;
//    @FXML private Label lblTarifsCount;
//    @FXML private Label badgeObligatoire;
//
//    @FXML private TableView<Tarification> tableTarifs;
//    @FXML private TableColumn<Tarification, String> colNiveau;
//    @FXML private TableColumn<Tarification, String> colFiliere;
//    @FXML private TableColumn<Tarification, String> colMontant;
//    @FXML private TableColumn<Tarification, String> colEcheance;
//    @FXML private TableColumn<Tarification, String> colTypeInscription;
//
//    @FXML private Button btnFermer;
//
//    private final TarificationService tarificationService = new TarificationService();
//    private final AcademiqueService academiqueService = new AcademiqueService();
//
//    private String idEcoleCourante;
//    private final Map<String, String> cacheNiveau = new HashMap<>();
//    private final Map<String, String> cacheFiliere = new HashMap<>();
//    private boolean niveauxCharges = false;
//    private boolean filieresChargees = false;
//
//    @Override
//    public void initialize(URL url, ResourceBundle rb) {
//        configurerTable();
//    }
//
//    /**
//     * Point d'entrée unique : affiche les détails d'une grille tarifaire
//     * (le TypeFrais + tous ses tarifs pour l'année active).
//     */
//    public void initData(TypeFrais tf, String idEcole) {
//        this.idEcoleCourante = idEcole;
//
//        if (tf == null) return;
//
//        // En-tête
//        lblTitre.setText(tf.getLibelle() != null ? tf.getLibelle() : "Grille tarifaire");
//        lblCode.setText(tf.getCodeFrais() != null ? tf.getCodeFrais() : "—");
//        lblCategorie.setText(formaterCategorie(tf.getCategorie()));
//        lblBeneficiaire.setText(formaterBeneficiaire(tf.getBeneficiaire()));
//        lblDescription.setText(tf.getDescription() != null && !tf.getDescription().isBlank()
//                ? tf.getDescription() : "—");
//
//        // Badge obligatoire
//        badgeObligatoire.setText(tf.isEstObligatoireInscription() ? "Obligatoire" : "Facultatif");
//        badgeObligatoire.setStyle(tf.isEstObligatoireInscription()
//                ? "-fx-background-color: #FEF3E2; -fx-text-fill: #92400E; -fx-padding: 4 10; " +
//                  "-fx-background-radius: 6; -fx-font-weight: bold;"
//                : "-fx-background-color: #DBEAFE; -fx-text-fill: #1E40AF; -fx-padding: 4 10; " +
//                  "-fx-background-radius: 6; -fx-font-weight: bold;");
//
//        // Sous-titre : année active + code
//        AnneeScolaire active = SessionManager.getInstance().getAnneeActive();
//        lblSousTitre.setText(
//                (tf.getCodeFrais() != null ? tf.getCodeFrais() : "—")
//                        + " · " + (active != null ? active.getLibelle() : "Aucune année active"));
//
//        // 1. Charger les référentiels puis les tarifs
//        chargerReferentiels(() -> chargerTarifs(tf));
//    }
//
//    /* ============================================================
//       RÉFÉRENTIELS (niveaux + filières)
//       ============================================================ */
//    private void chargerReferentiels(Runnable apres) {
//        int[] restant = { 2 };
//        Runnable terminer = () -> {
//            if (--restant[0] == 0 && apres != null) {
//                Platform.runLater(apres);
//            }
//        };
//
//        academiqueService.listerNiveauxParEcoleAsync(idEcoleCourante, niveaux ->
//                        Platform.runLater(() -> {
//                            if (niveaux != null) {
//                                for (Niveau n : niveaux) cacheNiveau.put(n.getId(), n.getNomNiveau());
//                            }
//                            niveauxCharges = true;
//                            terminer.run();
//                        }),
//                err -> Platform.runLater(() -> {
//                    if (err != null) System.err.println("Erreur niveaux : " + err.getMessage());
//                    niveauxCharges = true;
//                    terminer.run();
//                })
//        );
//
//        academiqueService.listerFilieresParEcoleAsync(idEcoleCourante, filieres ->
//                        Platform.runLater(() -> {
//                            if (filieres != null) {
//                                for (Filiere f : filieres) cacheFiliere.put(f.getId(), f.getNomFiliere());
//                            }
//                            filieresChargees = true;
//                            terminer.run();
//                        }),
//                err -> Platform.runLater(() -> {
//                    if (err != null) System.err.println("Erreur filières : " + err.getMessage());
//                    filieresChargees = true;
//                    terminer.run();
//                })
//        );
//    }
//
//    /* ============================================================
//       TARIFS
//       ============================================================ */
//    private void chargerTarifs(TypeFrais tf) {
//        AnneeScolaire active = SessionManager.getInstance().getAnneeActive();
//        String idAnnee = active != null ? active.getId() : null;
//
//        tarificationService.listerParEcoleAsync(idEcoleCourante, tous -> Platform.runLater(() -> {
//            List<Tarification> filtres = (tous == null ? List.<Tarification>of() : tous)
//                    .stream()
//                    .filter(t -> tf.getIdTypeFrais() != null
//                            && tf.getIdTypeFrais().equals(t.getIdTypeFrais()))
//                    .filter(t -> idAnnee == null || idAnnee.equals(t.getIdAnnee()))
//                    .toList();
//
//            tableTarifs.setItems(FXCollections.observableArrayList(filtres));
//            lblTarifsCount.setText("Tarifs (" + filtres.size() + ")");
//
//            if (filtres.isEmpty()) {
//                tableTarifs.setPlaceholder(new Label("Aucun tarif défini pour cette grille."));
//            }
//        }), err -> Platform.runLater(() -> {
//            if (err != null) System.err.println("Erreur tarifs : " + err.getMessage());
//        }));
//    }
//
//    /* ============================================================
//       TABLE
//       ============================================================ */
//    private void configurerTable() {
//        colNiveau.setCellValueFactory(d -> new SimpleStringProperty(
//                libelleNiveau(d.getValue().getIdNiveau())));
//        colFiliere.setCellValueFactory(d -> new SimpleStringProperty(
//                libelleFiliere(d.getValue().getIdFiliere())));
//        colMontant.setCellValueFactory(d -> new SimpleStringProperty(
//                formaterMontant(d.getValue().getMontant())));
//        colEcheance.setCellValueFactory(d -> new SimpleStringProperty(
//                d.getValue().getDateEcheance() != null
//                        ? d.getValue().getDateEcheance().format(FORMAT_DATE) : "—"));
//        colTypeInscription.setCellValueFactory(d -> new SimpleStringProperty(
//                formaterTypeInscription(d.getValue().getTypeInscriptionCible())));
//
//        tableTarifs.setItems(FXCollections.observableArrayList());
//    }
//
//    private String libelleNiveau(String id) {
//        if (id == null) return "—";
//        String l = cacheNiveau.get(id);
//        if (l != null) return l;
//        return niveauxCharges ? "—" : "…";
//    }
//
//    private String libelleFiliere(String id) {
//        if (id == null) return "Toutes";
//        String l = cacheFiliere.get(id);
//        if (l != null) return l;
//        return filieresChargees ? "—" : "…";
//    }
//
//    /* ============================================================
//       FORMATAGE
//       ============================================================ */
//    private String formaterMontant(BigDecimal montant) {
//        if (montant == null) return "—";
//        NumberFormat nf = NumberFormat.getNumberInstance(Locale.FRANCE);
//        nf.setMaximumFractionDigits(0);
//        return nf.format(montant);
//    }
//
//    private String formaterTypeInscription(String cible) {
//        if (cible == null) return "—";
//        return switch (cible) {
//            case "TOUS" -> "Tous";
//            case "NOUVELLE" -> "Nouvelle";
//            case "REINSCRIPTION" -> "Réinscription";
//            case "TRANSFERT" -> "Transfert";
//            default -> cible;
//        };
//    }
//
//    private String formaterCategorie(String c) {
//        if (c == null) return "—";
//        return switch (c) {
//            case "SCOLARITE" -> "Scolarité";
//            case "FRAIS_INSCRIPTION" -> "Frais d'inscription";
//            case "APEE" -> "APEE";
//            case "EXAMEN" -> "Examen";
//            case "PENSION" -> "Pension";
//            case "TRANSPORT" -> "Transport";
//            case "CANTINE" -> "Cantine";
//            case "TENUE" -> "Tenue";
//            case "ASSURANCE" -> "Assurance";
//            case "DIVERS" -> "Divers";
//            default -> c;
//        };
//    }
//
//    private String formaterBeneficiaire(String b) {
//        if (b == null) return "—";
//        return switch (b) {
//            case "ECOLE" -> "École";
//            case "APEE" -> "APEE";
//            default -> b;
//        };
//    }
//
//    /* ============================================================
//       ACTIONS
//       ============================================================ */
//    @FXML
//    private void handleFermer() {
//        Stage stage = (lblTitre != null && lblTitre.getScene() != null)
//                ? (Stage) lblTitre.getScene().getWindow() : null;
//        if (stage != null) stage.close();
//    }
}