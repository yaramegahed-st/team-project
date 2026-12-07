package use_case.session;

/** Tells a use case who is logged in. */
public interface CurrentUserAccess {
  String getCurrentUserName();
}
