package view;

import interface_adapter.ViewManagerModel;
import interface_adapter.folder.FolderViewModel;
import interface_adapter.new_deck.NewDeckViewModel;
import interface_adapter.study.StudyViewModel;
import view.components.CardSummary;
import view.components.DeckAccessHandler;
import view.components.DeckDialogs;
import view.components.TileButton;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * TEMPORARY. This does what MyFrame used to do for features that are not use cases yet. Delete each
 * part as its use case (add_deck, add_folder, explore_decks, start_study, ask_assistant) is
 * implemented, with a controller called from the view instead.
 */
public class TemporaryWiring {
    private final int width;
    private final ViewManagerModel viewManagerModel;
    private final SlidingViewManager viewManager;
    private final NewDeckViewModel newDeckViewModel;
    private final MainPanel mainPanel;
    private final FreeAccessDecksPanel freeAccessPanel;
    private final NewDeckPanel newDeckPanel;
    private final ChatbotPanel chatbotPanel;
    private final StudyPanel studyPanel;

    private java.util.function.Consumer<TileButton>
            onDeckOpened; // set by AppBuilder once the use cases exist

    private java.util.function.Function<Integer, List<CardSummary>>
            cardsOfDeck; // set by AppBuilder
    private java.util.function.BiConsumer<Integer, String> deckExporter; // set by AppBuilder

    private final Map<TileButton, String> folderViewNames = new HashMap<>();
    private final Map<String, FolderPanel> folderPanels = new HashMap<>();
    private int nextFolderId = 1;

    // saved folders: a folder tile's stored id, and which FolderPanel (view name) shows each stored
    // folder
    private final Map<TileButton, Integer> folderIds = new HashMap<>();
    private final Map<Integer, String> viewNameByFolderId = new HashMap<>();
    private final Map<String, Integer> folderIdByViewName = new HashMap<>();
    private java.util.function.Function<String, Integer>
            folderCreator; // set by AppBuilder: saves a new folder, returns its id
    private java.util.function.IntConsumer deckDeleter; // set by AppBuilder: deletes a saved deck
    private DeckAccessHandler accessChanger; // set by AppBuilder: saves a deck's new access
    private java.util.function.IntConsumer
            folderDeleter; // set by AppBuilder: deletes a saved folder and its decks

    public TemporaryWiring(
            int width,
            ViewManagerModel viewManagerModel,
            SlidingViewManager viewManager,
            NewDeckViewModel newDeckViewModel,
            MainPanel mainPanel,
            FreeAccessDecksPanel freeAccessPanel,
            NewDeckPanel newDeckPanel,
            ChatbotPanel chatbotPanel,
            StudyPanel studyPanel) {
        this.width = width;
        this.viewManagerModel = viewManagerModel;
        this.viewManager = viewManager;
        this.newDeckViewModel = newDeckViewModel;
        this.mainPanel = mainPanel;
        this.freeAccessPanel = freeAccessPanel;
        this.newDeckPanel = newDeckPanel;
        this.chatbotPanel = chatbotPanel;
        this.studyPanel = studyPanel;
    }

    public void install() {
        // home menu
        mainPanel.setOnMenuClicked(
                name -> {
                    if (name.equals("Study Mode")) {
                        startStudyFlow();
                    } else if (name.equals("Export Deck")) {
                        startExportFlow();
                    } else {
                        System.out.println(name);
                    } // Import Deck for now
                });

        // clicking a deck tile (home or inside a folder) opens that deck
        mainPanel.setOnDeckOpened(this::deckOpened);

        // deleting a deck or folder tile deletes it from storage too
        mainPanel.setOnDeckDeleted(this::deckDeleted);
        mainPanel.setOnFolderDeleted(this::folderDeleted);

        // changing a deck's access from its tile menu is saved, and the Explore page is updated
        mainPanel.setOnAccessChanged(this::accessChanged);

        // folders
        mainPanel.setOnFolderOpened(this::openFolder);
        mainPanel.setOnNewFolderClicked(
                () -> {
                    String name =
                            JOptionPane.showInputDialog(
                                    mainPanel, "Name your new folder:", "New folder");
                    if (name == null || name.trim().isEmpty()) {
                        return;
                    } // cancelled: stay on the home screen
                    TileButton folderTile = mainPanel.addFolder(name.trim());
                    if (folderCreator != null) {
                        folderIds.put(folderTile, folderCreator.apply(name.trim()));
                    } // saved
                    openFolder(folderTile);
                });

        // new deck: AppBuilder.addAddDeckUseCase() sends the Create choice to the Add Deck use
        // case,
        // and calls deckCreated(...) below once the deck has been saved.
        // "Access new deck" (entering a deck's permission) goes through the Access Deck use case:
        // AppBuilder.addAccessDeckUseCase() connects it.

        // assistant
        chatbotPanel.setOnPromptSubmitted(text -> System.out.println("Prompt: " + text));
    }

