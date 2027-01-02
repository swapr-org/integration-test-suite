package app.swapr.e2e.trade;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.fail;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import app.swapr.e2e.TestUser;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;

final class OfferMessages {

  static final String MADE = "Offer made.";
  static final String WITHDRAWN = "Offer withdrawn.";
  static final String ACCEPTED = "Offer accepted.";
  static final String DECLINED = "Offer declined.";
  static final String CANCELLED = "Offer cancelled because an item is no longer available.";
  static final String INVALID = "Offer is no longer valid because an item is no longer available.";

  private static final Duration TIMEOUT = Duration.ofSeconds(120);
  private static final Duration INTERVAL = Duration.ofSeconds(1);

  private OfferMessages() {
  }

  record Message(String type, String senderId, String offerId, String body) {

    static Message system(String offerId, String body) {
      return new Message("SYSTEM", null, offerId, body);
    }
  }

  static List<Message> await(
      TestUser reader, String listingId, TestUser owner, TestUser interestedUser, int count) {
    Instant deadline = Instant.now().plus(TIMEOUT);
    List<Message> messages = read(reader, listingId, owner, interestedUser);
    while (messages.size() < count) {
      if (Instant.now().isAfter(deadline)) {
        fail("Expected " + count + " messages about listing " + listingId + " within " + TIMEOUT
            + ", got " + messages);
      }
      pause();
      messages = read(reader, listingId, owner, interestedUser);
    }
    return messages;
  }

  private static List<Message> read(
      TestUser reader, String listingId, TestUser owner, TestUser interestedUser) {
    List<Map<String, String>> conversations = items(reader, "/v1/conversations");
    return conversations.stream()
        .filter(conversation -> listingId.equals(conversation.get("listingId"))
            && owner.id().toString().equals(conversation.get("ownerId"))
            && interestedUser.id().toString().equals(conversation.get("interestedUserId")))
        .findFirst()
        .map(conversation -> items(reader, "/v1/conversations/" + conversation.get("id") + "/messages")
            .stream()
            .map(message -> new Message(message.get("type"), message.get("senderId"),
                message.get("offerId"), Objects.requireNonNull(message.get("body"))))
            .toList())
        .orElse(List.of());
  }

  private static List<Map<String, String>> items(TestUser reader, String path) {
    return given()
        .spec(Requests.spec(Service.CHAT_SERVICE, reader))
        .when()
        .get(path)
        .then()
        .statusCode(200)
        .extract()
        .path("items");
  }

  private static void pause() {
    try {
      Thread.sleep(INTERVAL);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted while waiting for offer messages", e);
    }
  }
}
