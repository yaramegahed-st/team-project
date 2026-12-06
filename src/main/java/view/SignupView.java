package view;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import interface_adapter.ViewManagerModel;
import interface_adapter.accounts.AccountsViewModel;
import interface_adapter.signup.SignupController;
import interface_adapter.signup.SignupState;
import interface_adapter.signup.SignupViewModel;
import interface_adapter.signup.SignupViewModelListener;
import view.style.Theme;

/**
 * The View for the Signup Use Case.
 */
public class SignupView extends JPanel implements ActionListener, SignupViewModelListener {

  private static final int FIELD_COLUMNS = 15;
  private static final int FIELD_MAX_WIDTH = 480;
  private static final int FIELD_MAX_HEIGHT = 64;
  private static final int TITLE_BOTTOM_PADDING = 24;
  private static final int BUTTONS_TOP_PADDING = 18;

  private final SignupViewModel signupViewModel;
  private final ViewManagerModel viewManagerModel;
  private final JTextField usernameInputField = new JTextField(FIELD_COLUMNS);
  private final JPasswordField passwordInputField = new JPasswordField(FIELD_COLUMNS);
  private final JPasswordField repeatPasswordInputField = new JPasswordField(FIELD_COLUMNS);
  private SignupController signupController;

  private final JButton signUp;
  private final JButton cancel;
  private final JButton toLogin;

  public SignupView(SignupViewModel signupViewModel, ViewManagerModel viewManagerModel) {
    this.signupViewModel = signupViewModel;
    this.viewManagerModel = viewManagerModel;
    signupViewModel.addListener(this);

    final JLabel title = new JLabel(SignupViewModel.TITLE_LABEL);
    title.setAlignmentX(Component.CENTER_ALIGNMENT);

    final LabelTextPanel usernameInfo =
        new LabelTextPanel(new JLabel(SignupViewModel.USERNAME_LABEL), usernameInputField);
    final LabelTextPanel passwordInfo =
        new LabelTextPanel(new JLabel(SignupViewModel.PASSWORD_LABEL), passwordInputField);
    final LabelTextPanel repeatPasswordInfo =
        new LabelTextPanel(
            new JLabel(SignupViewModel.REPEAT_PASSWORD_LABEL),
            repeatPasswordInputField);

    toLogin = new JButton(SignupViewModel.TO_LOGIN_BUTTON_LABEL);
    signUp = new JButton(SignupViewModel.SIGNUP_BUTTON_LABEL);
    cancel = new JButton(SignupViewModel.CANCEL_BUTTON_LABEL);
    final JPanel buttons = new JPanel();
    buttons.add(toLogin);
    buttons.add(signUp);
    buttons.add(cancel);

    addButtonListeners();
    addInputListeners();

    final JLabel usernameLabel = (JLabel) usernameInfo.getComponent(0);
    final JLabel passwordLabel = (JLabel) passwordInfo.getComponent(0);
    final JLabel repeatPasswordLabel = (JLabel) repeatPasswordInfo.getComponent(0);

    applyStyle(title, usernameLabel, passwordLabel, repeatPasswordLabel);
    for (JPanel info : new JPanel[] {usernameInfo, passwordInfo, repeatPasswordInfo}) {
      info.setOpaque(false);
      info.setMaximumSize(new Dimension(FIELD_MAX_WIDTH, FIELD_MAX_HEIGHT));
    }
    buttons.setOpaque(false);
    buttons.setBorder(BorderFactory.createEmptyBorder(BUTTONS_TOP_PADDING, 0, 0, 0));

    this.setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
    add(Box.createVerticalGlue());
    this.add(title);
    this.add(usernameInfo);
    this.add(passwordInfo);
    this.add(repeatPasswordInfo);
    this.add(buttons);
    add(Box.createVerticalGlue());

    Theme.addListener(
        () ->
            AuthViewStyle.refresh(
                this,
                title,
                null,
                new JLabel[] {usernameLabel, passwordLabel, repeatPasswordLabel},
                new JTextField[] {
                    usernameInputField, passwordInputField, repeatPasswordInputField
                },
                new JButton[] {toLogin, signUp, cancel}));
  }

  private void applyStyle(JLabel title, JLabel usernameLabel,
                          JLabel passwordLabel, JLabel repeatPasswordLabel) {
    AuthViewStyle.style(this, title, usernameLabel, passwordLabel, repeatPasswordLabel);
    AuthViewStyle.styleField(usernameInputField);
    AuthViewStyle.styleField(passwordInputField);
    AuthViewStyle.styleField(repeatPasswordInputField);
    AuthViewStyle.styleButton(signUp, true);
    AuthViewStyle.styleButton(toLogin, false);
    AuthViewStyle.styleButton(cancel, false);
    title.setBorder(BorderFactory.createEmptyBorder(0, 0, TITLE_BOTTOM_PADDING, 0));
  }

  private void addButtonListeners() {
    signUp.addActionListener(evt -> {
      final SignupState currentState = signupViewModel.getState();
      signupController.execute(
          currentState.getUsername(),
          currentState.getPassword(),
          currentState.getRepeatPassword());
    });
    toLogin.addActionListener(evt -> signupController.switchToLoginView());
    cancel.addActionListener(this);
  }

  private void addInputListeners() {
    addFieldListener(
        usernameInputField,
        usernameInputField::getText,
        SignupState::setUsername);
    addFieldListener(
        passwordInputField,
        () -> new String(passwordInputField.getPassword()),
        SignupState::setPassword);
    addFieldListener(
        repeatPasswordInputField,
        () -> new String(repeatPasswordInputField.getPassword()),
        SignupState::setRepeatPassword);
  }

  private void addFieldListener(JTextField field,
                                Supplier<String> valueSupplier,
                                BiConsumer<SignupState, String> setter) {
    field.getDocument().addDocumentListener(new DocumentListener() {
      private void update() {
        final SignupState currentState = signupViewModel.getState();
        setter.accept(currentState, valueSupplier.get());
        signupViewModel.setState(currentState);
      }

      @Override
      public void insertUpdate(DocumentEvent event) {
        update();
      }

      @Override
      public void removeUpdate(DocumentEvent event) {
        update();
      }

      @Override
      public void changedUpdate(DocumentEvent event) {
        update();
      }
    });
  }

  @Override
  public void actionPerformed(ActionEvent evt) {
    // Cancel: go back to the Accounts screen (sliding back, not forward)
    viewManagerModel.navigate(AccountsViewModel.VIEW_NAME, false);
  }

  @Override
  public void stateChanged() {
    if (signupViewModel.getState().getUsernameError() != null) {
      JOptionPane.showMessageDialog(this, signupViewModel.getState().getUsernameError());
    }
  }

  /**
   * Sets the controller used to execute the signup use case.
   *
   * @param controller the signup controller
   */
  public void setSignupController(SignupController controller) {
    this.signupController = controller;
  }
}
