package org.erpklassup.erpklassup.util;

import javafx.animation.FadeTransition;
import javafx.concurrent.Task;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.TableView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.erpklassup.erpklassup.WindowsTitleBar;

import java.io.IOException;
import java.util.function.BiConsumer;

/**
 * Classe utilitaire centralisée pour la navigation.
 * Reproduit exactement le comportement de HelloController.retournerAuLogin(Stage).
 *
 * Utilisable depuis :
 *   - HelloController (déconnexion manuelle)
 *   - RafraichisseurPermissions (déconnexion forcée)
 *   - Tout autre composant ayant besoin de rediriger vers le login
 */
public final class NavigationUtil {

    private NavigationUtil() {
        throw new UnsupportedOperationException("Classe utilitaire — ne pas instancier");
    }

    /**
     * Change la scène du Stage courant vers l'écran de login.
     * (SANS créer un nouveau Stage)
     *
     * @param currentStage Le Stage à rediriger
     * @throws IOException Si le FXML de login ne peut pas être chargé
     */
    public static void retournerAuLogin(Stage currentStage) throws IOException {

        FXMLLoader loader = new FXMLLoader(
                NavigationUtil.class.getResource("/org/erpklassup/erpklassup/view/RBAC/login-view.fxml"));
        Parent loginRoot = loader.load();

        Scene loginScene = new Scene(loginRoot, 1000, 640);

        Scene sceneActuelle = currentStage.getScene();
        Parent rootActuel = sceneActuelle != null ? sceneActuelle.getRoot() : null;

        Runnable appliquerNouvelleScene = () -> {
            // ✅ sortir du mode maximisé AVANT de fixer la taille,
            // sinon setWidth/setHeight sont silencieusement ignorés par Windows
            if (currentStage.isMaximized()) {
                currentStage.setMaximized(false);
            }

            currentStage.setScene(loginScene);
            currentStage.setWidth(1000);
            currentStage.setHeight(640);
            currentStage.setResizable(false);
            currentStage.setTitle("KlassUp - Connexion");
            currentStage.centerOnScreen();

            WindowsTitleBar.setTitleBarColor(currentStage, "#16213A");

            loginRoot.setOpacity(0);
            FadeTransition fadeIn = new FadeTransition(Duration.millis(220), loginRoot);
            fadeIn.setFromValue(0);
            fadeIn.setToValue(1);
            fadeIn.play();
        };

        if (rootActuel != null) {
            FadeTransition fadeOut = new FadeTransition(Duration.millis(180), rootActuel);
            fadeOut.setFromValue(1);
            fadeOut.setToValue(0);
            fadeOut.setOnFinished(e -> appliquerNouvelleScene.run());
            fadeOut.play();
        } else {
            appliquerNouvelleScene.run();
        }
    }



    public static void retournerBord(Stage currentStage) throws IOException {

        FXMLLoader loader = new FXMLLoader(
                NavigationUtil.class.getResource("/org/erpklassup/erpklassup/hello-view.fxml"));
        Parent loginRoot = loader.load();

        Scene loginScene = new Scene(loginRoot, 1500, 950);

        Scene sceneActuelle = currentStage.getScene();
        Parent rootActuel = sceneActuelle != null ? sceneActuelle.getRoot() : null;

        Runnable appliquerNouvelleScene = () -> {
            // ✅ sortir du mode maximisé AVANT de fixer la taille,
            // sinon setWidth/setHeight sont silencieusement ignorés par Windows
            if (currentStage.isMaximized()) {
                currentStage.setMaximized(false);
            }

            currentStage.setScene(loginScene);
            currentStage.setWidth(1000);
            currentStage.setHeight(640);
            currentStage.setResizable(false);
            currentStage.setTitle("KlassUp - Connexion");
            currentStage.centerOnScreen();

            WindowsTitleBar.setTitleBarColor(currentStage, "#16213A");

            loginRoot.setOpacity(0);
            FadeTransition fadeIn = new FadeTransition(Duration.millis(220), loginRoot);
            fadeIn.setFromValue(0);
            fadeIn.setToValue(1);
            fadeIn.play();
        };

        if (rootActuel != null) {
            FadeTransition fadeOut = new FadeTransition(Duration.millis(180), rootActuel);
            fadeOut.setFromValue(1);
            fadeOut.setToValue(0);
            fadeOut.setOnFinished(e -> appliquerNouvelleScene.run());
            fadeOut.play();
        } else {
            appliquerNouvelleScene.run();
        }
    }


