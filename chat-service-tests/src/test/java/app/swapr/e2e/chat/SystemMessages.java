package app.swapr.e2e.chat;

import static io.restassured.RestAssured.given;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import app.swapr.e2e.TestUser;
import io.restassured.response.ValidatableResponse;
import java.util.Map;
import java.util.UUID;

final class SystemMessages {

  static final String PATH = "/internal/v1/system-messages";

  private SystemMessages() {
  }

  static Map<String, Object> body(
      String listingId, UUID ownerId, UUID interestedUserId, UUID offerId, String body) {
    return Map.of(
        "listingId", listingId,
        "ownerId", ownerId,
        "interestedUserId", interestedUserId,
        "offerId", offerId,
        "body", body);
  }

  static ValidatableResponse post(Map<String, Object> body) {
    return given()
        .spec(Requests.internalSpec(Service.CHAT_SERVICE))
        .body(body)
        .when()
        .post(PATH)
        .then();
  }

  static ValidatableResponse post(
      String listingId, TestUser owner, TestUser interestedUser, UUID offerId, String body) {
    return post(body(listingId, owner.id(), interestedUser.id(), offerId, body));
  }
}