    /** Set by AppBuilder: what to do when the user clicks a deck tile. */
    public void setOnDeckOpened(java.util.function.Consumer<TileButton> c) {
        this.onDeckOpened = c;
    }

    /**
     * Set by AppBuilder: exports the deck with this id to the file at this path (the Export Deck
     * use case).
     */
    public void setOnExportDeck(java.util.function.BiConsumer<Integer, String> exporter) {
        this.deckExporter = exporter;
    }

    /** Set by AppBuilder: how to get the cards of a deck, for Study Mode. */
    public void setCardLookup(java.util.function.Function<Integer, List<CardSummary>> lookup) {
        this.cardsOfDeck = lookup;
    }

    /** Set by AppBuilder: saves a new folder with this name and returns its stored id. */
    public void setFolderCreator(java.util.function.Function<String, Integer> creator) {
        this.folderCreator = creator;
    }

    /**
     * Set by AppBuilder: permanently deletes the saved deck with this id (throws if not allowed).
     */
    public void setDeckDeleter(java.util.function.IntConsumer deleter) {
        this.deckDeleter = deleter;
    }

    /**
     * Set by AppBuilder: permanently deletes the saved folder with this id and its decks (throws if
     * not allowed).
     */
    public void setFolderDeleter(java.util.function.IntConsumer deleter) {
        this.folderDeleter = deleter;
    }

    /** Set by AppBuilder: saves a deck's new public/private setting (throws if not allowed). */
    public void setAccessChanger(DeckAccessHandler changer) {
        this.accessChanger = changer;
    }

    private void accessChanged(int deckId, boolean isPublic, String permission) {
        if (accessChanger != null) {
            accessChanger.accessChanged(deckId, isPublic, permission);
        }
    }

    private void deckDeleted(int deckId) {
        if (deckDeleter != null) {
            deckDeleter.accept(deckId);
        }
    }

    private void folderDeleted(TileButton tile) {
        Integer storedId = folderIds.get(tile);
        if (storedId != null && folderDeleter != null) {
            folderDeleter.accept(storedId);
        } // may throw: nothing below runs

        String viewName = folderViewNames.remove(tile);
        FolderPanel panel = viewName == null ? null : folderPanels.get(viewName);
        if (panel != null) {
            panel.clearTiles();
        } // its decks are gone with it
        folderIds.remove(tile);
        if (storedId != null) {
            viewNameByFolderId.remove(storedId);
            if (viewName != null) {
                folderIdByViewName.remove(viewName);
            }
        }
    }

    /**
     * The stored id of the folder shown by this view, or null if the view is the home screen /
     * unsaved.
     */
    public Integer folderIdOfView(String viewName) {
        return viewName == null ? null : folderIdByViewName.get(viewName);
    }

    /**
     * Forgets the folder tiles and empties every folder panel; call before reloading saved data.
     */
    public void resetFolders() {
        folderViewNames.clear();
        folderIds.clear();
        for (FolderPanel panel : folderPanels.values()) {
            panel.clearTiles();
        }
    }

    /** Puts a folder that was loaded from storage on the home screen. */
    public void addSavedFolder(int folderId, String name) {
        TileButton tile = mainPanel.addFolder(name);
        folderIds.put(tile, folderId);
        folderViewNameFor(tile); // build its panel now, so saved decks can be added to it
    }

    /** Puts a deck that was loaded from storage inside the saved folder with this id. */
    public void addSavedDeckToFolder(
            int folderId, int deckId, String name, boolean isPublic, String permission) {
        String viewName = viewNameByFolderId.get(folderId);
        FolderPanel panel = viewName == null ? null : folderPanels.get(viewName);
        if (panel != null) {
            panel.addSavedDeck(deckId, name, isPublic, permission);
        }
    }

    /** A deck was renamed: update its tile on the home screen and in every folder. */
    public void renameDeck(int deckId, String name) {
        mainPanel.renameDeck(deckId, name);
        for (FolderPanel panel : folderPanels.values()) {
            panel.renameDeck(deckId, name);
        }
    }

    private void deckOpened(TileButton tile) {
        if (onDeckOpened != null) {
            onDeckOpened.accept(tile);
        }
    }

