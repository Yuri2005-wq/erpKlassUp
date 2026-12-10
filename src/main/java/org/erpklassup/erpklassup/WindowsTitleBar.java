package org.erpklassup.erpklassup;

import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.win32.StdCallLibrary;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Colore la barre de titre Windows (caption + bordure + texte) de n'importe
 * quel Stage JavaFX.
 *
 * Utilisation : WindowsTitleBar.installer(stage); AVANT stage.show().
 * Tout le reste (attente du HWND natif, nouvelles tentatives, cache,
 * réapplication au focus, nettoyage à la fermeture) est automatique.
 */
public final class WindowsTitleBar {

    /* ═══════════ CONFIGURATION ═══════════ */

    public static final String COULEUR_APP = "#16213A";
    private static final String COULEUR_TEXTE = "#FFFFFF";

    private static final int MAX_TENTATIVES = 20;
    private static final Duration DELAI_TENTATIVE = Duration.millis(25);

    /* ═══════════ CONSTANTES WINDOWS ═══════════ */

    private static final int DWMWA_BORDER_COLOR = 34;
    private static final int DWMWA_CAPTION_COLOR = 35;
    private static final int DWMWA_TEXT_COLOR = 36;

    private static final boolean IS_WINDOWS =
            System.getProperty("os.name", "")
                    .toLowerCase()
                    .contains("win");

    private interface Dwmapi extends StdCallLibrary {

        Dwmapi INSTANCE = Native.load("dwmapi", Dwmapi.class);

        int DwmSetWindowAttribute(
                WinDef.HWND hwnd,
                int dwAttribute,
                IntByReference pvAttribute,
                int cbAttribute
        );
    }

    /* ═══════════ ÉTAT INTERNE ═══════════ */

    private static final Map<Stage, String> COULEURS =
            Collections.synchronizedMap(new WeakHashMap<>());

    private static final Map<Stage, WinDef.HWND> CACHE_HWND =
            Collections.synchronizedMap(new WeakHashMap<>());

    private static final Set<Stage> EN_COURS =
            Collections.synchronizedSet(
                    Collections.newSetFromMap(new WeakHashMap<>()));

    /** Caractères de largeur nulle servant de marqueur unique. */
    private static final char BIT_ZERO = '\u200B'; // ZERO WIDTH SPACE
    private static final char BIT_UN = '\u200C';   // ZERO WIDTH NON-JOINER

    private static final AtomicLong COMPTEUR = new AtomicLong();

    /** Passe à true si l'API DWM n'existe pas (Windows 10 et antérieurs). */
    private static volatile boolean dwmNonSupporte = false;

    private WindowsTitleBar() {
    }

    private enum Resultat {
        OK,
        HWND_INTROUVABLE,
        NON_SUPPORTE
    }

    /* ═══════════ API PUBLIQUE ═══════════ */

    /** Installe la couleur par défaut de l'application sur ce Stage. */
    public static void installer(Stage stage) {
        installer(stage, COULEUR_APP);
    }

    /** Variante pratique pour un Window (Dialog JavaFX, popup, etc.). */
    public static void installer(Window fenetre) {
        if (fenetre instanceof Stage stage) {
            installer(stage, COULEUR_APP);
        }
    }

