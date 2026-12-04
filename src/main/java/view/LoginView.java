package view;

import interface_adapter.ViewManagerModel;
import interface_adapter.accounts.AccountsViewModel;
import interface_adapter.login.LoginController;
import interface_adapter.login.LoginState;
import interface_adapter.login.LoginViewModel;

import interface_adapter.login.LoginViewModelListener;
import view.style.Theme;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/** The View for when the user is logging into the program. */
public class LoginView extends JPanel implements ActionListener, LoginViewModelListener {

    private final LoginViewModel loginViewModel;
    private final ViewManagerModel viewManagerModel;

    private final JTextField usernameInputField = new JTextField(15);
    private final JLabel loginErrorField = new JLabel();

    private final JPasswordField passwordInputField = new JPasswordField(15);

    private final JButton logIn;
    private final JButton cancel;
    private LoginController loginController = null;

    public LoginView(LoginViewModel loginViewModel, ViewManagerModel viewManagerModel) {

        this.loginViewModel = loginViewModel;
        this.viewManagerModel = viewManagerModel;
        this.loginViewModel.addListener(this);

        final JLabel title = new JLabel("Log In");
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        final LabelTextPanel usernameInfo =
                new LabelTextPanel(new JLabel("Username"), usernameInputField);
        final LabelTextPanel passwordInfo =
                new LabelTextPanel(new JLabel("Password"), passwordInputField);

        final JPanel buttons = new JPanel();
        logIn = new JButton("log in");
        buttons.add(logIn);
        cancel = new JButton("cancel");
        buttons.add(cancel);

        logIn.addActionListener(
                new ActionListener() {
                    public void actionPerformed(ActionEvent evt) {
                        if (evt.getSource().equals(logIn)) {
                            final LoginState currentState = loginViewModel.getState();

                            loginController.execute(
                                    currentState.getUsername(), currentState.getPassword());
                        }
                    }
                });

        cancel.addActionListener(this);

        usernameInputField
                .getDocument()
                .addDocumentListener(
                        new DocumentListener() {

                            private void documentListenerHelper() {
                                final LoginState currentState = loginViewModel.getState();
                                currentState.setUsername(usernameInputField.getText());
                                loginViewModel.setState(currentState);
                            }

                            @Override
                            public void insertUpdate(DocumentEvent e) {
                                documentListenerHelper();
                            }

                            @Override
                            public void removeUpdate(DocumentEvent e) {
                                documentListenerHelper();
                            }

                            @Override
                            public void changedUpdate(DocumentEvent e) {
                                documentListenerHelper();
                            }
                        });

        this.setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        JLabel usernameLabel = (JLabel) usernameInfo.getComponent(0);
        JLabel passwordLabel = (JLabel) passwordInfo.getComponent(0);
        usernameInfo.setOpaque(false);
        passwordInfo.setOpaque(false);
        AuthViewStyle.style(this, title, usernameLabel, passwordLabel);
        AuthViewStyle.styleField(usernameInputField);
        AuthViewStyle.styleField(passwordInputField);
        AuthViewStyle.styleButton(logIn, true);
        AuthViewStyle.styleButton(cancel, false);
        loginErrorField.setAlignmentX(Component.CENTER_ALIGNMENT);
        loginErrorField.setForeground(new Color(190, 65, 65));
        title.setBorder(BorderFactory.createEmptyBorder(0, 0, 24, 0));
        usernameInfo.setMaximumSize(new Dimension(340, 58));
        passwordInfo.setMaximumSize(new Dimension(340, 58));
        buttons.setOpaque(false);
        buttons.setBorder(BorderFactory.createEmptyBorder(18, 0, 0, 0));
        add(Box.createVerticalGlue());

        passwordInputField
                .getDocument()
                .addDocumentListener(
                        new DocumentListener() {

                            private void documentListenerHelper() {
                                final LoginState currentState = loginViewModel.getState();
                                currentState.setPassword(
                                        new String(passwordInputField.getPassword()));
                                loginViewModel.setState(currentState);
                            }

                            @Override
                            public void insertUpdate(DocumentEvent e) {
                                documentListenerHelper();
                            }

                            @Override
                            public void removeUpdate(DocumentEvent e) {
                                documentListenerHelper();
                            }

                            @Override
                            public void changedUpdate(DocumentEvent e) {
                                documentListenerHelper();
                            }
                        });

        this.add(title);
        this.add(usernameInfo);
        this.add(loginErrorField);
        this.add(passwordInfo);
        this.add(buttons);
        add(Box.createVerticalGlue());
        Theme.addListener(
                () ->
                        AuthViewStyle.refresh(
                                this,
                                title,
                                loginErrorField,
                                new JLabel[] {usernameLabel, passwordLabel},
                                new JTextField[] {usernameInputField, passwordInputField},
                                new JButton[] {logIn, cancel}));
    }

    /**
     * React to a button click that results in evt.
     *
     * @param evt the ActionEvent to react to
     */
    public void actionPerformed(ActionEvent evt) {
        if (evt.getSource().equals(cancel)) {
            // Cancel: go back to the Accounts screen (sliding back, not forward)
            viewManagerModel.navigate(AccountsViewModel.VIEW_NAME, false);
        }
    }

    @Override
    public void stateChanged() {
        setFields(loginViewModel.getState());
        loginErrorField.setText(loginViewModel.getState().getLoginError());
    }

    private void setFields(LoginState state) {
        usernameInputField.setText(state.getUsername());
        passwordInputField.setText(state.getPassword());
    }

    public void setLoginController(LoginController loginController) {
        this.loginController = loginController;
    }
}
