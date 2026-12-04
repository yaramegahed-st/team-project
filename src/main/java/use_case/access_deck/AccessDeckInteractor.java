package use_case.access_deck;

import entity.Deck;
import use_case.session.CurrentUserAccess;

import java.util.List;

/**
 * Lets a signed-in user open somebody else's private deck by entering its permission. The deck is
 * added to their account, so it stays on their home screen next time.
 */
public class AccessDeckInteractor implements AccessDeckInputBoundary {
    private final AccessDeckDataAccessInterface dataAccess;
    private final AccessDeckOutputBoundary presenter;
    private final CurrentUserAccess currentUserAccess;

    public AccessDeckInteractor(
            AccessDeckDataAccessInterface dataAccess,
            AccessDeckOutputBoundary presenter,
            CurrentUserAccess currentUserAccess) {
        this.dataAccess = dataAccess;
        this.presenter = presenter;
        this.currentUserAccess = currentUserAccess;
    }

    @Override
    public void execute(AccessDeckInputData inputData) {
        String username = currentUserAccess.getCurrentUserName();
        if (username == null || username.isBlank()) {
            presenter.prepareFailView("Please sign in before accessing a deck.");
            return;
        }

        String permission =
                inputData.getPermission() == null ? "" : inputData.getPermission().trim();
        if (permission.isEmpty()) {
            presenter.prepareFailView("Please enter a deck permission.");
            return;
        }

        List<Deck> matches = dataAccess.findDecksByPermission(permission);
        if (matches.isEmpty()) {
            presenter.prepareFailView("No deck was found with that permission.");
            return;
        }
        if (matches.size() > 1) {
            presenter.prepareFailView(
                    "More than one deck uses that permission. Ask the owner to choose a different"
                        + " one.");
            return;
        }

        Deck deck = matches.get(0);
        if (username.equals(deck.getOwner())) {
            presenter.prepareFailView("You already own this deck. Open it from your home screen.");
            return;
        }

        boolean alreadyHadAccess =
                deck.getEditors().contains(username) || deck.getMembers().contains(username);
        if (!alreadyHadAccess) {
            try {
                dataAccess.addMember(deck.getId(), username);
            } catch (IllegalArgumentException exception) {
                presenter.prepareFailView("Unable to access this deck.");
                return;
            }
        }

        presenter.prepareSuccessView(
                new AccessDeckOutputData(deck.getId(), deck.getName(), alreadyHadAccess));
    }
}
