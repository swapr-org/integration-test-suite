package app.swapr.e2e;

/**
 * How a service deletes one user's data: as the user on a public path, or with the internal token on an internal path
 * whose {@code {userId}} placeholder takes the user's ID.
 */
record UserDataDeletion(String path, boolean internal) {

  static UserDataDeletion asUser(String path) {
    return new UserDataDeletion(path, false);
  }

  static UserDataDeletion internal(String path) {
    return new UserDataDeletion(path, true);
  }
}
