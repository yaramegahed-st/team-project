package view;

import interface_adapter.ViewManagerModel;
import interface_adapter.logout.LogoutController;
import interface_adapter.settings.SettingsViewModel;
import view.components.LabelHoverZoom;
import view.components.OutlinedLabel;
import view.components.PillButton;
import view.components.SettingsGroup;
import view.style.FontLoader;
import view.style.IconLoader;
import view.style.Theme;
import entity.User;

import javax.swing.*;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Supplier;
import java.util.function.Consumer;
import java.util.function.Predicate;

public class ProfilePanel extends JPanel {
    private static final double BASE_W = 651.0;
    private static final double BASE_H = 394.0;
    private final double s;

    private final OutlinedLabel titleFlash;
    private final OutlinedLabel heading;
    private final CredentialGroup credentialGroup;
    private final CardLayout contentLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(contentLayout);
    private final Predicate<String> usernameUpdater;
    private final Consumer<String> passwordUpdater;
    private LogoutController logoutController;

    private int sc(double v) {
        return (int) Math.round(v * s);
    }

    private void styleAndFit(
            OutlinedLabel label, double strokeW, Font f, int shadowX, int shadowY) {
        label.setFont(f);
        label.setStrokeWidth((float) (strokeW * s));
        label.setShadowColor(new Color(0, 20, 40, 150));
        label.setShadowOffset(sc(shadowX), sc(shadowY));
        FontMetrics fm = label.getFontMetrics(f);
        int pad = sc(8);
        label.setSize(fm.stringWidth(label.getText()) + 2 * pad, fm.getHeight() + 2 * pad);
    }

    public ProfilePanel(
            int width,
            ViewManagerModel viewManagerModel,
            Supplier<User> currentUserProvider,
            Predicate<String> usernameUpdater,
            Consumer<String> passwordUpdater) {
        s = width / BASE_W;
        int height = sc(BASE_H);
        this.usernameUpdater = usernameUpdater;
        this.passwordUpdater = passwordUpdater;

        setLayout(null);
        setPreferredSize(new Dimension(width, height));

        // --- Flash title (top-left, back to settings) ---
        titleFlash = new OutlinedLabel("FlashShare");
        Font f1 = FontLoader.loadDamion((float) (26f * s));
        styleAndFit(titleFlash, 0.9, f1, 2, 3);
        titleFlash.setLocation(0, 0);
        LabelHoverZoom.attach(
                titleFlash,
                f1,
                (float) (0.9 * s),
                sc(2),
                sc(3),
                sc(8),
                1.08,
                () -> viewManagerModel.navigate(SettingsViewModel.VIEW_NAME, false));

        // --- Heading (centered) ---
        heading = new OutlinedLabel("PROFILE");
        styleAndFit(heading, 1.2, FontLoader.loadAdlam((float) (36f * s)), 1, 2);
        heading.setLocation((width - heading.getWidth()) / 2, sc(4));

        // --- Pill groups ---
        int groupW = (int) Math.round(width * 0.50);
        int groupH = (int) Math.round(height * 0.135);
        int gap = (int) Math.round(height * 0.035);
        int x = (width - groupW) / 2;
        int y0 = (int) Math.round(height * 0.25);
        Font rowFont = FontLoader.loadAdlam((float) (groupH * 0.26)).deriveFont(Font.BOLD);

        int contentHeight = groupH * 2 + gap;
        JPanel profileContent = new JPanel(null);
        profileContent.setOpaque(false);
        credentialGroup = new CredentialGroup(rowFont, currentUserProvider);
        credentialGroup.setBounds(0, 0, groupW, groupH);
        profileContent.add(credentialGroup);

        SettingsGroup actionsGroup =
                new SettingsGroup("CHANGE USERNAME", "CHANGE PASSWORD", rowFont);
        actionsGroup.setBounds(0, groupH + gap, groupW, groupH);
        actionsGroup.setAction(0, () -> contentLayout.show(contentPanel, "change-username"));
        actionsGroup.setAction(1, () -> contentLayout.show(contentPanel, "change-password"));
        profileContent.add(actionsGroup);

        PillButton signOutButton = new PillButton("SIGN OUT", rowFont, Theme.pill(), (float) s);
        signOutButton.setBounds(0, contentHeight + gap, groupW, groupH);
        signOutButton.addActionListener(
                e -> {
                    if (logoutController == null) {
                        throw new IllegalStateException("Logout has not been configured.");
                    }
                    logoutController.execute();
                });

        contentPanel.setOpaque(false);
        contentPanel.add(profileContent, "profile");
        contentPanel.add(createUsernameForm(groupW, contentHeight, rowFont), "change-username");
        contentPanel.add(createPasswordForm(groupW, contentHeight, rowFont), "change-password");
        profileContent.setBounds(0, 0, groupW, contentHeight + gap + groupH);
        profileContent.add(signOutButton);
        contentPanel.setBounds(x, y0, groupW, contentHeight + gap + groupH);
        add(contentPanel);

        // --- Cards image (bottom-right) ---
        ImageIcon cardsRaw = IconLoader.load("cards2.jpeg");
        int cardsW = (int) Math.round(width * 0.14);
        int cardsH = cardsRaw.getIconHeight() * cardsW / cardsRaw.getIconWidth();
        Image cardsScaled =
                cardsRaw.getImage().getScaledInstance(cardsW, cardsH, Image.SCALE_SMOOTH);
        JLabel cardsLabel = new JLabel(new ImageIcon(cardsScaled));
        cardsLabel.setSize(cardsW, cardsH);
        cardsLabel.setLocation(width - sc(30) - cardsW, height - sc(30) - cardsH);

        add(titleFlash);
        add(heading);
        add(cardsLabel);

        Theme.addListener(this::applyTheme);
        applyTheme();
    }

