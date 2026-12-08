package org.erpklassup.erpklassup.controllers.actionPage.Academique;

import javafx.application.Platform;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import org.erpklassup.erpklassup.models.Academique.*;
import org.erpklassup.erpklassup.service.Academique.*;
import org.erpklassup.erpklassup.util.AvatarUtil;
import org.erpklassup.erpklassup.util.PhotoStorage;
import org.erpklassup.erpklassup.service.RBAC.SessionManager;
import org.erpklassup.erpklassup.util.ToastNotification;
import org.erpklassup.erpklassup.models.module2.Classe;
import org.erpklassup.erpklassup.service.module2.ClasseService;
import java.net.URL;
import java.time.Period;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;


@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class FicheEleveController implements Initializable {

    /* ============================================================
       HEADER
       ============================================================ */
    @FXML private Button btnRetour, btnExporterPdf, btnModifier, btnVoirDossier;
    @FXML private Label lblMatriculeTitre;
    @FXML private ComboBox<String> comboAnneeReference;
    @FXML private StackPane avatarContainer;
    /* ============================================================
       BANDEAU PROFIL
       ============================================================ */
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

    /* ============================================================
       INFOS PERSONNELLES
       ============================================================ */
    @FXML private Label lblAdresse;
    @FXML private Label lblGroupeSanguin;
    @FXML private Label lblDateInscription;
    @FXML private Label lblMatricule;

    /* ============================================================
       CONTACTS PARENTS
       ============================================================ */
    @FXML private Label lblParentNom;
    @FXML private Label lblParentLien;
    @FXML private Button btnAppelerParent;
    @FXML private Button btnWhatsappParent;
    @FXML private Button btnEmailParent;

    /* ============================================================
       RELEVÉ DE NOTES
       ============================================================ */
    @FXML private Label lblTitreReleve;
    @FXML private ComboBox<String> comboPeriodeReleve;
    @FXML private TableView<NoteLigneDto> tableNotes;
    @FXML private TableColumn<NoteLigneDto, String> colMatiere;
    @FXML private TableColumn<NoteLigneDto, Double> colNote;
    @FXML private TableColumn<NoteLigneDto, Integer> colCoef;
    @FXML private TableColumn<NoteLigneDto, String> colAppreciation;

    /* ============================================================
       SERVICES & ÉTAT
       ============================================================ */
    private final EleveService eleveService = new EleveService();
    private final SanteEleveService santeService = new SanteEleveService();
    private final ParentEleveService parentEleveService = new ParentEleveService();
    private final ParentService parentService = new ParentService();
    private final InscriptionService inscriptionService = new InscriptionService();
    private final ClasseService classeService = new ClasseService();   // ← AJOUT


    private String idEcoleCourante;
    private String idEleveCourant;
    private Runnable onRetourAction;

    // Données conservées pour les boutons d'action
    private Eleve eleveActuel;
    private SanteEleve santeActuelle;
    private ParentEleve lienParentPrincipal;
    private Parent parentPrincipal;
    private Inscription inscriptionActive;

    /* ============================================================
       INITIALISATION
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
        if (comboPeriodeReleve != null) {
            comboPeriodeReleve.setItems(FXCollections.observableArrayList(
                    "Séquence 1", "Séquence 2", "Trimestre 1",
                    "Séquence 3", "Séquence 4", "Trimestre 2",
                    "Séquence 5", "Séquence 6", "Trimestre 3"));
            comboPeriodeReleve.getSelectionModel().selectFirst();
        }
        if (comboAnneeReference != null) {
            comboAnneeReference.setItems(FXCollections.observableArrayList("En cours"));
            comboAnneeReference.getSelectionModel().selectFirst();
        }
    }

    private void configurerBoutons() {
        if (btnRetour != null) {
            btnRetour.setOnAction(e -> { if (onRetourAction != null) onRetourAction.run(); });
        }
        if (btnAppelerParent != null)  btnAppelerParent.setOnAction(e -> appelerParent());
        if (btnWhatsappParent != null) btnWhatsappParent.setOnAction(e -> ouvrirWhatsapp());
        if (btnEmailParent != null)    btnEmailParent.setOnAction(e -> envoyerEmail());
        if (btnExporterPdf != null)
            btnExporterPdf.setOnAction(e -> ToastNotification.info(null, "Export PDF à venir."));
        if (btnModifier != null)
            btnModifier.setOnAction(e -> ToastNotification.info(null, "Modification à venir."));
        if (btnVoirDossier != null)
            btnVoirDossier.setOnAction(e -> ToastNotification.info(null, "Dossier à venir."));
    }

    /* ============================================================
       TABLE DES NOTES
       ============================================================ */
    private void configurerTableNotes() {
        if (colMatiere != null)
            colMatiere.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().getMatiere()));
        if (colNote != null) {
            colNote.setCellValueFactory(cd -> new SimpleDoubleProperty(cd.getValue().getNote()).asObject());
            colNote.setCellFactory(col -> new TableCell<>() {
                @Override protected void updateItem(Double item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) { setText(null); setStyle(""); return; }
                    setText(String.format("%.2f", item));
                    if (item >= 14)      setStyle("-fx-text-fill: #16A34A; -fx-font-weight: bold;");
                    else if (item >= 10) setStyle("-fx-text-fill: #1E293B;");
                    else                 setStyle("-fx-text-fill: #EF4444; -fx-font-weight: bold;");
                }
            });
        }
        if (colCoef != null)
            colCoef.setCellValueFactory(cd -> new SimpleIntegerProperty(cd.getValue().getCoef()).asObject());
        if (colAppreciation != null)
            colAppreciation.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().getAppreciation()));
    }

    /* ============================================================
       POINT D'ENTRÉE (appelé par le contrôleur parent)
       ============================================================ */
    public void initData(String idEleve, Runnable onRetourAction) {
        this.idEleveCourant = idEleve;
        this.onRetourAction = onRetourAction;

        if (idEcoleCourante == null || idEleve == null) {
            ToastNotification.erreur(null, "Identifiants manquants.");
            afficherValeursVides();
            return;
        }
        chargerEleve();
    }

    /* ============================================================
       CHARGEMENT DE L'ÉLÈVE (et déclenche les chargements annexes)
       ============================================================ */
    private void chargerEleve() {
        eleveService.chargerAsync(idEcoleCourante, idEleveCourant,
                opt -> Platform.runLater(() -> {
                    if (opt.isPresent()) {
                        eleveActuel = opt.get();
                        remplirEleve(eleveActuel);
                        chargerSante();
                        chargerParent();
                        chargerInscriptionActive();
                    } else {
                        ToastNotification.erreur(null, "Élève introuvable.");
                        afficherValeursVides();
                    }
                }),
                err -> Platform.runLater(() -> {
                    ToastNotification.erreur(null, "Erreur : " + err.getMessage());
                    afficherValeursVides();
                })
        );
    }

    /* ============================================================
       REMPLISSAGE ÉLÈVE
       ============================================================ */
    private void remplirEleve(Eleve e) {
        String matricule = val(e.getMatricule(), "-");
        lblMatriculeTitre.setText("Matricule : " + matricule);
        lblMatricule.setText(matricule);

        String prenom = val(e.getPrenom(), "");
        String nom = val(e.getNom(), "");
        String nomComplet = (prenom + " " + nom).trim();
        lblNomComplet.setText(nomComplet.isEmpty() ? "-" : nomComplet);

//        lblAvatarInitials.setText(initiales(prenom, nom));

        // Statut
        String statut = val(e.getStatusEleve(), "Inconnu");
        badgeStatut.setText(statut);
        badgeStatut.getStyleClass().removeAll("tag-green", "tag-orange", "tag-red", "tag-blue");
        badgeStatut.getStyleClass().add(switch (statut.toLowerCase()) {
            case "actif", "inscrit" -> "tag-green";
            case "suspendu", "inactif" -> "tag-orange";
            case "sorti", "exclu", "abandon" -> "tag-red";
            default -> "tag-blue";
        });

        // Âge / Sexe
        String sexe = val(e.getSexe(), "-");
        lblClasseSexe.setText("- · " + sexe); // classe injectée après inscription

        // Date de naissance
        if (e.getDateNaissance() != null) {
            int age = Period.between(e.getDateNaissance(), java.time.LocalDate.now()).getYears();
            lblDateNaissance.setText("Né(e) le " + e.getDateNaissance() + " (" + age + " ans)");
        } else {
            lblDateNaissance.setText("Date de naissance inconnue");
        }

        lblLieuNaissance.setText(val(e.getLieuNaissance(), "Lieu inconnu"));
        lblNationalite.setText(val(e.getNationalite(), "Nationalité inconnue"));

        // Infos personnelles
        lblAdresse.setText("Chargement...");
        lblDateInscription.setText(e.getDateInscription() != null ? e.getDateInscription().toString() : "-");
        lblGroupeSanguin.setText("-");

        // Photo
        afficherAvatar(e.getPhotoPath(), nom, prenom, e.getIdEleve(), e.getStatusEleve());    }

    private void afficherAvatar(String photoPath, String nom, String prenom,
                                String idEleve, String statut) {
        if (avatarContainer == null) return;
        StackPane avatar = AvatarUtil.creerGrandAvatar(photoPath, nom, prenom, idEleve, statut);
        avatarContainer.getChildren().setAll(avatar.getChildrenUnmodifiable());
        avatarContainer.setPrefSize(avatar.getPrefWidth(), avatar.getPrefHeight());
        avatarContainer.setMaxSize(avatar.getMaxWidth(), avatar.getMaxHeight());
        avatarContainer.setMinSize(avatar.getMinWidth(), avatar.getMinHeight());
    }

    /* ============================================================
       SANTÉ
       ============================================================ */
    private void chargerSante() {
        santeService.chargerAsync(idEcoleCourante, idEleveCourant,
                opt -> Platform.runLater(() -> {
                    santeActuelle = opt.orElse(null);
                    if (santeActuelle != null) {
                        lblGroupeSanguin.setText(val(santeActuelle.getGroupeSanguin(), "-"));
                    } else {
                        lblGroupeSanguin.setText("-");
                    }
                }),
                err -> Platform.runLater(() -> lblGroupeSanguin.setText("-"))
        );
    }

    /* ============================================================
       PARENT PRINCIPAL
       ============================================================ */
    private void chargerParent() {
        // 1. On récupère la liste des liens (parent-élève)
        parentEleveService.listerParEleveAsync(idEcoleCourante, idEleveCourant,
                liens -> Platform.runLater(() -> {
                    if (liens == null || liens.isEmpty()) {
                        afficherContactsVides();
                        return;
                    }

                    // 2. On cherche en priorité le contact principal, sinon on prend le premier
                    ParentEleve lienChoisi = liens.stream()
                            .filter(ParentEleve::isEstContactPrincipal)
                            .findFirst()
                            .orElse(liens.get(0));

                    lienParentPrincipal = lienChoisi;

                    // 3. On charge le parent par son ID
                    parentService.chargerAsync(lienChoisi.getIdParent(),
                            optParent -> Platform.runLater(() -> {
                                if (optParent.isPresent()) {
                                    parentPrincipal = optParent.get();
                                    remplirContacts(parentPrincipal, lienParentPrincipal);

                                    // ✅ Mise à jour de l'adresse dans la fiche avec celle du parent
                                    if (lblAdresse != null) {
                                        String adresse = parentPrincipal.getAdresse();
                                        lblAdresse.setText((adresse == null || adresse.isBlank()) ? "Non renseignée" : adresse);
                                    }
                                } else {
                                    afficherContactsVides();
                                    if (lblAdresse != null) lblAdresse.setText("-");
                                }
                            }),
                            err -> Platform.runLater(() -> {
                                afficherContactsVides();
                                if (lblAdresse != null) lblAdresse.setText("-");
                            })
                    );
                }),
                err -> Platform.runLater(() -> {
                    afficherContactsVides();
                    if (lblAdresse != null) lblAdresse.setText("-");
                })
        );
    }

    private void remplirContacts(Parent p, ParentEleve lien) {
        String n = (val(p.getPrenom(), "") + " " + val(p.getNom(), "")).trim();
        lblParentNom.setText(n.isEmpty() ? "Non renseigné" : n);

        String lienP = val(lien.getLienParente(), "Responsable");
        String prof = val(p.getProfession(), "");
        lblParentLien.setText(prof.isEmpty() ? lienP : lienP + " · " + prof);

        btnAppelerParent.setText(val(p.getTelephone(), "-"));
        String wa = val(p.getWhatsapp(), "");
        if (wa.isBlank()) wa = val(p.getTelephone(), "-");
        btnWhatsappParent.setText(wa);

        String mail = val(p.getEmail(), "");
        btnEmailParent.setText(mail.isBlank() ? "Email" : mail);
    }

    private void afficherContactsVides() {
        lblParentNom.setText("Aucun responsable");
        lblParentLien.setText("-");
        btnAppelerParent.setText("-");
        btnWhatsappParent.setText("-");
        btnEmailParent.setText("Email");
    }

    /* ============================================================
       INSCRIPTION ACTIVE (classe)
       ============================================================ */
        /* ============================================================
       INSCRIPTION ACTIVE (classe)
       ============================================================ */
    private void chargerInscriptionActive() {
        inscriptionService.listerParEleveAsync(idEcoleCourante, idEleveCourant,
                list -> Platform.runLater(() -> {
                    // On prend l'inscription la plus récente
                    inscriptionActive = (list == null || list.isEmpty())
                            ? null
                            : list.get(list.size() - 1);

                    if (inscriptionActive == null
                            || inscriptionActive.getIdClasse() == null
                            || inscriptionActive.getIdClasse().isBlank()) {
                        appliquerClasseEtSexe("Non inscrit");
                        chargerNotesEtStats();
                        return;
                    }

                    // Charge la classe via ClasseService.chargerParIdAsync
                    classeService.chargerParIdAsync(inscriptionActive.getIdClasse(),
                            classe -> Platform.runLater(() -> {
                                String nomClasse = (classe != null)
                                        ? val(classe.getNomClasse(), "Non inscrit")
                                        : "Non inscrit";
                                appliquerClasseEtSexe(nomClasse);
                                chargerNotesEtStats();
                            }),
                            err -> Platform.runLater(() -> {
                                appliquerClasseEtSexe("Non inscrit");
                                chargerNotesEtStats();
                            })
                    );
                }),
                err -> Platform.runLater(() -> {
                    appliquerClasseEtSexe("Non inscrit");
                    chargerNotesEtStats();
                })
        );
    }

    /** Petit helper pour mettre à jour le label sans répéter le code. */
    private void appliquerClasseEtSexe(String nomClasse) {
        String sexe = (eleveActuel != null) ? val(eleveActuel.getSexe(), "-") : "-";
        lblClasseSexe.setText(nomClasse + " · " + sexe);
    }

    /* ============================================================
       NOTES ET STATISTIQUES
       ============================================================ */
    private void chargerNotesEtStats() {
        // À brancher quand tu auras NoteService / AssiduiteService
        lblMoyenneGenerale.setText("-");
        lblTotalAbsences.setText("-");
        lblRangClasse.setText("-");

        List<NoteLigneDto> notes = List.of(); // remplacé par le service de notes
        tableNotes.setItems(FXCollections.observableArrayList(notes));
        tableNotes.setPlaceholder(new Label("Aucune note disponible pour cette période."));
    }

    /* ============================================================
       ACTIONS BOUTONS PARENT
       ============================================================ */
    private void appelerParent() {
        if (parentPrincipal == null || val(parentPrincipal.getTelephone(), "").isBlank()) {
            ToastNotification.info(null, "Aucun numéro renseigné.");
            return;
        }
        String tel = parentPrincipal.getTelephone().replaceAll("[^0-9+]", "");
        try { java.awt.Desktop.getDesktop().browse(new java.net.URI("tel:" + tel)); }
        catch (Exception ex) { ToastNotification.info(null, "Numéro : " + tel); }
    }

    private void ouvrirWhatsapp() {
        if (parentPrincipal == null) { ToastNotification.info(null, "Aucun contact."); return; }
        String num = val(parentPrincipal.getWhatsapp(), val(parentPrincipal.getTelephone(), ""));
        if (num.isBlank()) { ToastNotification.info(null, "Aucun WhatsApp."); return; }
        String digits = num.replaceAll("[^0-9]", "");
        if (digits.startsWith("237")) digits = digits.substring(3);
        String url = "https://wa.me/237" + digits;
        try { java.awt.Desktop.getDesktop().browse(new java.net.URI(url)); }
        catch (Exception ex) { ToastNotification.info(null, "Lien : " + url); }
    }

    private void envoyerEmail() {
        if (parentPrincipal == null || val(parentPrincipal.getEmail(), "").isBlank()) {
            ToastNotification.info(null, "Aucun email renseigné.");
            return;
        }
        try { java.awt.Desktop.getDesktop().browse(new java.net.URI("mailto:" + parentPrincipal.getEmail())); }
        catch (Exception ex) { ToastNotification.info(null, "Email : " + parentPrincipal.getEmail()); }
    }

    /* ============================================================
       VALEURS VIDES / HELPERS
       ============================================================ */
    private void afficherValeursVides() {
        lblMatriculeTitre.setText("Matricule : -");
        lblMatricule.setText("-");
        lblNomComplet.setText("Chargement...");
        badgeStatut.setText("-");
        lblClasseSexe.setText("- · -");
        lblDateNaissance.setText("-");
        lblLieuNaissance.setText("-");
        lblNationalite.setText("-");
        lblMoyenneGenerale.setText("-");
        lblTotalAbsences.setText("-");
        lblRangClasse.setText("-");
        lblAdresse.setText("-");
        lblGroupeSanguin.setText("-");
        lblDateInscription.setText("-");
        if (avatarContainer != null) {
            StackPane placeholder = AvatarUtil.creerGrandAvatar(null, null, null, null, null);
            avatarContainer.getChildren().setAll(placeholder.getChildrenUnmodifiable());
        }        afficherContactsVides();
    }

    private static String val(String v, String defaut) {
        return (v == null || v.isBlank()) ? defaut : v.trim();
    }

//    private static String initiales(String prenom, String nom) {
//        String s = "";
//        if (prenom != null && !prenom.isBlank()) s += Character.toUpperCase(prenom.charAt(0));
//        if (nom != null && !nom.isBlank()) s += Character.toUpperCase(nom.charAt(0));
//        return s.isEmpty() ? "?" : s;
//    }

    /* ============================================================
       DTO POUR LE TABLEAU DES NOTES
       ============================================================ */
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