    /**
     * Called after the Add Deck use case has saved a deck: puts a tile for it where the user came
     * from (home or a folder), lists it on the free page if public, and goes back there.
     */
    public void deckCreated(int deckId, DeckDialogs.NewDeck info) {
        String origin = newDeckViewModel.getState().getOriginView();
        FolderPanel folder = folderPanels.get(origin);
        if (folder != null) {
            folder.addDeck(info, deckId);
        } else {
            mainPanel.addDeck(info, deckId);
        }

        if (info.isPublic) {
            freeAccessPanel.addDeck(info.name);
        }

        viewManagerModel.navigate(origin, false);
    }

    // one FolderPanel per folder tile, created on first open and registered under its own view name
    // (a stored folder keeps the same panel across logins; its tiles are cleared by resetFolders())
    private String folderViewNameFor(TileButton tile) {
        return folderViewNames.computeIfAbsent(
                tile,
                t -> {
                    Integer storedId = folderIds.get(t);
                    String existing = storedId == null ? null : viewNameByFolderId.get(storedId);
                    if (existing != null) {
                        return existing;
                    }

                    String name = FolderViewModel.viewNameFor(nextFolderId++);
                    FolderPanel panel =
                            new FolderPanel(width, viewManagerModel, newDeckViewModel, name);
                    panel.setOnDeckOpened(this::deckOpened);
                    panel.setOnDeckDeleted(this::deckDeleted);
                    panel.setOnAccessChanged(this::accessChanged);
                    viewManager.register(name, panel);
                    folderPanels.put(name, panel);
                    if (storedId != null) {
                        viewNameByFolderId.put(storedId, name);
                        folderIdByViewName.put(name, storedId);
                    }
                    return name;
                });
    }

    private void openFolder(TileButton tile) {
        viewManagerModel.navigate(folderViewNameFor(tile), true);
    }

