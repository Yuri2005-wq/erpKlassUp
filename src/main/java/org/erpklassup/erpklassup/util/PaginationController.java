package org.erpklassup.erpklassup.util;

import javafx.application.Platform;
import javafx.beans.property.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Contrôleur de pagination réutilisable.
 *
 * <p>Centralise :
 * <ul>
 *   <li>la page courante, la taille, le total,</li>
 *   <li>le chargement asynchrone via un loader,</li>
 *   <li>le rafraîchissement de la page courante uniquement (pas tout),</li>
 *   <li>la fusion intelligente des résultats (préserve les objets inchangés).</li>
 * </ul>
 *
 * <p>Utilisation :
 * <pre>{@code
 * PaginationController<EleveLigne> pager = new PaginationController<>(
 *     25,
 *     page -> eleveService.rechercher(filtreAvecPage(page)),  // renvoie ResultatPagine
 *     EleveLigne::idEleve
 * );
 * pager.setPageSize(50);
 * pager.allerPage(2);
 * pager.rafraichirPageCourante();   // ne recharge QUE la page 2
 * }</pre>
 */
public class PaginationController<T> {

    /* ============================================================ */
    public record Page<T>(List<T> elements, long total, int page, int taillePage) {
        public int totalPages() {
            if (taillePage <= 0) return 1;
            return Math.max(1, (int) Math.ceil((double) total / taillePage));
        }
    }

    @FunctionalInterface
    public interface PageLoader<T> {
        Page<T> charger(int page, int taillePage) throws Exception;
    }

    /* ============================================================ */
    private final IntegerProperty pageCourante = new SimpleIntegerProperty(1);
    private final IntegerProperty taillePage = new SimpleIntegerProperty(25);
    private final LongProperty total = new SimpleLongProperty(0);
    private final BooleanProperty chargement = new SimpleBooleanProperty(false);
    private final ObservableList<T> elementsPage = FXCollections.observableArrayList();

    private final PageLoader<T> loader;
    private final Function<T, String> idExtractor;
    private final Consumer<Throwable> onErreur;
    private final BiConsumer<Page<T>, Boolean> onCharge; // (page, estRefresh)

    private int jeton = 0;          // anti-réponse-obsolète
    private boolean refreshEnCours = false;

    public PaginationController(int taillePage,
                                PageLoader<T> loader,
                                Function<T, String> idExtractor) {
        this(taillePage, loader, idExtractor,
                err -> System.err.println("Erreur pagination : " + err.getMessage()),
                (page, isRefresh) -> {});
    }

    public PaginationController(int taillePage,
                                PageLoader<T> loader,
                                Function<T, String> idExtractor,
                                Consumer<Throwable> onErreur,
                                BiConsumer<Page<T>, Boolean> onCharge) {
        this.taillePage.set(taillePage);
        this.loader = loader;
        this.idExtractor = idExtractor;
        this.onErreur = onErreur;
        this.onCharge = onCharge;
    }

    /* ============================================================
       API PUBLIQUE
       ============================================================ */

    public IntegerProperty pageCouranteProperty() { return pageCourante; }
    public IntegerProperty taillePageProperty()   { return taillePage; }
    public LongProperty totalProperty()           { return total; }
    public BooleanProperty chargementProperty()   { return chargement; }
    public ObservableList<T> getElementsPage()    { return elementsPage; }

    public int getPageCourante() { return pageCourante.get(); }
    public int getTaillePage()   { return taillePage.get(); }
    public long getTotal()       { return total.get(); }
    public int getTotalPages()   { return Math.max(1, (int) Math.ceil((double) total.get() / taillePage.get())); }

    /** Charge la page demandée (asynchrone). */
    public void allerPage(int page) {
        if (page < 1) page = 1;
        if (page > getTotalPages()) page = getTotalPages();
        pageCourante.set(page);
        charger(false);
    }

    /** Recharge la page courante SANS changer de page (bouton "Actualiser", auto-refresh). */
    public void rafraichirPageCourante() {
        if (refreshEnCours) return;
        refreshEnCours = true;
        charger(true);
    }

    /** Change la taille et reste sur la page 1 (ou page courante si possible). */
    public void setTaillePage(int nouvelleTaille) {
        if (nouvelleTaille <= 0) return;
        taillePage.set(nouvelleTaille);
        if (pageCourante.get() > getTotalPages()) pageCourante.set(getTotalPages());
        charger(false);
    }

    /** Reset à la page 1 (à appeler quand les filtres changent). */
    public void reset() {
        pageCourante.set(1);
        charger(false);
    }

    /* ============================================================
       IMPLÉMENTATION
       ============================================================ */

    private void charger(boolean estRefresh) {
        final int monJeton = ++jeton;
        final int page = pageCourante.get();
        final int taille = taillePage.get();

        chargement.set(true);

        new Thread(() -> {
            try {
                Page<T> resultat = loader.charger(page, taille);
                Platform.runLater(() -> {
                    if (monJeton != jeton) return;    // réponse obsolète

                    // Fusion intelligente : préserve les instances inchangées
                    FusionListeUtil.fusionner(elementsPage, resultat.elements(), idExtractor);

                    total.set(resultat.total());
                    chargement.set(false);
                    onCharge.accept(resultat, estRefresh);
                });
            } catch (Exception ex) {
                Platform.runLater(() -> {
                    if (monJeton != jeton) return;
                    chargement.set(false);
                    onErreur.accept(ex);
                });
            } finally {
                if (estRefresh) refreshEnCours = false;
            }
        }, "Pagination-" + page).start();
    }
}