    public void setLogoutController(LogoutController logoutController) {
        this.logoutController = logoutController;
    }

    private void applyTheme() {
        setBackground(Theme.background());
        titleFlash.setForeground(Theme.flashFill());
        titleFlash.setStrokeColor(Theme.flashStroke());
        heading.setForeground(Theme.headingFill());
        heading.setStrokeColor(Theme.headingStroke());
        credentialGroup.applyTheme();
        applyFormTheme(contentPanel);
        contentPanel.revalidate();
        repaint();
    }

    private final class CredentialGroup extends JComponent {
        private static final String MASK = "**********";

        private final Supplier<User> currentUserProvider;
        private final JLabel usernameValue = new JLabel();
        private final JLabel passwordValue = new JLabel();
        private final JButton revealButton = new JButton(new EyeIcon(sc(20)));
        private String password = "";

        private CredentialGroup(Font font, Supplier<User> currentUserProvider) {
            this.currentUserProvider = currentUserProvider;
            setLayout(null);
            setOpaque(false);

            usernameValue.setFont(font);
            passwordValue.setFont(font);
            usernameValue.setVerticalAlignment(SwingConstants.CENTER);
            passwordValue.setVerticalAlignment(SwingConstants.CENTER);
            add(usernameValue);
            add(passwordValue);

            revealButton.setBorderPainted(false);
            revealButton.setContentAreaFilled(false);
            revealButton.setFocusPainted(false);
            revealButton.setOpaque(false);
            revealButton.setToolTipText("Hold to reveal password");
            revealButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            revealButton.getModel().addChangeListener(e -> updatePasswordDisplay());
            revealButton.addFocusListener(
                    new FocusAdapter() {
                        @Override
                        public void focusLost(FocusEvent e) {
                            revealButton.getModel().setArmed(false);
                            revealButton.getModel().setPressed(false);
                        }
                    });
            add(revealButton);
            refreshAccount();
        }

        @Override
        public void addNotify() {
            super.addNotify();
            refreshAccount();
        }

        @Override
        public void removeNotify() {
            revealButton.getModel().setArmed(false);
            revealButton.getModel().setPressed(false);
            super.removeNotify();
        }

        @Override
        public void doLayout() {
            int rowHeight = getHeight() / 2;
            int inset = (int) (getHeight() * 0.30);
            int buttonSize = Math.min(sc(30), rowHeight);
            int buttonX = getWidth() - inset - buttonSize;

            usernameValue.setBounds(inset, 0, Math.max(0, getWidth() - inset * 2), rowHeight);
            passwordValue.setBounds(inset, rowHeight, Math.max(0, buttonX - inset), rowHeight);
            revealButton.setBounds(
                    buttonX, rowHeight + (rowHeight - buttonSize) / 2, buttonSize, buttonSize);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int width = getWidth();
            int height = getHeight();
            Shape pill =
                    new java.awt.geom.RoundRectangle2D.Float(0, 0, width, height, height, height);
            Color text = Theme.pillText();

            g2.setColor(Theme.pill());
            g2.fill(pill);
            int inset = (int) (height * 0.30);
            g2.setColor(new Color(text.getRed(), text.getGreen(), text.getBlue(), 130));
            g2.drawLine(inset, height / 2, width - inset, height / 2);
            g2.dispose();
        }

        private void refreshAccount() {
            User currentUser = currentUserProvider.get();
            usernameValue.setText(
                    "USERNAME: " + (currentUser == null ? "" : currentUser.getUsername()));
            password = currentUser == null ? "" : currentUser.getPassword();
            updatePasswordDisplay();
        }

        private void updatePasswordDisplay() {
            passwordValue.setText(
                    "PASSWORD: " + (revealButton.getModel().isPressed() ? password : MASK));
        }

        private void applyTheme() {
            Color text = Theme.pillText();
            usernameValue.setForeground(text);
            passwordValue.setForeground(text);
            repaint();
        }
    }

