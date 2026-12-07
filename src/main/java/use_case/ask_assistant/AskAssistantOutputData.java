package use_case.ask_assistant;

public class AskAssistantOutputData {
  private final String answer;

  public AskAssistantOutputData(String answer) {
    this.answer = answer;
  }

  public String getAnswer() {
    return answer;
  }
}