    /**
     * Point d'entrée unique. À appeler une seule fois par Stage,
     * idéalement juste avant stage.show() (fonctionne aussi après).
     */
    public static void installer(Stage stage, String couleurHex) {
        if (!IS_WINDOWS || stage == null) {
            return;
        }

        hexVersRgb(couleurHex); // validation immédiate du format

        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> installer(stage, couleurHex));
            return;
        }

        boolean dejaInstalle = COULEURS.put(stage, couleurHex) != null;

        if (dejaInstalle) {
            planifier(stage); // simple changement de couleur
            return;
        }

        stage.showingProperty().addListener((obs, avant, visible) -> {
            if (visible) {
                planifier(stage);
            } else {
                CACHE_HWND.remove(stage);
            }
        });

        // Windows réinitialise parfois la caption (thème, veille, DPI)
        stage.focusedProperty().addListener((obs, avant, actif) -> {
            if (actif) {
                planifier(stage);
            }
        });

        if (stage.isShowing()) {
            planifier(stage);
        }
    }

    /** Force une réapplication immédiate (rarement utile). */
    public static void rafraichir(Stage stage) {
        if (stage != null && COULEURS.containsKey(stage)) {
            planifier(stage);
        }
    }

    public static void oublierStage(Stage stage) {
        if (stage != null) {
            CACHE_HWND.remove(stage);
            COULEURS.remove(stage);
            EN_COURS.remove(stage);
        }
    }

    /* ═══════════ ORCHESTRATION ═══════════ */

    private static void planifier(Stage stage) {
        if (dwmNonSupporte || !EN_COURS.add(stage)) {
            return;
        }

        Platform.runLater(() -> tenter(stage, 0));
    }

    private static void tenter(Stage stage, int tentative) {
        if (!stage.isShowing() || dwmNonSupporte) {
            EN_COURS.remove(stage);
            return;
        }

        Resultat resultat = appliquer(stage);

        if (resultat != Resultat.HWND_INTROUVABLE) {
            EN_COURS.remove(stage);
            return;
        }

        if (tentative >= MAX_TENTATIVES - 1) {
            EN_COURS.remove(stage);
            System.err.println(
                    "Barre de titre non colorée (HWND introuvable) : "
                            + stage.getTitle());
            return;
        }

        PauseTransition pause = new PauseTransition(DELAI_TENTATIVE);
        pause.setOnFinished(e -> tenter(stage, tentative + 1));
        pause.play();
    }

    private static Resultat appliquer(Stage stage) {
        WinDef.HWND hwnd = resoudreHwnd(stage);

        if (hwnd == null) {
            return Resultat.HWND_INTROUVABLE;
        }

        String couleur = COULEURS.getOrDefault(stage, COULEUR_APP);
        int[] fond = hexVersRgb(couleur);
        int[] texte = hexVersRgb(COULEUR_TEXTE);

        Resultat caption = definirCouleur(hwnd, DWMWA_CAPTION_COLOR, fond);

        if (caption != Resultat.OK) {
            return caption;
        }

        definirCouleur(hwnd, DWMWA_BORDER_COLOR, fond);
        definirCouleur(hwnd, DWMWA_TEXT_COLOR, texte);

        return Resultat.OK;
    }

    private static Resultat definirCouleur(
            WinDef.HWND hwnd, int attribut, int[] rgb) {

        int colorRef = (rgb[2] << 16) | (rgb[1] << 8) | rgb[0]; // 0x00BBGGRR

        int hresult = Dwmapi.INSTANCE.DwmSetWindowAttribute(
                hwnd,
                attribut,
                new IntByReference(colorRef),
                Integer.BYTES
        );

        if (hresult == 0) {
            return Resultat.OK;
        }

        // 0x80070057 = E_INVALIDARG : attribut inconnu de ce Windows
        if (hresult == 0x80070057) {
            dwmNonSupporte = true;
            System.out.println(
                    "Couleur de barre de titre non supportée "
                            + "par cette version de Windows "
                            + "(Windows 11 build 22000+ requis).");
        } else {
            System.err.printf(
                    "DwmSetWindowAttribute : attribut=%d HRESULT=0x%08X%n",
                    attribut, hresult);
        }

        return Resultat.NON_SUPPORTE;
    }

    /* ═══════════ RÉSOLUTION DU HWND ═══════════ */

    private static WinDef.HWND resoudreHwnd(Stage stage) {
        WinDef.HWND enCache = CACHE_HWND.get(stage);

        if (estFenetreValide(enCache)) {
            return enCache;
        }

        CACHE_HWND.remove(stage);

        WinDef.HWND hwnd = rechercherParMarqueur(stage);

        if (hwnd != null) {
            CACHE_HWND.put(stage, hwnd);
        }

        return hwnd;
    }

    /**
     * Marque temporairement le titre du Stage avec des caractères invisibles
     * uniques, puis retrouve la fenêtre native du processus courant qui porte
     * exactement ce titre. Indépendant du focus, des doublons de titre et des
     * accents.
     */
    private static WinDef.HWND rechercherParMarqueur(Stage stage) {
        final String titreOriginal = stage.getTitle();
        final String marqueur =
                (titreOriginal == null ? "" : titreOriginal) + nouveauMarqueur();

        final int pid = Kernel32.INSTANCE.GetCurrentProcessId();
        final WinDef.HWND[] trouve = new WinDef.HWND[1];

        stage.setTitle(marqueur); // SetWindowText natif, synchrone

        try {
            User32.INSTANCE.EnumWindows((hwnd, data) -> {
                try {
                    if (!estFenetreValide(hwnd)) {
                        return true;
                    }

                    IntByReference processus = new IntByReference();
                    User32.INSTANCE.GetWindowThreadProcessId(hwnd, processus);

                    if (processus.getValue() != pid) {
                        return true;
                    }

                    if (!marqueur.equals(lireTitre(hwnd))) {
                        return true;
                    }

                    trouve[0] = hwnd;
                    return false; // fenêtre trouvée, on arrête

                } catch (Throwable erreur) {
                    // Une exception ne doit jamais sortir d'un callback JNA
                    return true;
                }
            }, null);

        } finally {
            stage.setTitle(titreOriginal);
        }

        return trouve[0];
    }

    private static String nouveauMarqueur() {
        long valeur = COMPTEUR.incrementAndGet();
        StringBuilder marqueur = new StringBuilder(25);

        marqueur.append(BIT_UN); // délimiteur

        for (int i = 0; i < 24; i++) {
            marqueur.append(((valeur >> i) & 1L) == 1L ? BIT_UN : BIT_ZERO);
        }

        return marqueur.toString();
    }

    private static String lireTitre(WinDef.HWND hwnd) {
        int longueur = User32.INSTANCE.GetWindowTextLength(hwnd);

        if (longueur <= 0) {
            return "";
        }

        char[] tampon = new char[longueur + 1];
        User32.INSTANCE.GetWindowText(hwnd, tampon, tampon.length);

        return Native.toString(tampon);
    }

    private static boolean estFenetreValide(WinDef.HWND hwnd) {
        if (hwnd == null) {
            return false;
        }

        Pointer pointeur = hwnd.getPointer();

        if (pointeur == null || Pointer.nativeValue(pointeur) == 0L) {
            return false;
        }

        return User32.INSTANCE.IsWindow(hwnd);
    }

    private static int[] hexVersRgb(String couleurHex) {
        if (couleurHex == null) {
            throw new IllegalArgumentException("Couleur null");
        }

        String hex = couleurHex.trim();

        if (hex.startsWith("#")) {
            hex = hex.substring(1);
        }

        if (!hex.matches("[0-9a-fA-F]{6}")) {
            throw new IllegalArgumentException(
                    "Format attendu #RRGGBB, reçu : " + couleurHex);
        }

        return new int[]{
                Integer.parseInt(hex.substring(0, 2), 16),
                Integer.parseInt(hex.substring(2, 4), 16),
                Integer.parseInt(hex.substring(4, 6), 16)
        };
    }
}



