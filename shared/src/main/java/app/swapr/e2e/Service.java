package app.swapr.e2e;

import java.util.Optional;

/** The services the suite knows about, each with its QA base URL setting and optional user data deletion. */
public enum Service {

  USER_SERVICE("user-service", "USER_SERVICE_URL", UserDataDeletion.asUser("/v1/users/me")),
  LISTING_SERVICE("listing-service", "LISTING_SERVICE_URL",
      UserDataDeletion.internal("/internal/v1/users/{userId}/listings")),
  TRADE_SERVICE("trade-service", "TRADE_SERVICE_URL",
      UserDataDeletion.internal("/internal/v1/users/{userId}/offers")),
  CHAT_SERVICE("chat-service", "CHAT_SERVICE_URL",
      UserDataDeletion.internal("/internal/v1/users/{userId}/conversations")),
  FEED_SERVICE("feed-service", "FEED_SERVICE_URL", null);

  private final String displayName;
  private final String urlSetting;
  private final UserDataDeletion userDataDeletion;

  Service(String displayName, String urlSetting, UserDataDeletion userDataDeletion) {
    this.displayName = displayName;
    this.urlSetting = urlSetting;
    this.userDataDeletion = userDataDeletion;
  }

  String displayName() {
    return displayName;
  }

  String urlSetting() {
    return urlSetting;
  }

  Optional<UserDataDeletion> userDataDeletion() {
    return Optional.ofNullable(userDataDeletion);
  }

  String baseUrl() {
    return Config.stripTrailingSlash(Config.require(urlSetting));
  }
}