    // ----- export flow -----
    /**
     * Export Deck: pick a deck (home screen or a folder), then choose where to save it as a CSV
     * file.
     */
    private void startExportFlow() {
        List<StudyChoice> decks = collectStudyChoices();
        if (decks.isEmpty()) {
            JOptionPane.showMessageDialog(mainPanel, "Create a deck first.");
            return;
        }

        Object picked =
                JOptionPane.showInputDialog(
                        mainPanel,
                        "Choose a deck to export:",
                        "Export Deck",
                        JOptionPane.QUESTION_MESSAGE,
                        null,
                        decks.toArray(),
                        decks.get(0));
        if (picked == null) {
            return;
        }
        StudyChoice choice = (StudyChoice) picked;

        JFileChooser chooser = new JFileChooser(downloadsFolder()); // opens in the Downloads folder
        chooser.setDialogTitle("Export \"" + choice.deckName + "\"");
        chooser.setFileFilter(new FileNameExtensionFilter("CSV file (*.csv)", "csv"));
        chooser.setSelectedFile(new java.io.File(safeFileName(choice.deckName) + ".csv"));
        if (chooser.showSaveDialog(mainPanel) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        java.io.File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".csv")) {
            file = new java.io.File(file.getPath() + ".csv");
        }
        if (file.exists()) {
            int overwrite =
                    JOptionPane.showConfirmDialog(
                            mainPanel,
                            "\"" + file.getName() + "\" already exists. Replace it?",
                            "Export Deck",
                            JOptionPane.YES_NO_OPTION,
                            JOptionPane.WARNING_MESSAGE);
            if (overwrite != JOptionPane.YES_OPTION) {
                return;
            }
        }
        if (deckExporter != null) {
            deckExporter.accept(choice.deckId, file.getAbsolutePath());
        }
    }

    /**
     * The user's Downloads folder if it exists, otherwise null (the chooser then uses its own
     * default).
     */
    private static java.io.File downloadsFolder() {
        java.io.File downloads = new java.io.File(System.getProperty("user.home"), "Downloads");
        return downloads.isDirectory() ? downloads : null;
    }

    /** A deck name made safe to use as a file name. */
    static String safeFileName(String name) {
        String cleaned = name == null ? "" : name.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
        return cleaned.isEmpty() ? "deck" : cleaned;
    }

    // ----- study flow -----
    /** One deck the user can study, and where it lives. toString() is what the picker shows. */
    private static final class StudyChoice {
        final int deckId;
        final String deckName;
        final String label;

        StudyChoice(int deckId, String deckName, String folderName) {
            this.deckId = deckId;
            this.deckName = deckName;
            this.label = folderName == null ? deckName : deckName + "  (in " + folderName + ")";
        }

        @Override
        public String toString() {
            return label;
        }
    }

    /** Every deck on the home screen, then every deck inside each folder that still exists. */
    private List<StudyChoice> collectStudyChoices() {
        List<StudyChoice> choices = new java.util.ArrayList<>();
        for (TileButton deck : mainPanel.getDeckTiles()) {
            choices.add(new StudyChoice(deck.getDeckId(), deck.getText(), null));
        }
        for (Map.Entry<TileButton, String> entry : folderViewNames.entrySet()) {
            TileButton folderTile = entry.getKey();
            if (!mainPanel.hasTile(folderTile)) {
                continue;
            } // folder was deleted
            FolderPanel panel = folderPanels.get(entry.getValue());
            if (panel == null) {
                continue;
            }
            for (TileButton deck : panel.getDeckTiles()) {
                choices.add(
                        new StudyChoice(deck.getDeckId(), deck.getText(), folderTile.getText()));
            }
        }
        return choices;
    }

    private void startStudyFlow() {
        List<StudyChoice> decks = collectStudyChoices();
        if (decks.isEmpty()) {
            JOptionPane.showMessageDialog(mainPanel, "Create a deck first.");
            return;
        }

        // step 1: pick a deck (home screen or inside a folder)
        Object picked =
                JOptionPane.showInputDialog(
                        mainPanel,
                        "Choose a deck to study:",
                        "Study Mode",
                        JOptionPane.QUESTION_MESSAGE,
                        null,
                        decks.toArray(),
                        decks.get(0));
        if (picked == null) {
            return;
        }
        StudyChoice choice = (StudyChoice) picked;
        String deck = choice.deckName;

        List<CardSummary> cards =
                cardsOfDeck == null ? List.of() : cardsOfDeck.apply(choice.deckId);
        int total = cards.size();
        if (total <= 0) {
            JOptionPane.showMessageDialog(mainPanel, "\"" + deck + "\" has no cards yet.");
            return;
        }

        // step 2: standard mode or card select
        String[] modes = {"Standard", "Card select", "Cancel"};
        int mode =
                JOptionPane.showOptionDialog(
                        mainPanel,
                        "How do you want to study \"" + deck + "\"?",
                        "Study mode",
                        JOptionPane.DEFAULT_OPTION,
                        JOptionPane.QUESTION_MESSAGE,
                        null,
                        modes,
                        modes[0]);
        if (mode == JOptionPane.CLOSED_OPTION || mode == 2) {
            return;
        }

        // step 3: card select asks which cards
        List<Integer> positions;
        if (mode == 0) {
            positions = new java.util.ArrayList<>();
            for (int i = 1; i <= total; i++) {
                positions.add(i);
            } // standard: every card
        } else {
            positions = askCardPositions(total);
            if (positions == null) {
                return;
            }
        }

        // step 4: go to the study view
        List<CardSummary> selected = new java.util.ArrayList<>();
        for (int position : positions) {
            selected.add(cards.get(position - 1));
        }
        studyPanel.startSession(choice.deckId, deck, modes[mode], selected);
        viewManagerModel.navigate(StudyViewModel.VIEW_NAME, true);
    }

    private List<Integer> askCardPositions(int total) {
        String prompt = "Enter card positions (1-" + total + "), e.g. 1, 3, 5-8:";
        String input = "";
        while (true) {
            input = JOptionPane.showInputDialog(mainPanel, prompt, input);
            if (input == null) {
                return null;
            }
            List<Integer> parsed = parsePositions(input, total);
            if (parsed != null) {
                return parsed;
            }
            JOptionPane.showMessageDialog(
                    mainPanel,
                    "Please enter numbers from 1 to " + total,
                    "Invalid selection",
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    /** "1, 3, 5-8" -> [1, 3, 5, 6, 7, 8]; null if anything is invalid or out of range. */
    static List<Integer> parsePositions(String input, int total) {
        java.util.Set<Integer> result = new java.util.LinkedHashSet<>();
        try {
            for (String part : input.split(",")) {
                part = part.trim();
                if (part.isEmpty()) {
                    continue;
                }
                if (part.contains("-")) {
                    String[] r = part.split("-");
                    if (r.length != 2) {
                        return null;
                    }
                    int a = Integer.parseInt(r[0].trim());
                    int b = Integer.parseInt(r[1].trim());
                    if (a > b) {
                        int t = a;
                        a = b;
                        b = t;
                    }
                    if (a < 1 || b > total) {
                        return null;
                    }
                    for (int i = a; i <= b; i++) {
                        result.add(i);
                    }
                } else {
                    int n = Integer.parseInt(part);
                    if (n < 1 || n > total) {
                        return null;
                    }
                    result.add(n);
                }
            }
        } catch (NumberFormatException e) {
            return null;
        }
        return result.isEmpty() ? null : new java.util.ArrayList<>(result);
    }
}
