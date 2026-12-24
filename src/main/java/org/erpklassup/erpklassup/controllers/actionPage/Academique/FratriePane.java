package org.erpklassup.erpklassup.controllers.actionPage.Academique;


import javafx.concurrent.Task;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import org.erpklassup.erpklassup.dao.Academique.FratrieDAO;

import java.sql.Connection;
import java.util.List;
import java.util.function.Consumer;

public final class FratriePane extends VBox {

    @FunctionalInterface
    public interface ConnexionFactory {
        Connection ouvrir() throws Exception;
    }

    private ConnexionFactory connexions;
    private Consumer<String> ouvrirFiche;

    public FratriePane() {
        super(6);
    }

    public void configurer(ConnexionFactory connexions, Consumer<String> ouvrirFiche) {
        this.connexions = connexions;
        this.ouvrirFiche = ouvrirFiche;
    }

    public void charger(String idEcole, String idEleve) {
        getChildren().clear();
        Task<List<FratrieDAO.FrereSoeur>> tache = new Task<>() {
            @Override
            protected List<FratrieDAO.FrereSoeur> call() throws Exception {
                try (Connection cx = connexions.ouvrir()) {
                    return new FratrieDAO().trouver(cx, idEcole, idEleve);
                }
            }
        };
        tache.setOnSucceeded(e -> afficher(tache.getValue()));
        tache.setOnFailed(e -> getChildren().setAll(new Label("Impossible de charger la fratrie.")));
        new Thread(tache).start();
    }

    private void afficher(List<FratrieDAO.FrereSoeur> fratrie) {
        getChildren().setAll(new Label("Frères et sœurs (" + fratrie.size() + ")"));
        for (FratrieDAO.FrereSoeur f : fratrie) {
            String classe = f.classe() == null ? "sans classe" : f.classe();
            String lien = f.parentsCommuns() >= 2 ? "mêmes parents" : "un parent commun";
            Hyperlink ligne = new Hyperlink(
                    f.nom() + " " + f.prenom() + "  ·  " + classe + "  ·  " + lien);
            ligne.setOnAction(e -> ouvrirFiche.accept(f.idEleve()));
            getChildren().add(ligne);
        }
    }
}