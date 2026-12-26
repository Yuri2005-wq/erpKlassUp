// controllers/actionPage/Finance/TarificationViewController.java
package org.erpklassup.erpklassup.controllers.actionPage.Finance;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import org.erpklassup.erpklassup.models.Finance.Tarification;
import org.erpklassup.erpklassup.models.module2.AnneeScolaire;
import org.erpklassup.erpklassup.models.module2.Filiere;
import org.erpklassup.erpklassup.models.module2.Niveau;
import org.erpklassup.erpklassup.service.Finance.TypeFraisService;
import org.erpklassup.erpklassup.service.RBAC.SessionManager;
import org.erpklassup.erpklassup.service.module2.AcademiqueService;
import org.erpklassup.erpklassup.util.ModalUtil;

import java.math.BigDecimal;
import java.net.URL;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.ResourceBundle;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class TarificationViewController implements Initializable {

    private static final DateTimeFormatter FORMAT_DATE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML private Label lblTitre;
    @FXML private Label lblSousTitre;
    @FXML private Label lblTypeFrais;
    @FXML private Label lblAnnee;
    @FXML private Label lblNiveau;
    @FXML private Label lblFiliere;
    @FXML private Label lblMontant;
    @FXML private Label lblEcheance;
    @FXML private Label lblTypeInscription;
    @FXML private Button btnFermer;
    @FXML private Button btnModifier;

    private final TypeFraisService typeFraisService = new TypeFraisService();
    private final AcademiqueService academiqueService = new AcademiqueService();

    private Tarification tarification;
    private String idEcoleCourante;
    private Runnable callbackRefresh;

    @Override
    public void initialize(URL url, ResourceBundle rb) { }

    public void initData(Tarification t, String idEcole, Runnable onRefresh) {
        this.tarification = t;
        this.idEcoleCourante = idEcole;
        this.callbackRefresh = onRefresh;
        if (t == null) return;

        lblMontant.setText(formaterMontant(t.getMontant()) + " FCFA");
        lblEcheance.setText(t.resumeEcheance() != null
                ? t.resumeEcheance() : "-");
        lblTypeInscription.setText(formaterTypeInscription(t.getTypeInscriptionCible()));
        resoudreLibelles(t);
    }

    private void resoudreLibelles(Tarification t) {
        AnneeScolaire active = SessionManager.getInstance().getAnneeActive();
        if (active != null && active.getId() != null && active.getId().equals(t.getIdAnnee())) {
            lblAnnee.setText(active.getLibelle());
        } else {
            lblAnnee.setText("-");
        }

        if (idEcoleCourante != null) {
            typeFraisService.listerParEcoleAsync(idEcoleCourante,
                    types -> Platform.runLater(() -> {
                        String libelle = "-";
                        if (types != null) {
                            for (var tf : types) {
                                if (tf.getIdTypeFrais() != null
                                        && tf.getIdTypeFrais().equals(t.getIdTypeFrais())) {
                                    libelle = tf.getLibelle();
                                    break;
                                }
                            }
                        }
                        lblTypeFrais.setText(libelle);
                        lblSousTitre.setText(libelle);
                    }),
                    err -> Platform.runLater(() -> {
                        lblTypeFrais.setText("-");
                        lblSousTitre.setText("-");
                    })
            );

            academiqueService.listerNiveauxParEcoleAsync(idEcoleCourante,
                    niveaux -> Platform.runLater(() -> {
                        String libelle = "—";
                        if (niveaux != null) {
                            for (Niveau n : niveaux) {
                                if (n.getId() != null && n.getId().equals(t.getIdNiveau())) {
                                    libelle = n.getNomNiveau();
                                    break;
                                }
                            }
                        }
                        lblNiveau.setText(libelle);
                    }),
                    err -> Platform.runLater(() -> lblNiveau.setText("—"))
            );

            if (t.getIdFiliere() == null) {
                lblFiliere.setText("Toutes");
            } else {
                academiqueService.listerFilieresParEcoleAsync(idEcoleCourante,
                        filieres -> Platform.runLater(() -> {
                            String libelle = "—";
                            if (filieres != null) {
                                for (Filiere f : filieres) {
                                    if (f.getId() != null && f.getId().equals(t.getIdFiliere())) {
                                        libelle = f.getNomFiliere();
                                        break;
                                    }
                                }
                            }
                            lblFiliere.setText(libelle);
                        }),
                        err -> Platform.runLater(() -> lblFiliere.setText("—"))
                );
            }
        }
    }

    private String formaterMontant(BigDecimal montant) {
        if (montant == null) return "—";
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.FRANCE);
        nf.setMaximumFractionDigits(0);
        return nf.format(montant);
    }

    private String formaterTypeInscription(String cible) {
        if (cible == null) return "—";
        return switch (cible) {
            case "TOUS" -> "Tous";
            case "NOUVELLE" -> "Nouvelle";
            case "REINSCRIPTION" -> "Réinscription";
            case "TRANSFERT" -> "Transfert";
            default -> cible;
        };
    }

    @FXML private void handleFermer() { fermer(); }

    @FXML private void handleModifier() {
        fermer();
        Platform.runLater(() -> {
            TarificationFormController ctrl = ModalUtil.ouvrirModal(
                    getClass(),
                    "/org/erpklassup/erpklassup/view/Finance/grille-modal.fxml",
                    "Modifier le tarif",
                    getStageParent(),
                    580, 680
            );
            if (ctrl != null) {
                ctrl.initData(idEcoleCourante, tarification, callbackRefresh);
            }
        });
    }

    private Stage getStage() {
        return (lblTitre != null && lblTitre.getScene() != null)
                ? (Stage) lblTitre.getScene().getWindow() : null;
    }

    private Stage getStageParent() {
        try {
            Stage parent = SessionManager.getInstance().getStagePrincipal();
            return parent != null ? parent : getStage();
        } catch (Exception e) {
            return getStage();
        }
    }

    private void fermer() {
        Stage stage = getStage();
        if (stage != null) stage.close();
    }
}