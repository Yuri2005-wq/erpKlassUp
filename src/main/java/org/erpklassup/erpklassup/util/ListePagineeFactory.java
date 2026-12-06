package org.erpklassup.erpklassup.util;

import javafx.scene.Node;
import javafx.scene.control.Pagination;
import javafx.scene.layout.VBox;

import java.util.function.Function;

/**
 * Factory qui assemble PaginationController + KanbanVirtualise + Pagination UI.
 * Utilisable dans TOUS les modules (élèves, personnels, classes, factures...).
 */

public final class ListePagineeFactory {

    public static <T> Assemblage<T> assembler(
            PaginationController.PageLoader<T> loader,
            Function<T, String> idExtractor,
            Function<T, Node> fabriqueCarte,
            VBox zoneCartes,
            Pagination paginationUI,
            int taillePageInitiale,
            Runnable onCharge) {

        PaginationController<T> pager = new PaginationController<>(
                taillePageInitiale, loader, idExtractor,
                err -> System.err.println("Erreur : " + err.getMessage()),
                (page, isRefresh) -> { if (onCharge != null) onCharge.run(); });

        KanbanVirtualise<T> kanban = new KanbanVirtualise<>(fabriqueCarte);
        kanban.setItems(pager.getElementsPage());
        zoneCartes.getChildren().setAll(kanban);

        if (paginationUI != null) {
            paginationUI.currentPageIndexProperty().addListener((obs, o, n) ->
                    pager.allerPage(n.intValue() + 1));
            pager.totalProperty().addListener((obs, o, n) ->
                    paginationUI.setPageCount(pager.getTotalPages()));
        }

        return new Assemblage<>(pager, kanban);
    }

    public record Assemblage<T>(PaginationController<T> pager, KanbanVirtualise<T> kanban) {}

    private ListePagineeFactory() {}
}