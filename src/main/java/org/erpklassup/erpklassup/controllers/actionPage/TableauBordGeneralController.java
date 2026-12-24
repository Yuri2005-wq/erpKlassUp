package org.erpklassup.erpklassup.controllers.actionPage;

import javafx.fxml.Initializable;
import javafx.scene.control.Button;

import java.net.URL;
import java.util.ResourceBundle;

public class TableauBordGeneralController implements Initializable {
    @Override
    public void initialize(URL location, ResourceBundle resources) {

    }
//
//    @FXML private ScrollPane rootScroll;
//    @FXML private Label lblAccueil;
//    @FXML private ComboBox<AnneeScolaire> cbAnnee;
//    @FXML private ComboBox<String> cbPeriode;
//    @FXML private Button btnRafraichir, btnExporter, btnNouvelleInscription,
//            btnVoirInscriptions, btnVoirPaiements;
//
//    // KPI
//    @FXML private Label lblEffectif, lblEffectifTrend, lblRecouvrement, lblRecouvrementTrend,
//            lblPresence, lblPresenceTrend, lblRecettes, lblRecettesTrend,
//            lblPersonnel, lblPersonnelInfo, badgeNbAlertes;
//
//    // Graphiques
//    @FXML private BarChart<String, Number> chartRecettes;
//    @FXML private PieChart chartModesPaiement;
//    @FXML private AreaChart<String, Number> chartEffectifs;
//
//    // Alertes et tableaux
//    @FXML private VBox listeAlertes;
//    @FXML private TableView<InscriptionLigne> tableInscriptions;
//    @FXML private TableView<PaiementLigne> tablePaiements;
//    // + colonnes...
//
//    // Tuiles
//    @FXML private VBox tuileEleves, tuileEncaisser, tuileImpayes, tuileNotes, tuilePersonnel, tuileRapports;
//
//    private final DashboardService service = new DashboardService();
//    private String idEcoleCourante;
//
//    @Override
//    public void initialize(URL url, ResourceBundle rb) {
//        idEcoleCourante = SessionManager.getInstance().getIdEcoleCourante();
//        lblAccueil.setText(messageAccueil());          // "Bonjour M. Ngono · Jeudi 10 décembre 2026"
//        configurerColonnes();
//        configurerTuiles();
//        appliquerPermissions();
//
//        cbPeriode.setItems(FXCollections.observableArrayList(
//                "Aujourd'hui", "Cette semaine", "Ce mois", "Ce trimestre", "Cette année"));
//        cbPeriode.getSelectionModel().select("Ce mois");
//
//        btnRafraichir.setOnAction(e -> chargerTout());
//        cbAnnee.setOnAction(e -> chargerTout());
//        cbPeriode.setOnAction(e -> chargerTout());
//
//        chargerAnneesScolaires();   // remplit cbAnnee puis déclenche chargerTout()
//    }
//
//    /** Charge chaque bloc indépendamment en arrière-plan : l'écran reste fluide. */
//    private void chargerTout() {
//        String idAnnee = cbAnnee.getValue() != null ? cbAnnee.getValue().getIdAnnee() : null;
//        String periode = cbPeriode.getValue();
//
//        service.chargerKpisAsync(idEcoleCourante, idAnnee, periode,
//                kpi -> Platform.runLater(() -> majKpis(kpi)), this::erreur);
//
//        service.chargerRecettesMensuellesAsync(idEcoleCourante, idAnnee,
//                data -> Platform.runLater(() -> majChartRecettes(data)), this::erreur);
//
//        service.chargerModesPaiementAsync(idEcoleCourante, idAnnee, periode,
//                data -> Platform.runLater(() -> majChartModes(data)), this::erreur);
//
//        service.chargerEvolutionEffectifsAsync(idEcoleCourante,
//                data -> Platform.runLater(() -> majChartEffectifs(data)), this::erreur);
//
//        service.chargerAlertesAsync(idEcoleCourante, idAnnee,
//                alertes -> Platform.runLater(() -> majAlertes(alertes)), this::erreur);
//
//        service.chargerDernieresInscriptionsAsync(idEcoleCourante, idAnnee, 8,
//                l -> Platform.runLater(() -> tableInscriptions.setItems(FXCollections.observableArrayList(l))), this::erreur);
//
//        service.chargerDerniersPaiementsAsync(idEcoleCourante, 8,
//                l -> Platform.runLater(() -> tablePaiements.setItems(FXCollections.observableArrayList(l))), this::erreur);
//    }
//
//    private void majKpis(DashboardKpi k) {
//        lblEffectif.setText(formatEntier(k.effectif()));
//        appliquerTrend(lblEffectifTrend, k.variationEffectif());
//        lblRecouvrement.setText(k.tauxRecouvrement() + " %");
//        lblPresence.setText(k.tauxPresence() + " %");
//        lblRecettes.setText(formatMontantCompact(k.recettesMois()));   // "12,4 M"
//        lblPersonnel.setText(String.valueOf(k.personnelActif()));
//        lblPersonnelInfo.setText(k.personnelAbsent() + " absents");
//        badgeNbAlertes.setText(String.valueOf(k.nbAlertes()));
//    }
//
//    private void majAlertes(List<AlerteDashboard> alertes) {
//        listeAlertes.getChildren().clear();
//        if (alertes.isEmpty()) {
//            Label vide = new Label("Aucune alerte, tout est à jour.");
//            vide.getStyleClass().add("stat-label");
//            listeAlertes.getChildren().add(vide);
//            return;
//        }
//        for (AlerteDashboard a : alertes) {
//            listeAlertes.getChildren().add(construireLigneAlerte(a)); // clic -> navigation vers l'écran concerné
//        }
//    }
//
//    private void appliquerPermissions() {
//        var s = SessionManager.getInstance();
//        kpiCacheSi(!s.aPermission("FINANCE_LIRE"), lblRecouvrement, lblRecettes);
//        btnNouvelleInscription.setVisible(s.aPermission("INSCRIPTION_CREER"));
//        tuileEncaisser.setVisible(s.aPermission("FINANCE_ENCAISSER"));
//        tuileImpayes.setVisible(s.aPermission("FINANCE_LIRE"));
//        tuilePersonnel.setVisible(s.aPermission("RH_LIRE"));
//    }
}