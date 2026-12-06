package interface_adapter.ask_assistant;

import use_case.ask_assistant.AskAssistantOutputBoundary;
import use_case.ask_assistant.AskAssistantOutputData;
import use_case.ask_assistant.AskAssistantOptionsOutputData;

import java.util.ArrayList;
import java.util.List;

public class AskAssistantPresenter implements AskAssistantOutputBoundary {
  private final AskAssistantViewModel viewModel;

  public AskAssistantPresenter(AskAssistantViewModel viewModel) {
    this.viewModel = viewModel;
  }

  @Override
  public void prepareThinkingView(String prompt) {
    viewModel.addMessage(new ChatBubble(ChatBubble.Role.USER, prompt));
    viewModel.setWaiting(true);
  }

  @Override
  public void prepareSuccessView(AskAssistantOutputData outputData) {
    viewModel.addMessage(new ChatBubble(ChatBubble.Role.ASSISTANT, outputData.getAnswer()));
    viewModel.setWaiting(false);
  }

  @Override
  public void prepareFailView(String error) {
    viewModel.addMessage(new ChatBubble(ChatBubble.Role.ERROR, error));
    viewModel.setWaiting(false);
  }

  @Override
  public void prepareNewChatView() {
    viewModel.clear();
  }

  @Override
  public void prepareOptionsView(AskAssistantOptionsOutputData outputData) {
    final List<AskAssistantViewModel.OptionInfo> options = new ArrayList<>();
    for (AskAssistantOptionsOutputData.Option option : outputData.getOptions()) {
      options.add(
          new AskAssistantViewModel.OptionInfo(
              option.getId(), option.getName(), option.getCardCount()));
    }
    viewModel.setOptions(options);
  }
}
