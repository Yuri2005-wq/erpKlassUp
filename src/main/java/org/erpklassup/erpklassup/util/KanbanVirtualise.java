package org.erpklassup.erpklassup.util;

import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.FlowPane;

import java.util.function.Function;

/**
 * Liste virtualisée façon "Kanban / cartes".
 *
 * <p>Utilise une {@link ListView} dont chaque cellule contient une carte.
 * Seules les cartes visibles (10-15) sont instanciées, même avec 100 000 éléments.
 *
 * <p>Utilisation :
 * <pre>{@code
 * KanbanVirtualise<EleveLigne> kanban = new KanbanVirtualise<>(this::creerCarteEleve);
 * kanban.setItems(pager.getElementsPage());
 * container.getChildren().add(kanban);
 * }</pre>
 */
public class KanbanVirtualise<T> extends FlowPane {

    private final ListView<T> liste;
    private final Function<T, Node> fabriqueCarte;

    /** Nombre de colonnes visé (adapté à la largeur du conteneur). */
    private int colonnesCibles = 3;

    public KanbanVirtualise(Function<T, Node> fabriqueCarte) {
        this.fabriqueCarte = fabriqueCarte;

        liste = new ListView<>();
        liste.setCellFactory(lv -> new CarteCell());
        liste.getStyleClass().add("kanban-list");
        liste.setStyle("-fx-background-color: transparent;");
        liste.setFocusTraversable(false);

        // On empêche le scroll interne : c'est le parent qui scrolle
        liste.setFixedCellSize(-1);
        getChildren().add(liste);

        setHgap(16);
        setVgap(16);
        setAlignment(Pos.TOP_LEFT);

        // Le FlowPane prend toute la largeur → la ListView aussi
        liste.prefWidthProperty().bind(widthProperty());
        liste.prefHeightProperty().bind(heightProperty());

        // Ajuste le nombre de colonnes selon la largeur
        widthProperty().addListener((obs, old, w) -> ajusterColonnes(w.doubleValue()));
    }

    public void setItems(ObservableList<T> items) {
        liste.setItems(items);
    }

    public ListView<T> getListView() {
        return liste;
    }

    private void ajusterColonnes(double largeur) {
        if (largeur < 300) colonnesCibles = 1;
        else if (largeur < 640) colonnesCibles = 2;
        else if (largeur < 1000) colonnesCibles = 3;
        else if (largeur < 1400) colonnesCibles = 4;
        else colonnesCibles = 5;
    }

    /* ============================================================ */

    private class CarteCell extends ListCell<T> {
        @Override
        protected void updateItem(T item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setGraphic(null);
                setText(null);
            } else {
                setGraphic(fabriqueCarte.apply(item));
            }
        }
    }
}