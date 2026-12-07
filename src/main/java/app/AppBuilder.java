package app;

import data_access.FileUserDataAccessObject;
import data_access.AskAssistantDataAccessObject;
import data_access.CsvDeckFileWriter;
import data_access.FileDeckRepository;
import data_access.GeminiAssistantGateway;
import data_access.TimedAssistantGateway;
import data_access.CsvDeckFileReader;

import entity.Card;
import entity.Deck;
import entity.Folder;
import entity.UserFactory;
import entity.User;

import interface_adapter.ViewManagerModel;
import interface_adapter.about.AboutViewModel;
import interface_adapter.accounts.AccountsViewModel;
import interface_adapter.add_deck.AddDeckViewModel;
import interface_adapter.add_deck.AddDeckPresenter;
import interface_adapter.add_deck.AddDeckController;
import interface_adapter.ask_assistant.AskAssistantController;
import interface_adapter.ask_assistant.AskAssistantPresenter;
import interface_adapter.ask_assistant.AskAssistantViewModel;
import interface_adapter.chatbot.ChatbotViewModel;
import interface_adapter.delete_card.DeleteCardController;
import interface_adapter.delete_card.DeleteCardPresenter;
import interface_adapter.delete_card.DeleteCardViewModel;
import interface_adapter.edit_card.EditCardController;
import interface_adapter.export_deck.ExportDeckController;
import interface_adapter.export_deck.ExportDeckPresenter;
import interface_adapter.export_deck.ExportDeckViewModel;
import interface_adapter.import_deck.ImportDeckController;
import interface_adapter.import_deck.ImportDeckPresenter;
import interface_adapter.import_deck.ImportDeckViewModel;
import interface_adapter.edit_card.EditCardPresenter;
import interface_adapter.edit_card.EditCardViewModel;
import interface_adapter.edit_deck.EditDeckViewModel;
import interface_adapter.edit_deck.EditDeckPresenter;
import interface_adapter.edit_deck.EditDeckController;
import interface_adapter.free_access_decks.FreeAccessViewModel;
import interface_adapter.home.HomeViewModel;
import interface_adapter.loading.LoadingViewModel;
import interface_adapter.logged_in.ChangePasswordController;
import interface_adapter.logged_in.ChangePasswordPresenter;
import interface_adapter.logged_in.LoggedInViewModel;
import interface_adapter.logged_in.LoggedInViewModelListener;
import interface_adapter.login.LoginController;
import interface_adapter.login.LoginPresenter;
import interface_adapter.login.LoginViewModel;
import interface_adapter.logout.LogoutController;
import interface_adapter.logout.LogoutPresenter;
import interface_adapter.manage_permissions.ManagePermissionsController;
import interface_adapter.manage_permissions.ManagePermissionsPresenter;
import interface_adapter.manage_permissions.ManagePermissionsViewModel;
import interface_adapter.new_deck.NewDeckViewModel;
import interface_adapter.profile.ProfileViewModel;
import interface_adapter.settings.SettingsViewModel;
import interface_adapter.signup.SignupController;
import interface_adapter.signup.SignupPresenter;
import interface_adapter.signup.SignupViewModel;
import interface_adapter.delete_account.DeleteAccountController;
import interface_adapter.delete_account.DeleteAccountViewModel;
import interface_adapter.delete_account.DeleteAccountPresenter;
import interface_adapter.study.StudyViewModel;
import interface_adapter.join_deck.JoinDeckController;
import interface_adapter.join_deck.JoinDeckPresenter;
import interface_adapter.join_deck.JoinDeckViewModel;
import interface_adapter.add_card.AddCardController;
import interface_adapter.add_card.AddCardPresenter;
import interface_adapter.add_card.AddCardViewModel;

