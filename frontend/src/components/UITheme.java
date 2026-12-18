package components;

import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;
import java.awt.*;

// Provides common application colors, fonts and component styling
public class UITheme {

    public static final Color PRIMARY =
            new Color(79, 70, 229);

    public static final Color SIDEBAR =
            new Color(15, 23, 42);

    public static final Color BACKGROUND =
            new Color(248, 250, 252);

    public static final Color WHITE =
            Color.WHITE;

    public static final Color TEXT =
            new Color(30, 41, 59);

    public static final Color SECONDARY_TEXT =
            new Color(100, 116, 139);

    public static final Color BORDER =
            new Color(226, 232, 240);

    public static final Color SUCCESS =
            new Color(22, 163, 74);

    public static final Color ERROR =
            new Color(220, 38, 38);

    public static final Color WARNING =
            new Color(217, 119, 6);

    public static final String FONT_FAMILY =
            "Segoe UI";

    private UITheme() {
    }

    // Applies the common application theme
    public static void applyTheme() {

        FlatLightLaf.setup();

        UIManager.put(
                "defaultFont",
                new Font(FONT_FAMILY, Font.PLAIN, 14));

        UIManager.put("Component.arc", 12);

        UIManager.put("Button.arc", 12);

        UIManager.put("TextComponent.arc", 12);

        UIManager.put("Component.focusWidth", 1);

        UIManager.put("Component.focusColor", PRIMARY);

        UIManager.put("Panel.background", BACKGROUND);

        UIManager.put("TextField.background", WHITE);

        UIManager.put("PasswordField.background", WHITE);

        UIManager.put("TextArea.background", WHITE);
    }

    // Styles primary action buttons
    public static void stylePrimaryButton(JButton button) {

        styleButton(
                button,
                PRIMARY,
                WHITE,
                new Color(67, 56, 202),
                new Color(55, 48, 163));
    }

    // Styles secondary action buttons
    public static void styleSecondaryButton(JButton button) {

        styleButton(
                button,
                WHITE,
                TEXT,
                new Color(241, 245, 249),
                new Color(226, 232, 240));
    }

    // Styles destructive action buttons
    public static void styleDangerButton(JButton button) {

        styleButton(
                button,
                ERROR,
                WHITE,
                new Color(185, 28, 28),
                new Color(153, 27, 27));
    }

    // Applies reusable button styling
    private static void styleButton(
            JButton button,
            Color background,
            Color foreground,
            Color hoverBackground,
            Color pressedBackground) {

        button.setFont(
                new Font(FONT_FAMILY, Font.BOLD, 14));

        button.setCursor(
                Cursor.getPredefinedCursor(
                        Cursor.HAND_CURSOR));

        button.setMargin(
                new Insets(8, 16, 8, 16));

        button.putClientProperty(
                "JButton.buttonType", "roundRect");

        String style =
                "background: " + toHex(background) + ";"
                + "foreground: " + toHex(foreground) + ";"
                + "focusedBackground: "
                + toHex(background) + ";"
                + "hoverBackground: "
                + toHex(hoverBackground) + ";"
                + "pressedBackground: "
                + toHex(pressedBackground) + ";"
                + "default.background: "
                + toHex(background) + ";"
                + "default.foreground: "
                + toHex(foreground) + ";"
                + "default.hoverBackground: "
                + toHex(hoverBackground) + ";"
                + "default.pressedBackground: "
                + toHex(pressedBackground) + ";";

        button.putClientProperty(
                "FlatLaf.style", style);

        adjustButtonSize(button);
    }

    // Calculates button size according to its content
    public static void adjustButtonSize(JButton button) {

        button.setPreferredSize(null);

        Dimension preferredSize =
                button.getPreferredSize();

        int width = Math.max(
                90, preferredSize.width + 8);

        int height = Math.max(
                38, preferredSize.height);

        button.setPreferredSize(
                new Dimension(width, height));
    }

    // Creates a reusable action button panel
    public static JPanel createButtonPanel(
            JButton... buttons) {

        JPanel panel = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 10, 0));

        panel.setOpaque(false);

        for (JButton button : buttons) {

            adjustButtonSize(button);

            panel.add(button);
        }

        return panel;
    }

    // Converts a Java color into hexadecimal format
    private static String toHex(Color color) {

        return String.format(
                "#%02X%02X%02X",
                color.getRed(),
                color.getGreen(),
                color.getBlue());
    }
}