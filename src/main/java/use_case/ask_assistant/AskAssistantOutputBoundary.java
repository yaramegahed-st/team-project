package use_case.ask_assistant;

public interface AskAssistantOutputBoundary {
  /**
   * The question was accepted and the assistant is working on it.
   */
  void prepareThinkingView(String prompt);

  void prepareSuccessView(AskAssistantOutputData outputData);

  void prepareFailView(String error);

  /**
   * The conversation was cleared.
   */
  void prepareNewChatView();

  /**
   * The things the user can choose to ask about.
   */
  void prepareOptionsView(AskAssistantOptionsOutputData outputData);
}
