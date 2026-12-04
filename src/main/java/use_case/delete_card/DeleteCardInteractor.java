package use_case.delete_card;

import use_case.access_deck.DeckPermissionAccess;
import use_case.access_deck.DeckPermissionException;
import use_case.session.CurrentUserAccess;

public class DeleteCardInteractor implements DeleteCardInputBoundary {
    private final DeleteCardDataAccessInterface dataAccess;
    private final DeleteCardOutputBoundary presenter;
    private final CurrentUserAccess currentUserAccess;
    private final DeckPermissionAccess deckPermissionAccess;

    public DeleteCardInteractor(
            DeleteCardDataAccessInterface dataAccess,
            DeleteCardOutputBoundary presenter,
            CurrentUserAccess currentUserAccess,
            DeckPermissionAccess deckPermissionAccess) {
        this.dataAccess = dataAccess;
        this.presenter = presenter;
        this.currentUserAccess = currentUserAccess;
        this.deckPermissionAccess = deckPermissionAccess;
    }

    @Override
    public void execute(DeleteCardInputData inputData) {
        String username = currentUserAccess.getCurrentUserName();
        if (username == null || username.isBlank()) {
            presenter.prepareFailView("Please sign in before deleting cards.");
            return;
        }

        if (!dataAccess.deckExists(inputData.getDeckId())) {
            presenter.prepareFailView("Deck does not exist.");
            return;
        }

        if (!deckPermissionAccess.canEditDeck(inputData.getDeckId(), username)) {
            presenter.prepareFailView("You do not have permission to edit this deck.");
            return;
        }

        if (dataAccess.findCard(inputData.getDeckId(), inputData.getCardId()).isEmpty()) {
            presenter.prepareFailView("Card does not exist in this deck.");
            return;
        }

        try {
            dataAccess.deleteCard(inputData.getDeckId(), inputData.getCardId(), username);
        } catch (DeckPermissionException exception) {
            presenter.prepareFailView(exception.getMessage());
            return;
        } catch (DeleteCardDataAccessException exception) {
            presenter.prepareFailView("Unable to delete card.");
            return;
        }

        presenter.prepareSuccessView(
                new DeleteCardOutputData(inputData.getDeckId(), inputData.getCardId()));
    }
}