import use_case.ask_assistant.AskAssistantDataAccessInterface;
import use_case.ask_assistant.AskAssistantInputBoundary;
import use_case.ask_assistant.AskAssistantInteractor;
import use_case.change_password.ChangePasswordInputBoundary;
import use_case.change_password.ChangePasswordInteractor;
import use_case.change_password.ChangePasswordOutputBoundary;
import use_case.delete_card.DeleteCardInputBoundary;
import use_case.delete_card.DeleteCardInteractor;
import use_case.edit_card.EditCardInputBoundary;
import use_case.export_deck.ExportDeckInputBoundary;
import use_case.export_deck.ExportDeckInteractor;
import use_case.import_deck.ImportDeckInputBoundary;
import use_case.import_deck.ImportDeckInteractor;
import use_case.edit_card.EditCardInteractor;
import use_case.login.LoginInputBoundary;
import use_case.login.LoginInteractor;
import use_case.login.LoginOutputBoundary;
import use_case.logout.LogoutInputBoundary;
import use_case.logout.LogoutInteractor;
import use_case.logout.LogoutOutputBoundary;
import use_case.manage_permissions.ManagePermissionsInputBoundary;
import use_case.manage_permissions.ManagePermissionsInteractor;
import use_case.signup.SignupInputBoundary;
import use_case.signup.SignupInteractor;
import use_case.signup.SignupOutputBoundary;
import use_case.delete_account.DeleteAccountInteractor;
import use_case.delete_account.DeleteAccountOutputBoundary;
import use_case.delete_account.DeleteAccountInputBoundary;
import use_case.add_deck.AddDeckInputBoundary;
import use_case.add_deck.AddDeckInteractor;
import use_case.add_deck.AddDeckOutputBoundary;
import use_case.edit_deck.EditDeckInputBoundary;
import use_case.edit_deck.EditDeckInteractor;
import use_case.edit_deck.EditDeckOutputBoundary;
import use_case.join_deck.JoinDeckInputBoundary;
import use_case.join_deck.JoinDeckInteractor;
import use_case.add_card.AddCardInputBoundary;
import use_case.add_card.AddCardInteractor;

import view.*;
import view.components.CardSummary;
import view.components.DeckDialogs;
import view.components.TileButton;

