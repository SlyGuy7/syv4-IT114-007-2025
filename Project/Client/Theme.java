package Project.Client;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.border.Border;

import Project.Common.LoggerUtil;

/**
 * Look and feel for the client: FlatLaf (dark by default) with a violet accent, plus small
 * helpers so views share typography and spacing.
 *
 * <p>
 * FlatLaf is loaded by reflection and styled through client properties, so the client still
 * compiles and runs (with the system look and feel) when FlatLaf isn't on the classpath, e.g.
 * with the course's plain {@code build.sh}/{@code run.sh} scripts.
 * </p>
 */
public final class Theme {
    public static final Color ACCENT = new Color(0x8B5CF6);
    public static final Color SUCCESS = new Color(0x22C55E);
    public static final Color WARNING = new Color(0xF59E0B);
    public static final Color DANGER = new Color(0xEF4444);
    public static final Color INFO = new Color(0x38BDF8);

    private static boolean dark = true;
    private static boolean flatLaf = false;

    private Theme() {
    }

    /** Installs the look and feel. Call once, before creating any Swing components. */
    public static void install() {
        System.setProperty("flatlaf.menuBarEmbedded", "false");
        try {
            Class<?> flat = Class.forName("com.formdev.flatlaf.FlatLaf");
            flat.getMethod("setGlobalExtraDefaults", Map.class).invoke(null,
                    Map.of("@accentColor", "#8B5CF6"));
            apply(dark);
            flatLaf = true;
        } catch (ReflectiveOperationException | LinkageError e) {
            LoggerUtil.INSTANCE.info("FlatLaf not available, using the system look and feel");
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // default Metal look and feel is fine
            }
        }
        UIManager.put("Button.arc", 12);
        UIManager.put("Component.arc", 10);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new java.awt.Insets(2, 2, 2, 2));
        UIManager.put("SplitPaneDivider.style", "plain");
        UIManager.put("TitlePane.unifiedBackground", true);
    }

    public static boolean isDark() {
        return dark;
    }

    /** Switches between dark and light mode and repaints every open window. */
    public static void toggleDarkMode() {
        if (!flatLaf) {
            return;
        }
        dark = !dark;
        try {
            apply(dark);
            Class.forName("com.formdev.flatlaf.FlatLaf").getMethod("updateUI").invoke(null);
        } catch (ReflectiveOperationException e) {
            LoggerUtil.INSTANCE.warning("Couldn't switch theme: " + e.getMessage());
        }
    }

    private static void apply(boolean darkMode) throws ReflectiveOperationException {
        String laf = darkMode ? "com.formdev.flatlaf.themes.FlatMacDarkLaf" : "com.formdev.flatlaf.themes.FlatMacLightLaf";
        Class.forName(laf).getMethod("setup").invoke(null);
    }

    // ------------------------------------------------------------------ colours

    public static Color muted() {
        Color c = UIManager.getColor("Label.disabledForeground");
        return c != null ? c : Color.GRAY;
    }

    /** Slightly raised surface used for cards. */
    public static Color surface() {
        Color bg = UIManager.getColor("Panel.background");
        if (bg == null) {
            bg = Color.DARK_GRAY;
        }
        return dark ? blend(bg, Color.WHITE, 0.05f) : blend(bg, Color.WHITE, 0.6f);
    }

    public static Color blend(Color a, Color b, float amount) {
        float inv = 1 - amount;
        return new Color(Math.round(a.getRed() * inv + b.getRed() * amount),
                Math.round(a.getGreen() * inv + b.getGreen() * amount),
                Math.round(a.getBlue() * inv + b.getBlue() * amount));
    }

    public static Color withAlpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha);
    }

    // ------------------------------------------------------------------ building blocks

    public static JLabel title(String text, float size) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD, size));
        return label;
    }

    public static JLabel mutedLabel(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(muted());
        return label;
    }

    /** Uppercase section heading, e.g. "PLAYERS". */
    public static JLabel sectionLabel(String text) {
        JLabel label = new JLabel(text.toUpperCase());
        label.setFont(label.getFont().deriveFont(Font.BOLD, 11f));
        label.setForeground(muted());
        return label;
    }

    /** Rounded card with padding. */
    public static JPanel card(JPanel panel, int padding) {
        panel.putClientProperty("FlatLaf.style", "arc: 18");
        panel.setBackground(surface());
        panel.setBorder(padding(padding));
        return panel;
    }

    public static Border padding(int all) {
        return BorderFactory.createEmptyBorder(all, all, all, all);
    }

    /** Style for accent-coloured call-to-action buttons (FlatLaf style syntax). */
    public static final String PRIMARY_STYLE = "background: #7C3AED; foreground: #FFFFFF; "
            + "hoverBackground: #8B5CF6; pressedBackground: #6D28D9; focusedBackground: #7C3AED; "
            + "borderWidth: 0; focusWidth: 0; innerFocusWidth: 0; font: bold +1; margin: 8,18,8,18";

    public static JButton primaryButton(String text) {
        JButton button = new JButton(text);
        button.putClientProperty("FlatLaf.style", PRIMARY_STYLE);
        return button;
    }

    public static JButton subtleButton(String text) {
        JButton button = new JButton(text);
        button.putClientProperty("JButton.buttonType", "borderless");
        return button;
    }

    public static void placeholder(JComponent field, String text) {
        field.putClientProperty("JTextField.placeholderText", text);
    }

    /** Small pill-shaped status label. */
    public static JLabel chip(String text, Color color) {
        JLabel chip = new JLabel(text);
        chip.setOpaque(true);
        chip.setForeground(color);
        chip.setBackground(withAlpha(color, 38));
        chip.setFont(chip.getFont().deriveFont(Font.BOLD, 11f));
        chip.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
        chip.putClientProperty("FlatLaf.style", "arc: 999");
        return chip;
    }

    public static void fixedWidth(JComponent c, int width) {
        Dimension d = c.getPreferredSize();
        c.setPreferredSize(new Dimension(width, d.height));
        c.setMaximumSize(new Dimension(width, Integer.MAX_VALUE));
    }

    // ------------------------------------------------------------------ emoji

    private static final String[] EMOJI_FONTS = { "Segoe UI Emoji", "Apple Color Emoji", "Noto Emoji",
            "Noto Color Emoji", "Segoe UI Symbol", "Symbola", "Dialog" };
    private static Set<String> installedFonts;

    /** A font that can draw {@code text} (e.g. the move emoji), or null if none can. */
    public static Font emojiFont(String text, float size) {
        if (installedFonts == null) {
            installedFonts = new HashSet<>(Arrays.asList(
                    GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        }
        for (String name : EMOJI_FONTS) {
            if (!installedFonts.contains(name) && !name.equals("Dialog")) {
                continue;
            }
            Font font = new Font(name, Font.PLAIN, Math.round(size));
            if (font.canDisplayUpTo(text) == -1) {
                return font;
            }
        }
        return null;
    }

    /** Runs on the Swing thread (immediately if already there). */
    public static void onUi(Runnable r) {
        if (SwingUtilities.isEventDispatchThread()) {
            r.run();
        } else {
            SwingUtilities.invokeLater(r);
        }
    }

    /** Repaints a component tree after a theme switch. */
    public static void refresh(Component c) {
        SwingUtilities.updateComponentTreeUI(c);
    }
}