    public static <T> void configurerDoubleClicNavigation(
            TableView<T> tableView,
            StackPane rootStack,
            VBox vuePrincipale,
            String fxmlPath,
            BiConsumer<FXMLLoader, Runnable> dataInitializer
    ) {
        // Intercepte les clics directement sur le tableau pour éviter les blocages de cellules riches
        tableView.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                T item = tableView.getSelectionModel().getSelectedItem();
                if (item != null) {
                    lancerNavigationFluide(rootStack, vuePrincipale, fxmlPath, dataInitializer);
                }
            }
        });
    }

    /**
     * Exécute le chargement en arrière-plan (Task) et déclenche l'animation d'ouverture.
     */
    private static void lancerNavigationFluide(
            StackPane rootStack,
            VBox vuePrincipale,
            String fxmlPath,
            BiConsumer<FXMLLoader, Runnable> dataInitializer
    ) {
        Task<Parent> loadTask = new Task<>() {
            @Override
            protected Parent call() throws Exception {
                FXMLLoader loader = I18nManager.getInstance().creerLoader(
                        NavigationUtil.class,
                        fxmlPath
                );
                Parent detailView = loader.load();

                // Définition de l'action de retour en arrière (animation inverse)
                Runnable actionRetour = () -> {
                    AnimationsUtil.transitionEtapeWizard(detailView, vuePrincipale, false);
                };

                // Initialisation personnalisée du contrôleur cible
                if (dataInitializer != null) {
                    dataInitializer.accept(loader, actionRetour);
                }

                return detailView;
            }
        };

        loadTask.setOnSucceeded(e -> {
            Parent detailView = loadTask.getValue();
            if (!rootStack.getChildren().contains(detailView)) {
                rootStack.getChildren().add(detailView);
            }
            // Animation vers l'avant
            AnimationsUtil.transitionEtapeWizard(vuePrincipale, detailView, true);
        });

        loadTask.setOnFailed(e -> {
            Throwable err = loadTask.getException();
            System.err.println("❌ Erreur de navigation vers " + fxmlPath + " : " + (err != null ? err.getMessage() : "Inconnue"));
            if (err != null) err.printStackTrace();
            AlertUtil.afficherErreur("Erreur", "Impossible d'ouvrir la page demandée.");
        });

        new Thread(loadTask).start();
    }

    /**
     * Configure le double-clic sur une carte (Node) en vue Kanban pour lancer
     * la navigation fluide vers une vue de détail.
     *
     * @param carte           Le composant graphique cliquable (ex: VBox représentant une carte)
     * @param rootStack       Le StackPane racine
     * @param vuePrincipale   Le conteneur VBox principal de la liste/kanban actuelle
     * @param fxmlPath        Le chemin vers le fichier FXML de la vue de détail
     * @param dataInitializer Un callback pour initialiser le contrôleur de destination
     */
    public static void configurerDoubleClicCarte(
            Node carte,
            StackPane rootStack,
            VBox vuePrincipale,
            String fxmlPath,
            BiConsumer<FXMLLoader, Runnable> dataInitializer
    ) {
        carte.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                lancerNavigationFluide(rootStack, vuePrincipale, fxmlPath, dataInitializer);
            }
        });
    }

    /**
     * Navigue vers une vue de détail de manière programmatique (ex: menu contextuel ou bouton),
     * avec un chargement asynchrone et une transition wizard vers l'avant.
     *
     * @param rootStack       Le StackPane racine
     * @param vuePrincipale   Le conteneur VBox principal de la vue actuelle
     * @param fxmlPath        Le chemin vers le fichier FXML de destination
     * @param dataInitializer Le callback pour initialiser le contrôleur cible et gérer le retour
     */
    public static void naviguerVersFiche(
            StackPane rootStack,
            VBox vuePrincipale,
            String fxmlPath,
            BiConsumer<FXMLLoader, Runnable> dataInitializer
    ) {
        lancerNavigationFluide(rootStack, vuePrincipale, fxmlPath, dataInitializer);
    }

}