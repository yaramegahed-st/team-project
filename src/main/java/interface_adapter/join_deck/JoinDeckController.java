package interface_adapter.join_deck;

import java.util.function.Supplier;

import use_case.join_deck.JoinDeckInputBoundary;
import use_case.join_deck.JoinDeckInputData;

public class JoinDeckController {
  private final JoinDeckInputBoundary interactor;
  private final Supplier<String> currentUsername;

  public JoinDeckController(JoinDeckInputBoundary interactor, Supplier<String> currentUsername) {
    this.interactor = interactor;
    this.currentUsername = currentUsername;
  }

  public void execute(String permission) {
    interactor.execute(new JoinDeckInputData(currentUsername.get(), permission));
  }
}
