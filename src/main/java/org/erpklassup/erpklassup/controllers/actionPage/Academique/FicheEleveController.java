package org.erpklassup.erpklassup.controllers.actionPage.Academique;

import javafx.application.Platform;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.erpklassup.erpklassup.models.Academique.*;
import org.erpklassup.erpklassup.models.module2.Classe;
import org.erpklassup.erpklassup.service.Academique.*;
import org.erpklassup.erpklassup.service.RBAC.SessionManager;
import org.erpklassup.erpklassup.service.module2.ClasseService;
import org.erpklassup.erpklassup.util.AvatarUtil;
import org.erpklassup.erpklassup.util.ToastNotification;
import org.kordamp.ikonli.javafx.FontIcon;

import java.net.URL;
import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class FicheEleveController implements Initializable {

    private static final DateTimeFormatter DATE_FR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /* ===================== BARRE SUPÉRIEURE ===================== */
    @FXML private Button btnRetour, btnExporterPdf, btnModifier, btnOuvrirDossier;
    @FXML private Label  lblMatriculeTitre;

    /* ===================== BANDEAU PROFIL ======================= */
    @FXML private StackPane avatarContainer;
    @FXML private Label lblNomComplet, badgeStatutEleve, badgeStatutInscription;
    @FXML private Label lblClasseSexeAge, lblDateNaissance, lblLieuNaissance, lblNationalite, lblDateEntree;
    @FXML private Label lblMoyenne, lblMoyenneLibelle, lblRang, lblAbsencesHeures, lblSoldeDu;

    /* ===================== ALERTES ============================== */
    @FXML private HBox boxAlertes;

    /* ===================== SCOLARITÉ ============================ */
    @FXML private Label lblAnneeScolaire, lblClasse, lblNiveauFiliere, lblProfPrincipal;
    @FXML private Label lblTypeInscription, lblRegimeOptions, lblNumeroInscription, lblAncienneEcole, lblAdresse;

    /* ===================== FINANCES ============================= */
    @FXML private Label badgeStatutFacture, lblMontantNet, lblRemise, lblMontantPaye, lblReste;
    @FXML private Label lblPourcentPaye, lblDernierPaiement;
    @FXML private ProgressBar progressPaiement;
    @FXML private Button btnEncaisser, btnVoirFactures;

    /* ===================== CONTACTS ============================= */
    @FXML private Label lblNbParents, lblUrgence;
    @FXML private VBox  boxParents;

    /* ===================== NOTES ================================ */
    @FXML private ComboBox<String> comboPeriode;
    @FXML private TableView<NoteLigneDto> tableNotes;
    @FXML private TableColumn<NoteLigneDto, String>  colMatiere, colAppreciation;
    @FXML private TableColumn<NoteLigneDto, Double>  colNote;
    @FXML private TableColumn<NoteLigneDto, Integer> colCoef;
    @FXML private Label lblNbMatieres, lblMoyennePeriode, lblRangPeriode;

    /* ===================== ASSIDUITÉ / SANTÉ ==================== */
    @FXML private Button btnVoirAbsences;
    @FXML private Label lblAbsTotal, lblAbsNonJustifiees, lblGroupeSanguin, lblAllergies;
    @FXML private VBox  boxDernieresAbsences;

    /* ===================== SERVICES & ÉTAT ====================== */
    private final EleveService       eleveService       = new EleveService();
    private final SanteEleveService  santeService       = new SanteEleveService();
    private final ParentEleveService parentEleveService = new ParentEleveService();
    private final ParentService      parentService      = new ParentService();
    private final InscriptionService inscriptionService = new InscriptionService();
    private final ClasseService      classeService      = new ClasseService();

    private String idEcoleCourante;
    private String idEleveCourant;
    private Runnable onRetourAction;

    private Eleve eleveActuel;
    private SanteEleve santeActuelle;
    private Inscription inscriptionActive;
    private Parent parentPrincipal;

    /* ============================================================
       INITIALISATION  (peut tourner hors du thread FX : rien de lourd ici)
       ============================================================ */
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        idEcoleCourante = SessionManager.getInstance().getIdEcoleCourante();
        configurerTableNotes();
        configurerPeriode();
        configurerBoutons();
        afficherValeursVides();
    }

    private void configurerPeriode() {
        if (comboPeriode != null) {
            comboPeriode.setItems(FXCollections.observableArrayList(
                    "Séquence 1", "Séquence 2", "Trimestre 1",
                    "Séquence 3", "Séquence 4", "Trimestre 2",
                    "Séquence 5", "Séquence 6", "Trimestre 3"));
            comboPeriode.getSelectionModel().selectFirst();
            comboPeriode.valueProperty().addListener((o, a, n) -> chargerNotesEtStats());
        }
    }

    private void configurerBoutons() {
        action(btnRetour,        () -> { if (onRetourAction != null) onRetourAction.run(); });
        action(btnExporterPdf,   () -> ToastNotification.info(null, "Export PDF à venir."));
        action(btnModifier,      () -> ToastNotification.info(null, "Modification à venir."));
        action(btnOuvrirDossier, () -> ToastNotification.info(null, "Dossier élève à venir."));
        action(btnEncaisser,     () -> ToastNotification.info(null, "Encaissement à venir."));
        action(btnVoirFactures,  () -> ToastNotification.info(null, "Factures à venir."));
        action(btnVoirAbsences,  () -> ToastNotification.info(null, "Absences à venir."));
    }

    private void configurerTableNotes() {
        if (colMatiere != null)
            colMatiere.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().getMatiere()));
        if (colCoef != null)
            colCoef.setCellValueFactory(cd -> new SimpleIntegerProperty(cd.getValue().getCoef()).asObject());
        if (colAppreciation != null)
            colAppreciation.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().getAppreciation()));
        if (colNote != null) {
            colNote.setCellValueFactory(cd -> new SimpleDoubleProperty(cd.getValue().getNote()).asObject());
            colNote.setCellFactory(col -> new TableCell<>() {
                @Override protected void updateItem(Double item, boolean empty) {
                    super.updateItem(item, empty);
                    getStyleClass().removeAll("stat-success", "stat-danger");
                    if (empty || item == null) { setText(null); return; }
                    setText(String.format("%.2f", item));
                    getStyleClass().add(item >= 14 ? "stat-success" : item < 10 ? "stat-danger" : "");
                }
            });
        }
    }

    /* ============================================================
       POINT D'ENTRÉE
       ============================================================ */
    public void initData(String idEleve, Runnable onRetourAction) {
        this.idEleveCourant = idEleve;
        this.onRetourAction = onRetourAction;
        if (idEcoleCourante == null || idEleve == null) {
            Platform.runLater(() -> ToastNotification.erreur(null, "Identifiants manquants."));
            afficherValeursVides();
            return;
        }
        chargerEleve();
    }

    private void chargerEleve() {
        eleveService.chargerAsync(idEcoleCourante, idEleveCourant,
                opt -> Platform.runLater(() -> {
                    if (opt.isPresent()) {
                        eleveActuel = opt.get();
                        remplirEleve(eleveActuel);
                        chargerSante();
                        chargerParents();
                        chargerInscriptionActive();
                    } else {
                        ToastNotification.erreur(null, "Élève introuvable.");
                        afficherValeursVides();
                    }
                }),
                err -> Platform.runLater(() -> {
                    ToastNotification.erreur(null, "Erreur : " + err.getMessage());
                    afficherValeursVides();
                }));
    }

    /* ============================================================
       BANDEAU
       ============================================================ */
    private void remplirEleve(Eleve e) {
        String prenom = val(e.getPrenom(), "");
        String nom    = val(e.getNom(), "");

        txt(lblMatriculeTitre, val(e.getMatricule(), "-"));
        String complet = (prenom + " " + nom.toUpperCase()).trim();
        txt(lblNomComplet, complet.isEmpty() ? "-" : complet);

        String statut = val(e.getStatusEleve(), "Inconnu");
        badge(badgeStatutEleve, statut, switch (statut.toLowerCase()) {
            case "actif", "inscrit"        -> "tag-green";
            case "suspendu", "inactif"     -> "tag-orange";
            case "sorti", "exclu", "abandon" -> "tag-red";
            default -> "tag-blue";
        });

        txt(lblDateNaissance, e.getDateNaissance() != null ? e.getDateNaissance().format(DATE_FR) : "-");
        txt(lblLieuNaissance, val(e.getLieuNaissance(), "-"));
        txt(lblNationalite,   val(e.getNationalite(), "-"));
        txt(lblDateEntree,    e.getDateInscription() != null
                ? "Entré(e) le " + e.getDateInscription().format(DATE_FR) : "Date d'entrée inconnue");

        txt(lblAdresse,       val(e.getAdresse(), "Non renseignée"));
        String ancienne = val(e.getAncienneEcole(), "");
        txt(lblAncienneEcole, ancienne.isEmpty() ? "-"
                : (e.getNoteBulletinAncienneEcole() != null
                   ? ancienne + " (" + e.getNoteBulletinAncienneEcole() + "/20)" : ancienne));

        appliquerClasseSexeAge(null);
        afficherAvatar(e.getPhotoPath(), nom, prenom, e.getIdEleve(), e.getStatusEleve());
    }

    private void appliquerClasseSexeAge(String nomClasse) {
        if (lblClasseSexeAge == null) return;
        String classe = (nomClasse == null || nomClasse.isBlank()) ? "Non inscrit" : nomClasse;
        String sexe   = eleveActuel != null ? val(eleveActuel.getSexe(), "-") : "-";
        String age    = "-";
        if (eleveActuel != null && eleveActuel.getDateNaissance() != null) {
            age = Period.between(eleveActuel.getDateNaissance(), LocalDate.now()).getYears() + " ans";
        }
        lblClasseSexeAge.setText(classe + " · " + sexe + " · " + age);
    }

    private void afficherAvatar(String photoPath, String nom, String prenom, String id, String statut) {
        if (avatarContainer == null) return;
        StackPane avatar = AvatarUtil.creerGrandAvatar(photoPath, nom, prenom, id, statut);
        avatarContainer.getChildren().setAll(avatar);   // ← on insère le StackPane entier
    }

    /* ============================================================
       SANTÉ
       ============================================================ */
    private void chargerSante() {
        santeService.chargerAsync(idEcoleCourante, idEleveCourant,
                opt -> Platform.runLater(() -> {
                    santeActuelle = opt.orElse(null);
                    txt(lblGroupeSanguin, santeActuelle != null ? val(santeActuelle.getGroupeSanguin(), "-") : "-");
                    txt(lblAllergies,     santeActuelle != null ? val(santeActuelle.getAllergies(), "Aucune") : "Aucune");
                    if (santeActuelle != null && !val(santeActuelle.getUrgenceNom(), "").isBlank()) {
                        txt(lblUrgence, santeActuelle.getUrgenceNom() + " · "
                                + val(santeActuelle.getUrgenceTelephone(), "-"));
                    } else {
                        txt(lblUrgence, "Non renseigné");
                    }
                }),
                err -> Platform.runLater(() -> { txt(lblGroupeSanguin, "-"); txt(lblAllergies, "-"); }));
    }

    /* ============================================================
       CONTACTS : toutes les lignes ParentEleve
       ============================================================ */
    private void chargerParents() {
        parentEleveService.listerParEleveAsync(idEcoleCourante, idEleveCourant,
                liens -> Platform.runLater(() -> {
                    if (boxParents == null) return;
                    boxParents.getChildren().clear();
                    if (liens == null || liens.isEmpty()) { afficherContactsVides(); return; }

                    liens.sort((a, b) -> Boolean.compare(b.isEstContactPrincipal(), a.isEstContactPrincipal()));
                    txt(lblNbParents, liens.size() + (liens.size() > 1 ? " responsables" : " responsable"));

                    for (ParentEleve lien : liens) {
                        parentService.chargerAsync(lien.getIdParent(),
                                opt -> Platform.runLater(() -> opt.ifPresent(p -> {
                                    if (parentPrincipal == null && lien.isEstContactPrincipal()) parentPrincipal = p;
                                    boxParents.getChildren().add(creerLigneParent(p, lien));
                                })),
                                err -> {});
                    }
                }),
                err -> Platform.runLater(this::afficherContactsVides));
    }

    private VBox creerLigneParent(Parent p, ParentEleve lien) {
        Label nom = new Label((val(p.getPrenom(), "") + " " + val(p.getNom(), "")).trim());
        nom.getStyleClass().add("card-title");

        Label meta = new Label(val(lien.getLienParente(), "Responsable")
                + (val(p.getProfession(), "").isBlank() ? "" : " · " + p.getProfession()));
        meta.getStyleClass().add("stat-label");

        HBox entete = new HBox(8, nom, meta, grandir());
        entete.setAlignment(Pos.CENTER_LEFT);
        if (lien.isEstContactPrincipal())     entete.getChildren().add(pastille("Principal", "tag-orange"));
        if (lien.isEstResponsableFinancier()) entete.getChildren().add(pastille("Payeur", "tag-green"));
        if (lien.isEstResponsableLegal())     entete.getChildren().add(pastille("Légal", "tag-blue"));
        if (lien.isEstContactUrgence())       entete.getChildren().add(pastille("Urgence", "tag-red"));

        HBox actions = new HBox(8);
        if (!val(p.getTelephone(), "").isBlank())
            actions.getChildren().add(boutonContact(p.getTelephone(), "fth-phone", "icon-gray",
                    () -> copier(p.getTelephone())));
        String wa = val(p.getWhatsapp(), val(p.getTelephone(), ""));
        if (!wa.isBlank())
            actions.getChildren().add(boutonContact("WhatsApp", "fab-whatsapp", "icon-whatsapp",
                    () -> ouvrir("https://wa.me/237" + normaliser(wa))));
        if (!val(p.getEmail(), "").isBlank())
            actions.getChildren().add(boutonContact(p.getEmail(), "fth-mail", "icon-gray",
                    () -> ouvrir("mailto:" + p.getEmail())));

        VBox ligne = new VBox(6, entete, actions);
        ligne.getStyleClass().add("parent-row");
        return ligne;
    }

    private void afficherContactsVides() {
        if (boxParents != null) {
            boxParents.getChildren().clear();
            Label vide = new Label("Aucun responsable enregistré");
            vide.getStyleClass().add("stat-label");
            boxParents.getChildren().add(vide);
        }
        txt(lblNbParents, "0 responsable");
    }

    /* ============================================================
       INSCRIPTION ACTIVE
       ============================================================ */
    private void chargerInscriptionActive() {
        inscriptionService.listerParEleveAsync(idEcoleCourante, idEleveCourant,
                list -> Platform.runLater(() -> {
                    inscriptionActive = (list == null || list.isEmpty()) ? null : list.get(list.size() - 1);
                    if (inscriptionActive == null) {
                        appliquerClasseSexeAge(null);
                        badge(badgeStatutInscription, "Non inscrit", "tag-red");
                        chargerNotesEtStats();
                        return;
                    }
                    remplirScolarite(inscriptionActive);
                    if (inscriptionActive.getIdClasse() == null || inscriptionActive.getIdClasse().isBlank()) {
                        appliquerClasseSexeAge(null);
                        chargerNotesEtStats();
                        return;
                    }
                    classeService.chargerParIdAsync(inscriptionActive.getIdClasse(),
                            classe -> Platform.runLater(() -> {
                                String nomClasse = classe != null ? val(classe.getNomClasse(), null) : null;
                                appliquerClasseSexeAge(nomClasse);
                                txt(lblClasse, nomClasse != null ? nomClasse : "-");
                                chargerNotesEtStats();
                            }),
                            err -> Platform.runLater(() -> { appliquerClasseSexeAge(null); chargerNotesEtStats(); }));
                }),
                err -> Platform.runLater(() -> { appliquerClasseSexeAge(null); chargerNotesEtStats(); }));
    }

    private void remplirScolarite(Inscription i) {
        String st = val(i.getStatut(), "-");
        badge(badgeStatutInscription, lisible(st), switch (st.toUpperCase()) {
            case "INSCRIT", "VALIDEE"                              -> "tag-green";
            case "EN_ATTENTE_PAIEMENT", "DOSSIER_INCOMPLET", "PRE_INSCRIT" -> "tag-orange";
            case "REJETEE", "ABANDON", "TRANSFERE"                 -> "tag-red";
            default -> "tag-blue";
        });
        txt(lblNumeroInscription, val(i.getNumeroInscription(), "-"));
        txt(lblTypeInscription,   lisible(val(i.getTypeInscription(), "-"))
                + (i.isEstRedoublant() ? " · Redoublant" : " · Non redoublant"));
        StringBuilder opt = new StringBuilder(lisible(val(i.getRegime(), "-")));
        if (i.isCantine())          opt.append(" · Cantine");
        if (i.isTransportScolaire()) opt.append(" · Transport");
        txt(lblRegimeOptions, opt.toString());
    }

    /* ============================================================
       NOTES / STATS (à brancher sur NoteService et AssiduiteService)
       ============================================================ */
    private void chargerNotesEtStats() {
        txt(lblMoyenne, "-");
        txt(lblRang, "-");
        txt(lblAbsencesHeures, "-");
        txt(lblSoldeDu, "-");
        txt(lblMoyennePeriode, "-");
        txt(lblRangPeriode, "-");
        if (comboPeriode != null && comboPeriode.getValue() != null)
            txt(lblMoyenneLibelle, "MOYENNE " + comboPeriode.getValue().toUpperCase());

        List<NoteLigneDto> notes = List.of();
        if (tableNotes != null) {
            tableNotes.setItems(FXCollections.observableArrayList(notes));
            tableNotes.setPlaceholder(new Label("Aucune note disponible pour cette période."));
        }
        txt(lblNbMatieres, notes.size() + " matière" + (notes.size() > 1 ? "s" : ""));
    }

    /* ============================================================
       ÉTAT VIDE — 100 % null-safe
       ============================================================ */
    private void afficherValeursVides() {
        txt(lblMatriculeTitre, "-");
        txt(lblNomComplet, "Chargement...");
        txt(badgeStatutEleve, "-");
        txt(badgeStatutInscription, "-");
        txt(lblClasseSexeAge, "- · - · -");
        txt(lblDateNaissance, "-");
        txt(lblLieuNaissance, "-");
        txt(lblNationalite, "-");
        txt(lblDateEntree, "-");
        txt(lblMoyenne, "-");
        txt(lblRang, "-");
        txt(lblAbsencesHeures, "-");
        txt(lblSoldeDu, "-");
        txt(lblAnneeScolaire, "-");
        txt(lblClasse, "-");
        txt(lblNiveauFiliere, "-");
        txt(lblProfPrincipal, "-");
        txt(lblTypeInscription, "-");
        txt(lblRegimeOptions, "-");
        txt(lblNumeroInscription, "-");
        txt(lblAncienneEcole, "-");
        txt(lblAdresse, "-");
        txt(badgeStatutFacture, "-");
        txt(lblMontantNet, "-");
        txt(lblRemise, "-");
        txt(lblMontantPaye, "-");
        txt(lblReste, "-");
        txt(lblPourcentPaye, "-");
        txt(lblDernierPaiement, "-");
        txt(lblGroupeSanguin, "-");
        txt(lblAllergies, "-");
        txt(lblAbsTotal, "-");
        txt(lblAbsNonJustifiees, "-");
        txt(lblUrgence, "-");
        txt(lblNbMatieres, "-");
        txt(lblMoyennePeriode, "-");
        txt(lblRangPeriode, "-");
        if (progressPaiement != null) progressPaiement.setProgress(0);
        if (boxAlertes != null) { boxAlertes.setVisible(false); boxAlertes.setManaged(false); }
        if (boxDernieresAbsences != null) boxDernieresAbsences.getChildren().clear();
        afficherContactsVides();
    }

    /* ============================================================
       HELPERS
       ============================================================ */
    private static void txt(Label l, String v) { if (l != null) l.setText(v); }

    private static void action(Button b, Runnable r) { if (b != null) b.setOnAction(e -> r.run()); }

    private static void badge(Label l, String texte, String classe) {
        if (l == null) return;
        l.setText(texte);
        l.getStyleClass().removeAll("tag-green", "tag-orange", "tag-red", "tag-blue", "tag-neutral");
        l.getStyleClass().add(classe);
    }

    private static Label pastille(String texte, String classe) {
        Label l = new Label(texte);
        l.getStyleClass().addAll("event-tag", classe);
        return l;
    }

    private static Region grandir() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }

    private static Button boutonContact(String texte, String icone, String classeIcone, Runnable action) {
        Button b = new Button(texte);
        b.getStyleClass().add("btn-icon-light");
        FontIcon fi = new FontIcon(icone);
        fi.setIconSize(13);
        fi.getStyleClass().add(classeIcone);
        b.setGraphic(fi);
        b.setOnAction(e -> action.run());
        return b;
    }

    private static void ouvrir(String url) {
        try { java.awt.Desktop.getDesktop().browse(new java.net.URI(url)); }
        catch (Exception ex) { ToastNotification.info(null, url); }
    }

    private static void copier(String texte) {
        javafx.scene.input.ClipboardContent c = new javafx.scene.input.ClipboardContent();
        c.putString(texte);
        javafx.scene.input.Clipboard.getSystemClipboard().setContent(c);
        ToastNotification.info(null, "Copié : " + texte);
    }

    private static String normaliser(String num) {
        String d = num.replaceAll("[^0-9]", "");
        return d.startsWith("237") ? d.substring(3) : d;
    }

    private static String lisible(String enumValue) {
        if (enumValue == null || enumValue.isBlank()) return "-";
        String s = enumValue.replace('_', ' ').toLowerCase();
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private static String val(String v, String defaut) {
        return (v == null || v.isBlank()) ? defaut : v.trim();
    }

    /* ============================================================
       DTO NOTES
       ============================================================ */
    public static class NoteLigneDto {
        private final String matiere; private final double note;
        private final int coef;       private final String appreciation;
        public NoteLigneDto(String matiere, double note, int coef, String appreciation) {
            this.matiere = matiere; this.note = note; this.coef = coef; this.appreciation = appreciation;
        }
        public String getMatiere() { return matiere; }
        public double getNote() { return note; }
        public int getCoef() { return coef; }
        public String getAppreciation() { return appreciation; }
    }
}