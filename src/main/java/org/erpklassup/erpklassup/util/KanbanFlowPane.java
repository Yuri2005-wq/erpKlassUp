package org.erpklassup.erpklassup.util;

import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.function.Function;

/**
 * Kanban fluide : affiche les cartes côte à côte avec retour à la ligne automatique.
 * Remplace KanbanVirtualise (qui utilisait une ListView verticale).
 */
public class KanbanFlowPane<T> extends VBox {

    private final FlowPane flowPane;
    private final Function<T, Node> fabriqueCarte;
    private ObservableList<T> items;

    public KanbanFlowPane(Function<T, Node> fabriqueCarte) {
        this.fabriqueCarte = fabriqueCarte;

        flowPane = new FlowPane();
        flowPane.setHgap(20); // Espacement horizontal entre les cartes
        flowPane.setVgap(20); // Espacement vertical entre les lignes
        flowPane.setPadding(new Insets(12));

        ScrollPane scrollPane = new ScrollPane(flowPane);
        scrollPane.setFitToWidth(true);   // Permet au FlowPane de prendre toute la largeur
        scrollPane.setFitToHeight(true);
        scrollPane.setStyle("-fx-background-color: transparent; -fx-background: transparent; -fx-border-color: transparent;");
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        getChildren().add(scrollPane);
    }

    public void setItems(ObservableList<T> items) {
        this.items = items;
        this.items.addListener((ListChangeListener<T>) change -> rafraichir());
        rafraichir();
    }

    public void rafraichir() {
        flowPane.getChildren().clear();
        if (items == null || items.isEmpty()) return;

        // On génère les cartes de la page courante (25 ou 50 max)
        for (T item : items) {
            flowPane.getChildren().add(fabriqueCarte.apply(item));
        }
    }
}