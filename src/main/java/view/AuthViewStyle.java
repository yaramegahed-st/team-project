package view;

import view.style.FontLoader;
import view.style.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Shared styling for the login and sign-up forms. */
final class AuthViewStyle {
    private AuthViewStyle() {}

    static void style(JPanel panel, JLabel title, JLabel... labels) {
        panel.setBackground(Theme.background());
        panel.setBorder(new EmptyBorder(28, 36, 28, 36));
        title.setFont(FontLoader.loadAdlam(28f));
        title.setForeground(Theme.headingFill());
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        for (JLabel label : labels) {
            label.setFont(FontLoader.loadAdlam(15f));
            label.setForeground(Theme.textColor());
        }
    }

    static void styleField(JTextField field) {
        field.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
        field.setForeground(Theme.textColor());
        field.setCaretColor(Theme.textColor());
        field.setBackground(Theme.containerFill());
        field.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(Theme.promptBorder(), 1, true),
                        new EmptyBorder(8, 10, 8, 10)));
        field.setPreferredSize(new Dimension(220, 38));
    }

    static void styleButton(JButton button, boolean primary) {
        button.setFont(FontLoader.loadAdlam(14f));
        button.setForeground(primary ? Theme.pillText() : Theme.textColor());
        button.setBackground(primary ? Theme.pill() : Theme.containerFill());
        button.setOpaque(true);
        button.setFocusPainted(false);
        button.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(Theme.containerBorder(), 1, true),
                        new EmptyBorder(8, 18, 8, 18)));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    static void refresh(
            JPanel panel,
            JLabel title,
            JLabel error,
            JLabel[] labels,
            JTextField[] fields,
            JButton[] buttons) {
        panel.setBackground(Theme.background());
        title.setForeground(Theme.headingFill());
        for (JLabel label : labels) {
            label.setForeground(Theme.textColor());
        }
        if (error != null) {
            error.setForeground(new Color(190, 65, 65));
        }
        for (JTextField field : fields) {
            field.setForeground(Theme.textColor());
            field.setCaretColor(Theme.textColor());
            field.setBackground(Theme.containerFill());
            field.setBorder(
                    BorderFactory.createCompoundBorder(
                            BorderFactory.createLineBorder(Theme.promptBorder(), 1, true),
                            new EmptyBorder(8, 10, 8, 10)));
        }
        for (JButton button : buttons) {
            boolean primary =
                    button.getText().equalsIgnoreCase("log in")
                            || button.getText().equalsIgnoreCase("sign up");
            styleButton(button, primary);
        }
    }
}