import javax.swing.*;
import java.awt.*;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class AppBuilder {
  private static final int W = 1000;
  private static final int H = 605;

  private final JPanel container =
      new JPanel(null); // null layout: SlidingViewManager positions the views
  final UserFactory userFactory = new UserFactory();
  final ViewManagerModel viewManagerModel = new ViewManagerModel();
  final SlidingViewManager viewManager =
      new SlidingViewManager(container, viewManagerModel, W, H);
  final NewDeckViewModel newDeckViewModel = new NewDeckViewModel();

  // set which data access implementation to use, can be any
  // of the classes from the data_access package

  // DAO version using local file storage
  final FileUserDataAccessObject userDataAccessObject =
      new FileUserDataAccessObject("users.csv", userFactory);

  private SignupView signupView;
  private SignupViewModel signupViewModel;
  private ProfilePanel profilePanel;
  private LoginView loginView;
  private LoginViewModel loginViewModel;
  private LoggedInView loggedInView;
  private LoggedInViewModel loggedInViewModel;
  private AccountsView accountsView;
  private AddDeckView addDeckView;
  private AddDeckViewModel addDeckViewModel;
  private EditDeckView editDeckView;
  private EditDeckViewModel editDeckViewModel;
  private EditCardView editCardView;
  private DeckPanel deckPanel;
  private EditDeckController editDeckController;
  private boolean deckRenameWired = false;
  private EditCardViewModel editCardViewModel;

  private LoadingPanel loadingPanel;
  private MainPanel mainPanel;
  private FreeAccessDecksPanel freeAccessPanel;
  private NewDeckPanel newDeckPanel;
  private ChatbotPanel chatbotPanel;
  private StudyPanel studyPanel;
  private TemporaryWiring temporaryWiring;
  private DeckDialogs.NewDeck
      pendingNewDeck; // the Create dialog's answers, until the deck is saved

  private final FileDeckRepository deckRepository = new FileDeckRepository("decks.json");

  public AppBuilder() {
    container.setPreferredSize(new Dimension(W, H));
    container.setBackground(Color.decode("#004369"));
  }

  // ----- existing views -----
  public AppBuilder addAccountsView() {
    accountsView = new AccountsView(viewManagerModel);
    viewManager.register(AccountsViewModel.VIEW_NAME, accountsView);
    return this;
  }

  public AppBuilder addSignupView() {
    signupViewModel = new SignupViewModel();
    signupView = new SignupView(signupViewModel, viewManagerModel);
    viewManager.register(SignupViewModel.VIEW_NAME, signupView);
    return this;
  }

  public AppBuilder addLoginView() {
    loginViewModel = new LoginViewModel();
    loginView = new LoginView(loginViewModel, viewManagerModel);
    viewManager.register(LoginViewModel.VIEW_NAME, loginView);
    return this;
  }

  public AppBuilder addLoggedInView() {
    loggedInViewModel = new LoggedInViewModel();
    loggedInView = new LoggedInView(loggedInViewModel, viewManagerModel);
    viewManager.register(LoggedInViewModel.VIEW_NAME, loggedInView);
    return this;
  }

  // ----- new views (the FlashShare screens) -----
  public AppBuilder addLoadingView() {
    loadingPanel = new LoadingPanel(W);
    viewManager.register(LoadingViewModel.VIEW_NAME, loadingPanel);
    return this;
  }

  /**
   * MainPanel is the home screen: it replaces the old HomeView.
   */
  public AppBuilder addHomeView() {
    mainPanel = new MainPanel(W, viewManagerModel, newDeckViewModel);
    viewManager.register(HomeViewModel.VIEW_NAME, mainPanel);
    return this;
  }

  public AppBuilder addSettingsView() {
    viewManager.register(SettingsViewModel.VIEW_NAME, new SettingsPanel(W, viewManagerModel));
    return this;
  }

  public AppBuilder addProfileView() {
    profilePanel =
        new ProfilePanel(
            W,
            viewManagerModel,
            () -> {
              String username = userDataAccessObject.getCurrentUsername();
              return username == null ? null : userDataAccessObject.get(username);
            },
            username -> {
              String currentUsername = userDataAccessObject.getCurrentUsername();
              if (currentUsername == null) {
                return false;
              }
              User currentUser = userDataAccessObject.get(currentUsername);
              return currentUser != null
                  && userDataAccessObject.changeUsername(
                  currentUsername,
                  userFactory.create(
                      username, currentUser.getPassword()));
            },
            password -> {
              String currentUsername = userDataAccessObject.getCurrentUsername();
              if (currentUsername == null) {
                throw new IllegalStateException("No user is currently logged in.");
              }
              User currentUser = userDataAccessObject.get(currentUsername);
              if (currentUser == null) {
                throw new IllegalStateException(
                    "The current user account could not be found.");
              }
              userDataAccessObject.changePassword(
                  userFactory.create(currentUsername, password));
            });
    viewManager.register(ProfileViewModel.VIEW_NAME, profilePanel);
    return this;
  }

  public AppBuilder addAboutView() {
    viewManager.register(AboutViewModel.VIEW_NAME, new AboutPanel(W, viewManagerModel));
    return this;
  }

  public AppBuilder addChatbotView() {
    chatbotPanel = new ChatbotPanel(W, viewManagerModel);
    viewManager.register(ChatbotViewModel.VIEW_NAME, chatbotPanel);
    return this;
  }

  /**
   * Connects the chat screen to Gemini: the Ask Assistant use case. Call addChatbotView() first.
   */
  public AppBuilder addAskAssistantUseCase() {
    if (chatbotPanel == null) {
      throw new IllegalStateException(
          "Call addChatbotView() before addAskAssistantUseCase().");
    }

    final AskAssistantViewModel viewModel = new AskAssistantViewModel();
    final AskAssistantPresenter presenter = new AskAssistantPresenter(viewModel);
    final AskAssistantDataAccessInterface dataAccess =
        new TimedAssistantGateway(
            new AskAssistantDataAccessObject(new GeminiAssistantGateway(), deckRepository));
    final AskAssistantInputBoundary interactor =
        new AskAssistantInteractor(dataAccess, presenter);
    final AskAssistantController controller =
        new AskAssistantController(interactor, userDataAccessObject::getCurrentUsername);

    chatbotPanel.setAssistant(controller, viewModel);
    return this;
  }

  public AppBuilder addFreeAccessView() {
    freeAccessPanel = new FreeAccessDecksPanel(W, viewManagerModel);
    viewManager.register(FreeAccessViewModel.VIEW_NAME, freeAccessPanel);
    return this;
  }

  public AppBuilder addNewDeckView() {
    newDeckPanel = new NewDeckPanel(W, viewManagerModel, newDeckViewModel);
    viewManager.register(NewDeckViewModel.VIEW_NAME, newDeckPanel);
    return this;
  }

  public AppBuilder addStudyView() {
    studyPanel = new StudyPanel(W, viewManagerModel);
    viewManager.register(StudyViewModel.VIEW_NAME, studyPanel);
    return this;
  }

  public AppBuilder addAddDeckView() {
    addDeckViewModel = new AddDeckViewModel();
    addDeckView = new AddDeckView(addDeckViewModel);

    viewManager.register(AddDeckViewModel.VIEW_NAME, addDeckView);
    return this;
  }

  public AppBuilder addEditCardFeature() {
    editCardViewModel = new EditCardViewModel();

    EditCardPresenter presenter = new EditCardPresenter(editCardViewModel);

    EditCardInputBoundary interactor =
        new EditCardInteractor(deckRepository, presenter);

    EditCardController controller =
        new EditCardController(interactor, userDataAccessObject::getCurrentUsername);

    editCardView = new EditCardView(W, viewManagerModel, controller, editCardViewModel);

    viewManager.register(EditCardViewModel.VIEW_NAME, editCardView);

    // the panel shown when a deck is opened: its cards as previews, then Edit cards
    deckPanel = new DeckPanel(W, viewManagerModel);
    viewManager.register(DeckPanel.VIEW_NAME, deckPanel);
    deckPanel.setOnEditCards(this::editCards);
    freeAccessPanel.setOnDeckOpened(this::openDeck);
    editCardView.setOnBack(this::backToDeckPanel);

    return this;
  }

  /**
   * TEMPORARY: connects features that are not use cases yet. Remove as each one becomes a use
   * case.
   */
  public AppBuilder addTemporaryWiring() {
    temporaryWiring =
        new TemporaryWiring(
            W,
            viewManagerModel,
            viewManager,
            newDeckViewModel,
            mainPanel,
            freeAccessPanel,
            newDeckPanel,
            chatbotPanel,
            studyPanel);
    temporaryWiring.install();
    temporaryWiring.setCardLookup(
        deckId -> deckRepository.findDeck(deckId).map(this::summariesOf).orElse(List.of()));

    // new folders are saved as soon as they are created
    temporaryWiring.setFolderCreator(
        name ->
            deckRepository
                .createFolder(userDataAccessObject.getCurrentUsername(), name)
                .getId());

    // deleting a tile deletes the saved deck / folder too (only its owner may)
    temporaryWiring.setDeckDeleter(
        deckId -> {
          deckRepository.deleteDeck(deckId, userDataAccessObject.getCurrentUsername());
          refreshExplorePanel();
        });
    temporaryWiring.setFolderDeleter(
        folderId -> {
          deckRepository.deleteFolder(
              folderId, userDataAccessObject.getCurrentUsername());
          refreshExplorePanel();
        });

    // changing a deck's access saves it, and adds it to / removes it from the Explore page
    temporaryWiring.setAccessChanger(
        (deckId, isPublic, permission) -> {
          deckRepository.changeAccess(
              deckId,
              isPublic,
              permission,
              userDataAccessObject.getCurrentUsername());
          refreshExplorePanel();
        });

    // rebuild the home screen from the saved data whenever someone logs in or out
    loggedInViewModel.addListener(
        new LoggedInViewModelListener() {
          @Override
          public void stateChanged() {
            reloadDecksForCurrentUser();
          }

          @Override
          public void passwordChanged() {
          }
        });
    return this;
  }

  /**
   * Rebuilds the Explore page: every public deck, whoever owns it.
   */
  private void refreshExplorePanel() {
    freeAccessPanel.clearDecks();
    for (Deck deck : deckRepository.findAllDecks()) {
      if (deck.isPublic()) {
        freeAccessPanel.addDeck(deck.getId(), deck.getName());
      }
    }
  }

  /**
   * Fills the home screen, the folders and the Explore page from the saved decks and folders.
   */
  private void reloadDecksForCurrentUser() {
    mainPanel.clearTiles();
    temporaryWiring.resetFolders();
    refreshExplorePanel();
    String username = userDataAccessObject.getCurrentUsername();

    // folders first, so the decks inside them have somewhere to go
    Set<Integer> myFolderIds = new HashSet<>();
    if (username != null) {
      for (Folder folder : deckRepository.findFoldersByOwner(username)) {
        temporaryWiring.addSavedFolder(folder.getId(), folder.getName());
        myFolderIds.add(folder.getId());
      }
    }

    for (Deck deck : deckRepository.findAllDecks()) {
      boolean mine =
          username != null
              && (username.equals(deck.getOwner())
              || deck.getEditors().contains(username)
              || deck.getMembers().contains(username));
      if (!mine) {
        continue;
      }

      Integer folderId = deck.getFolderId();
      if (folderId != null && myFolderIds.contains(folderId)) {
        temporaryWiring.addSavedDeckToFolder(
            folderId,
            deck.getId(),
            deck.getName(),
            deck.isPublic(),
            deck.getPermission());
      } else {
        mainPanel.addSavedDeck(
            deck.getId(), deck.getName(), deck.isPublic(), deck.getPermission());
      }
    }
  }

  // ----- existing use cases -----
  public AppBuilder addSignupUseCase() {
    final SignupOutputBoundary signupOutputBoundary =
        new SignupPresenter(viewManagerModel, signupViewModel, loginViewModel);
    final SignupInputBoundary userSignupInteractor =
        new SignupInteractor(userDataAccessObject, signupOutputBoundary, userFactory);

    SignupController controller = new SignupController(userSignupInteractor);
    signupView.setSignupController(controller);
    return this;
  }

  public AppBuilder addLoginUseCase() {
    final LoginOutputBoundary loginOutputBoundary =
        new LoginPresenter(viewManagerModel, loggedInViewModel, loginViewModel);
    final LoginInputBoundary loginInteractor =
        new LoginInteractor(userDataAccessObject, loginOutputBoundary);

    LoginController loginController = new LoginController(loginInteractor);
    loginView.setLoginController(loginController);
    return this;
  }

  public AppBuilder addChangePasswordUseCase() {
    final ChangePasswordOutputBoundary changePasswordOutputBoundary =
        new ChangePasswordPresenter(loggedInViewModel);

    final ChangePasswordInputBoundary changePasswordInteractor =
        new ChangePasswordInteractor(
            userDataAccessObject, changePasswordOutputBoundary, userFactory);

    ChangePasswordController changePasswordController =
        new ChangePasswordController(changePasswordInteractor);
    loggedInView.setChangePasswordController(changePasswordController);
    return this;
  }

  public AppBuilder addCardUseCase() {
    if (addDeckView == null) {
      throw new IllegalStateException("Call addAddDeckView() before addCardUseCase().");
    }

    if (editCardView == null) {
      throw new IllegalStateException("Call addEditCardFeature() before addCardUseCase().");
    }

    AddCardViewModel model = new AddCardViewModel();
    AddCardPresenter presenter = new AddCardPresenter(model);

    AddCardInputBoundary interactor = new AddCardInteractor(deckRepository, presenter);

    AddCardController controller =
        new AddCardController(interactor, userDataAccessObject::getCurrentUsername);

    // Cards are written on the card editor itself, so there is no separate Add Card screen
    editCardView.setAddCardController(controller, model);

    // Clicking a deck tile opens the deck
    if (temporaryWiring != null) {
      temporaryWiring.setOnDeckOpened(this::openDeck);
    }

    return this;
  }

  public AppBuilder addDeleteCardUseCase() {
    if (editCardView == null) {
      throw new IllegalStateException(
          "Call addEditCardFeature() before addDeleteCardUseCase().");
    }

    DeleteCardViewModel model = new DeleteCardViewModel();
    DeleteCardPresenter presenter = new DeleteCardPresenter(model);
    DeleteCardInputBoundary interactor =
        new DeleteCardInteractor(deckRepository, presenter);

    // the Delete button on the card editor
    editCardView.setDeleteCardController(
        new DeleteCardController(interactor, userDataAccessObject::getCurrentUsername), model);
    return this;
  }

  public AppBuilder addJoinDeckUseCase() {
    if (newDeckPanel == null) {
      throw new IllegalStateException("Call addNewDeckView() before addJoinDeckUseCase().");
    }

    JoinDeckViewModel model = new JoinDeckViewModel();
    JoinDeckPresenter presenter = new JoinDeckPresenter(model);
    JoinDeckInputBoundary interactor = new JoinDeckInteractor(deckRepository, presenter);
    JoinDeckController controller =
        new JoinDeckController(interactor, userDataAccessObject::getCurrentUsername);

    // "Access new deck" on the New Deck screen: the user types a deck's permission
    newDeckPanel.setOnAccessDeck(controller::execute);

    model.addPropertyChangeListener(
        event -> {
          if (JoinDeckViewModel.DECK_JOINED.equals(event.getPropertyName())) {
            reloadDecksForCurrentUser(); // the deck now has a tile on this user's home
            // screen
            deckRepository
                .findDeck(model.getDeckId())
                .ifPresent(
                    deck -> {
                      showDeckPanel(
                          deck,
                          interface_adapter.home.HomeViewModel.VIEW_NAME);
                      viewManagerModel.navigate(DeckPanel.VIEW_NAME, true);
                    });
          } else if (JoinDeckViewModel.ERROR.equals(event.getPropertyName())) {
            JOptionPane.showMessageDialog(
                newDeckPanel,
                model.getError(),
                "Could not access deck",
                JOptionPane.WARNING_MESSAGE);
          }
        });
    return this;
  }

  public AppBuilder addExportDeckUseCase() {
    if (temporaryWiring == null) {
      throw new IllegalStateException(
          "Call addTemporaryWiring() before addExportDeckUseCase().");
    }

    ExportDeckViewModel model = new ExportDeckViewModel();
    ExportDeckPresenter presenter = new ExportDeckPresenter(model);
    ExportDeckInputBoundary interactor =
        new ExportDeckInteractor(deckRepository, new CsvDeckFileWriter(), presenter);
    ExportDeckController controller =
        new ExportDeckController(interactor, userDataAccessObject::getCurrentUsername);

    // the Export Deck button on the home menu: picks a deck and a file, then calls the use case
    temporaryWiring.setOnExportDeck(controller::execute);

    model.addPropertyChangeListener(
        event -> {
          if (ExportDeckViewModel.DECK_EXPORTED.equals(event.getPropertyName())) {
            JOptionPane.showMessageDialog(
                mainPanel,
                model.getMessage(),
                "Export Deck",
                JOptionPane.INFORMATION_MESSAGE);
          } else if (ExportDeckViewModel.ERROR.equals(event.getPropertyName())) {
            JOptionPane.showMessageDialog(
                mainPanel,
                model.getError(),
                "Could not export deck",
                JOptionPane.WARNING_MESSAGE);
          }
        });
    return this;
  }

  public AppBuilder addImportDeckUseCase() {
    if (temporaryWiring == null) {
      throw new IllegalStateException(
          "Call addTemporaryWiring() before addImportDeckUseCase().");
    }

    ImportDeckViewModel model = new ImportDeckViewModel();
    ImportDeckPresenter presenter = new ImportDeckPresenter(model);
    ImportDeckInputBoundary interactor =
        new ImportDeckInteractor(deckRepository, new CsvDeckFileReader(), presenter);
    ImportDeckController controller =
        new ImportDeckController(interactor, userDataAccessObject::getCurrentUsername);

    // the Import Deck button on the home menu: picks a CSV file, then calls the use case
    temporaryWiring.setOnImportDeck(controller::execute);

    model.addPropertyChangeListener(
        event -> {
          if (ImportDeckViewModel.DECK_IMPORTED.equals(event.getPropertyName())) {
            reloadDecksForCurrentUser(); // the imported deck now gets a tile on the home screen
            JOptionPane.showMessageDialog(
                mainPanel, model.getMessage(), "Import Deck", JOptionPane.INFORMATION_MESSAGE);
          } else if (ImportDeckViewModel.ERROR.equals(event.getPropertyName())) {
            JOptionPane.showMessageDialog(
                mainPanel, model.getError(), "Could not import deck", JOptionPane.WARNING_MESSAGE);
          }
        });
    return this;
  }

  /**
   * Opens a deck from its tile: shows its cards as previews, with an Edit cards button.
   */
  private void openDeck(TileButton tile) {
    Integer deckId = tile.getDeckId();
    Optional<Deck> found = deckId == null ? Optional.empty() : deckRepository.findDeck(deckId);
    if (found.isEmpty()) {
      JOptionPane.showMessageDialog(mainPanel, "This deck could not be found.");
      return;
    }
    showDeckPanel(
        found.get(),
        viewManagerModel.getCurrentViewName()); // Back returns to where the tile was
    viewManagerModel.navigate(DeckPanel.VIEW_NAME, true);
  }

  private void showDeckPanel(Deck deck, String originView) {
    boolean canEdit =
        deckRepository.canEditDeck(deck.getId(), userDataAccessObject.getCurrentUsername());
    deckPanel.showDeck(deck.getId(), deck.getName(), summariesOf(deck), originView, canEdit);
  }

  private List<CardSummary> summariesOf(Deck deck) {
    List<CardSummary> list = new java.util.ArrayList<>();
    for (Card c : deck.getCards()) {
      list.add(new CardSummary(c.getId(), c.getTitle(), c.getQuestion(), c.getAnswer()));
    }
    return list;
  }

  /**
   * Edit cards (or a card preview) was clicked: open the card editor on that card.
   */
  private void editCards(int startIndex) {
    Integer deckId = deckPanel.getDeckId();
    Optional<Deck> found = deckId == null ? Optional.empty() : deckRepository.findDeck(deckId);
    if (found.isEmpty()) {
      JOptionPane.showMessageDialog(deckPanel, "This deck could not be found.");
      return;
    }
    Deck deck = found.get();
    boolean canEdit =
        deckRepository.canEditDeck(deck.getId(), userDataAccessObject.getCurrentUsername());
    editCardView.openDeck(
        deck.getId(), deck.getName(), summariesOf(deck), startIndex, !canEdit);
    viewManagerModel.navigate(EditCardViewModel.VIEW_NAME, true);
  }

  /**
   * Back from the card editor: show the deck's cards again, with any changes.
   */
  private void backToDeckPanel() {
    Integer deckId = deckPanel.getDeckId();
    Optional<Deck> found = deckId == null ? Optional.empty() : deckRepository.findDeck(deckId);
    if (found.isEmpty()) {
      viewManagerModel.navigate(interface_adapter.home.HomeViewModel.VIEW_NAME, false);
      return;
    }
    showDeckPanel(found.get(), deckPanel.getOriginView());
    viewManagerModel.navigate(DeckPanel.VIEW_NAME, false);
  }

  public AppBuilder addAddDeckUseCase() {
    if (addDeckView == null) {
      throw new IllegalStateException("Call addAddDeckView() before addAddDeckUseCase().");
    }

    AddDeckOutputBoundary presenter = new AddDeckPresenter(addDeckViewModel);

    AddDeckInputBoundary interactor = new AddDeckInteractor(deckRepository, presenter);

    AddDeckController controller =
        new AddDeckController(interactor, userDataAccessObject::getCurrentUsername);
    addDeckView.setAddDeckController(controller);

    // The "Create new deck" choice on the New Deck screen saves the deck through this use case
    if (newDeckPanel != null) {
      newDeckPanel.setOnDeckCreated(
          info -> {
            if (!info.isPublic
                && deckRepository.permissionInUse(info.permission, null)) {
              JOptionPane.showMessageDialog(
                  newDeckPanel,
                  "That permission is already used by another deck. Choose a"
                      + " different one.",
                  "Could not create deck",
                  JOptionPane.WARNING_MESSAGE);
              return;
            }
            pendingNewDeck = info;
            controller.execute(info.name);
          });
    }

    addDeckViewModel.addPropertyChangeListener(
        event -> {
          if (AddDeckViewModel.DECK_ADDED.equals(event.getPropertyName())) {
            if (pendingNewDeck != null && temporaryWiring != null) {
              DeckDialogs.NewDeck info = pendingNewDeck;
              pendingNewDeck = null;
              int deckId = addDeckViewModel.getDeckId();
              String origin = newDeckViewModel.getState().getOriginView();
              deckRepository.setAccess(
                  deckId, info.isPublic, info.permission); // saved
              deckRepository.setDeckFolder(
                  deckId,
                  temporaryWiring.folderIdOfView(origin)); // saved (null = home)
              temporaryWiring.deckCreated(deckId, info); // tile + back to origin
            } else {
              deckRepository
                  .findDeck(addDeckViewModel.getDeckId())
                  .ifPresent(
                      deck -> {
                        showDeckPanel(
                            deck,
                            interface_adapter.home.HomeViewModel
                                .VIEW_NAME);
                        viewManagerModel.navigate(
                            DeckPanel.VIEW_NAME, true);
                      });
            }
          } else if (AddDeckViewModel.ERROR.equals(event.getPropertyName())
              && pendingNewDeck != null) {
            pendingNewDeck = null;
            JOptionPane.showMessageDialog(
                newDeckPanel,
                addDeckViewModel.getError(),
                "Could not create deck",
                JOptionPane.WARNING_MESSAGE);
          }
        });

    return this;
  }

  public AppBuilder addEditDeckFeature() {
    EditDeckViewModel viewModel = new EditDeckViewModel();

    EditDeckOutputBoundary presenter = new EditDeckPresenter(viewModel);

    EditDeckInputBoundary interactor = new EditDeckInteractor(deckRepository, presenter);

    EditDeckController controller =
        new EditDeckController(interactor, userDataAccessObject::getCurrentUsername);

    editDeckController = controller;
    editDeckViewModel = viewModel;

    editDeckView = new EditDeckView(controller, viewModel);

    viewManager.register(EditDeckViewModel.VIEW_NAME, editDeckView);

    return this;
  }

  /**
   * Adds the Logout Use Case to the application.
   *
   * @return this builder
   */
  public AppBuilder addLogoutUseCase() {
    final LogoutOutputBoundary logoutOutputBoundary =
        new LogoutPresenter(viewManagerModel, loggedInViewModel, loginViewModel);

    final LogoutInputBoundary logoutInteractor =
        new LogoutInteractor(userDataAccessObject, logoutOutputBoundary);

    final LogoutController logoutController = new LogoutController(logoutInteractor);
    if (profilePanel == null) {
      throw new IllegalStateException("Call addProfileView() before addLogoutUseCase().");
    }
    profilePanel.setLogoutController(logoutController);
    return this;
  }

  public AppBuilder addDeleteAccountUseCase() {
    final DeleteAccountViewModel deleteAccountViewModel = new DeleteAccountViewModel();
    final DeleteAccountOutputBoundary presenter =
        new DeleteAccountPresenter(
            viewManagerModel,
            loggedInViewModel,
            loginViewModel,
            deleteAccountViewModel);
    final DeleteAccountInputBoundary interactor =
        new DeleteAccountInteractor(userDataAccessObject, deckRepository, presenter);
    final DeleteAccountController controller = new DeleteAccountController(interactor);

    profilePanel.setOnDeleteAccount(controller::execute);

    deleteAccountViewModel.addPropertyChangeListener(
        event -> {
          if (DeleteAccountViewModel.ACCOUNT_DELETED.equals(event.getPropertyName())) {
            JOptionPane.showMessageDialog(
                loginView,
                deleteAccountViewModel.getMessage(),
                "Delete account",
                JOptionPane.INFORMATION_MESSAGE);
          } else if (DeleteAccountViewModel.ERROR.equals(event.getPropertyName())) {
            JOptionPane.showMessageDialog(
                profilePanel,
                deleteAccountViewModel.getError(),
                "Could not delete account",
                JOptionPane.WARNING_MESSAGE);
          }
        });
    return this;
  }

  public AppBuilder addManagePermissionsFeature() {
    ManagePermissionsViewModel vm = new ManagePermissionsViewModel();
    ManagePermissionsInputBoundary interactor =
        new ManagePermissionsInteractor(deckRepository, new ManagePermissionsPresenter(vm));
    viewManager.register(
        ManagePermissionsViewModel.VIEW_NAME,
        new ManagePermissionsPanel(
            W,
            viewManagerModel,
            vm,
            new ManagePermissionsController(
                interactor, userDataAccessObject::getCurrentUsername),
            (deckId, isPublic, permission) -> {
              deckRepository.changeAccess(
                  deckId,
                  isPublic,
                  permission,
                  userDataAccessObject.getCurrentUsername());
              refreshExplorePanel();
              reloadDecksForCurrentUser(); // so the home and folder tiles pick up the
              // new permission
            }));
    return this;
  }

  private Rectangle windowedBounds;

  /**
   * toggle = true flips the current state; false only leaves full screen.
   */
  private void setFullScreen(JFrame frame, boolean toggle) {
    final GraphicsDevice device =
        GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice();
    final boolean isFull = device.getFullScreenWindow() == frame;
    final boolean enter = toggle && !isFull;
    if (!enter && !isFull) {
      return;
    }

    if (enter) {
      windowedBounds = frame.getBounds();
    }
    frame.dispose(); // decoration can only change while the frame is not showing
    frame.setUndecorated(enter);
    device.setFullScreenWindow(enter ? frame : null);
    if (!enter && windowedBounds != null) {
      frame.setBounds(windowedBounds);
    }
    frame.setVisible(true);
  }

  public JFrame build() {
    final JFrame application = new JFrame("FlashShare");
    application.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

    // the app is laid out for W x H; ScaledView scales it to the window, keeping the
    // proportions
    final view.ScaledView scaledView = new view.ScaledView(container, W, H);
    application.add(scaledView);
    application.setGlassPane(scaledView.glassPane());
    scaledView.glassPane().setVisible(true);

    // F11 toggles full screen, Esc leaves it
    final JRootPane root = application.getRootPane();
    root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
        .put(KeyStroke.getKeyStroke("F11"), "toggleFullScreen");
    root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
        .put(KeyStroke.getKeyStroke("ESCAPE"), "exitFullScreen");
    root.getActionMap()
        .put(
            "toggleFullScreen",
            new AbstractAction() {
              @Override
              public void actionPerformed(java.awt.event.ActionEvent e) {
                setFullScreen(application, true);
              }
            });
    root.getActionMap()
        .put(
            "exitFullScreen",
            new AbstractAction() {
              @Override
              public void actionPerformed(java.awt.event.ActionEvent e) {
                setFullScreen(application, false);
              }
            });

    // first screen: the loading animation, then the Accounts screen (sign up / log in)
    viewManagerModel.navigate(LoadingViewModel.VIEW_NAME, true);
    SwingUtilities.invokeLater(
        () -> {
          loadingPanel.startAnimation();
          javax.swing.Timer toHome =
              new javax.swing.Timer(
                  1500,
                  e ->
                      viewManagerModel.navigate(
                          AccountsViewModel.VIEW_NAME, true));
          toHome.setRepeats(false);
          toHome.start();
        });

    return application;
  }
}