    private JPanel createUsernameForm(int width, int height, Font font) {
        JTextField usernameField = new JTextField();
        JPanel form = createFormPanel(width, height, font, "Change Username");
        addFieldRow(form, "New username", usernameField, 1);
        addFormButtons(
                form,
                2,
                () -> {
                    String username = usernameField.getText().trim();
                    if (username.isEmpty()) {
                        showFormError("Please enter a new username.");
                        return;
                    }
                    if (!usernameUpdater.test(username)) {
                        showFormError("That username is already in use.");
                        return;
                    }
                    usernameField.setText("");
                    credentialGroup.refreshAccount();
                    contentLayout.show(contentPanel, "profile");
                },
                () -> {
                    usernameField.setText("");
                    contentLayout.show(contentPanel, "profile");
                });
        return form;
    }

    private JPanel createPasswordForm(int width, int height, Font font) {
        JPasswordField newPasswordField = new JPasswordField();
        JPasswordField confirmPasswordField = new JPasswordField();
        JPanel form = createFormPanel(width, height, font, "Change Password");
        addFieldRow(form, "New password", newPasswordField, 1);
        addFieldRow(form, "Confirm new password", confirmPasswordField, 2);
        addFormButtons(
                form,
                3,
                () -> {
                    String newPassword = new String(newPasswordField.getPassword());
                    String confirmedPassword = new String(confirmPasswordField.getPassword());
                    if (newPassword.isEmpty()) {
                        showFormError("Please enter a new password.");
                        return;
                    }
                    if (!newPassword.equals(confirmedPassword)) {
                        showFormError("The passwords do not match.");
                        return;
                    }
                    passwordUpdater.accept(newPassword);
                    newPasswordField.setText("");
                    confirmPasswordField.setText("");
                    credentialGroup.refreshAccount();
                    contentLayout.show(contentPanel, "profile");
                },
                () -> {
                    newPasswordField.setText("");
                    confirmPasswordField.setText("");
                    contentLayout.show(contentPanel, "profile");
                });
        return form;
    }

    private JPanel createFormPanel(int width, int height, Font font, String title) {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Theme.pill());
        form.setBorder(BorderFactory.createEmptyBorder(sc(8), sc(12), sc(8), sc(12)));
        form.setBounds(0, 0, width, height);

        JLabel heading = new JLabel(title, SwingConstants.CENTER);
        heading.setFont(font);
        heading.setForeground(Theme.pillText());
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 2;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.insets = new Insets(sc(2), 0, sc(5), 0);
        form.add(heading, c);
        return form;
    }

    private void addFieldRow(JPanel form, String labelText, JComponent field, int row) {
        JLabel label = new JLabel(labelText);
        label.setForeground(Theme.pillText());
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.gridx = 0;
        c.anchor = GridBagConstraints.LINE_START;
        c.insets = new Insets(sc(3), 0, sc(3), sc(8));
        form.add(label, c);

        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.insets = new Insets(sc(3), 0, sc(3), 0);
        field.setFont(label.getFont().deriveFont(Font.PLAIN));
        form.add(field, c);
    }

    private void addFormButtons(JPanel form, int row, Runnable confirm, Runnable cancel) {
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, sc(10), 0));
        buttons.setOpaque(false);
        JButton confirmButton = new JButton("Confirm");
        JButton cancelButton = new JButton("Cancel");
        confirmButton.addActionListener(e -> confirm.run());
        cancelButton.addActionListener(e -> cancel.run());
        buttons.add(confirmButton);
        buttons.add(cancelButton);

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = row;
        c.gridwidth = 2;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(sc(5), 0, 0, 0);
        form.add(buttons, c);
    }

    private void showFormError(String message) {
        JOptionPane.showMessageDialog(this, message, "Profile update", JOptionPane.WARNING_MESSAGE);
    }

    private void applyFormTheme(Container container) {
        for (Component component : container.getComponents()) {
            if (component instanceof JPanel && component != contentPanel) {
                JPanel panel = (JPanel) component;
                if (panel.getLayout() instanceof GridBagLayout) {
                    panel.setBackground(Theme.pill());
                }
            }
            if (component instanceof JLabel) {
                component.setForeground(Theme.pillText());
            }
            if (component instanceof Container) {
                applyFormTheme((Container) component);
            }
        }
    }

    private static final class EyeIcon implements Icon {
        private final int size;

        private EyeIcon(int size) {
            this.size = size;
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }

        @Override
        public void paintIcon(Component component, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Theme.pillText());
            g2.setStroke(
                    new BasicStroke(
                            Math.max(1f, size / 12f),
                            BasicStroke.CAP_ROUND,
                            BasicStroke.JOIN_ROUND));

            int inset = Math.max(2, size / 8);
            int middleY = y + size / 2;
            Path2D eye = new Path2D.Float();
            eye.moveTo(x + inset, middleY);
            eye.quadTo(x + size / 2.0, y + inset, x + size - inset, middleY);
            eye.quadTo(x + size / 2.0, y + size - inset, x + inset, middleY);
            g2.draw(eye);

            int pupilSize = Math.max(3, size / 4);
            g2.drawOval(
                    x + (size - pupilSize) / 2, y + (size - pupilSize) / 2, pupilSize, pupilSize);
            g2.dispose();
        }
    }
}