//package org.erpklassup.erpklassup;
//
//import com.sun.jna.Native;
//import com.sun.jna.platform.win32.User32;
//import com.sun.jna.platform.win32.WinDef;
//import com.sun.jna.win32.StdCallLibrary;
//import javafx.stage.Stage;
//
//import java.util.Map;
//import java.util.WeakHashMap;
//
///**
// * Classe utilitaire pour changer la couleur de la barre de titre Windows.
// *
// * ✅ Le HWND de chaque Stage est capturé une seule fois et mis en cache dans
// * hwndCache. On évite ainsi de rappeler GetForegroundWindow() à chaque
// * changement de couleur, ce qui est fragile (mauvais HWND si le focus a
// * transitoirement quitté la fenêtre).
// *
// * ✅ resolveHwnd() vérifie en plus avec User32.IsWindow() que le HWND en
// * cache correspond toujours à une fenêtre native existante. Si un hide()/
// * show() (ou tout autre mécanisme) a recréé le HWND, le cache est
// * automatiquement invalidé et un nouveau HWND est capturé.
// */
//public class WindowsTitleBar {
//
//    // Interface JNA pour Dwmapi.dll
//    private interface Dwmapi extends StdCallLibrary {
//        Dwmapi INSTANCE = Native.load("dwmapi", Dwmapi.class);
//
//        int DwmSetWindowAttribute(
//                WinDef.HWND hwnd,
//                int dwAttribute,
//                byte[] pvAttribute,
//                int cbAttribute
//        );
//    }
//
//    // Constantes DWM
//    private static final int DWMWA_BORDER_COLOR = 34;
//    private static final int DWMWA_CAPTION_COLOR = 35;
//    private static final int DWMWA_TEXT_COLOR = 36;
//
//    // ✅ Cache HWND par Stage (WeakHashMap pour ne pas retenir le Stage en mémoire)
//    private static final Map<Stage, WinDef.HWND> hwndCache = new WeakHashMap<>();
//
//    private static final boolean IS_WINDOWS =
//            System.getProperty("os.name").toLowerCase().contains("win");
//
//    /**
//     * Change la couleur de la barre de titre Windows (caption + bordure + texte).
//     * @param stage Le stage JavaFX
//     * @param hexColor La couleur en hexadécimal (ex: "#16213A")
//     */
//    public static void setTitleBarColor(Stage stage, String hexColor) {
//        if (!IS_WINDOWS || stage == null) {
//            return;
//        }
//
//        try {
//            WinDef.HWND hwnd = resolveHwnd(stage);
//            if (hwnd == null) {
//                System.out.println("Impossible de résoudre le HWND pour ce stage");
//                return;
//            }
//
//            int[] rgb = hexToRgb(hexColor);
//            int r = rgb[0];
//            int g = rgb[1];
//            int b = rgb[2];
//
//            applyCaptionColor(hwnd, r, g, b);
//            applyBorderColor(hwnd, r, g, b);
//            applyTextColor(hwnd, 255, 255, 255); // Texte blanc
//
//        } catch (Exception e) {
//            System.err.println("Erreur lors du changement de couleur : " + e.getMessage());
//        }
//    }
//
//    /**
//     * Change uniquement la couleur de la barre de titre (sans la bordure).
//     */
//    public static void setCaptionColorOnly(Stage stage, String hexColor) {
//        if (!IS_WINDOWS || stage == null) {
//            return;
//        }
//
//        try {
//            WinDef.HWND hwnd = resolveHwnd(stage);
//            if (hwnd == null) {
//                return;
//            }
//
//            int[] rgb = hexToRgb(hexColor);
//            applyCaptionColor(hwnd, rgb[0], rgb[1], rgb[2]);
//
//        } catch (Exception e) {
//            System.err.println("Erreur : " + e.getMessage());
//        }
//    }
//
//    /**
//     * ✅ À appeler explicitement juste après le tout premier stage.show()
//     * (dans HelloApplication.start(), avant de rendre le stage visible via
//     * setOpacity). Force la capture et la mise en cache du HWND pendant que
//     * le stage est garanti d'être au premier plan.
//     */
//    public static void enregistrerStage(Stage stage) {
//        if (!IS_WINDOWS || stage == null) {
//            return;
//        }
//        resolveHwnd(stage);
//    }
//
//    /**
//     * ✅ À appeler si le HWND doit être invalidé volontairement
//     * (rare — utile seulement si vous savez qu'une recréation native a eu lieu).
//     */
//    public static void oublierStage(Stage stage) {
//        hwndCache.remove(stage);
//    }
//
//    private static WinDef.HWND resolveHwnd(Stage stage) {
//        WinDef.HWND cached = hwndCache.get(stage);
//        if (cached != null && cached.getPointer() != null
//                && User32.INSTANCE.IsWindow(cached)) {
//            return cached;
//        }
//
//        WinDef.HWND hwnd = User32.INSTANCE.GetForegroundWindow();
//        if (hwnd == null || hwnd.getPointer() == null) {
//            return null;
//        }
//
//        hwndCache.put(stage, hwnd);
//        return hwnd;
//    }
//
//    private static int[] hexToRgb(String hexColor) {
//        String hex = hexColor.startsWith("#") ? hexColor.substring(1) : hexColor;
//
//        int r = Integer.parseInt(hex.substring(0, 2), 16);
//        int g = Integer.parseInt(hex.substring(2, 4), 16);
//        int b = Integer.parseInt(hex.substring(4, 6), 16);
//
//        return new int[]{r, g, b};
//    }
//
//    private static void applyCaptionColor(WinDef.HWND hwnd, int r, int g, int b) {
//        byte[] colorBytes = createColorBytes(r, g, b);
//        Dwmapi.INSTANCE.DwmSetWindowAttribute(
//                hwnd,
//                DWMWA_CAPTION_COLOR,
//                colorBytes,
//                colorBytes.length
//        );
//    }
//
//    private static void applyBorderColor(WinDef.HWND hwnd, int r, int g, int b) {
//        byte[] colorBytes = createColorBytes(r, g, b);
//        Dwmapi.INSTANCE.DwmSetWindowAttribute(
//                hwnd,
//                DWMWA_BORDER_COLOR,
//                colorBytes,
//                colorBytes.length
//        );
//    }
//
//    private static void applyTextColor(WinDef.HWND hwnd, int r, int g, int b) {
//        byte[] colorBytes = createColorBytes(r, g, b);
//        Dwmapi.INSTANCE.DwmSetWindowAttribute(
//                hwnd,
//                DWMWA_TEXT_COLOR,
//                colorBytes,
//                colorBytes.length
//        );
//    }
//
//    private static byte[] createColorBytes(int r, int g, int b) {
//        int colorValue = (b << 16) | (g << 8) | r;
//
//        return new byte[] {
//                (byte) (colorValue & 0xFF),
//                (byte) ((colorValue >> 8) & 0xFF),
//                (byte) ((colorValue >> 16) & 0xFF),
//                (byte) ((colorValue >> 24) & 0xFF)
//        };
//    }
//}