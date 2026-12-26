package app.swapr.e2e.chat;

import static io.restassured.RestAssured.given;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import app.swapr.e2e.TestUser;
import io.restassured.response.ValidatableResponse;
import java.util.HashMap;
import java.util.Map;

final class Conversations {

  static final String CONVERSATION_PATH = "/v1/conversations/{id}";
  static final String MESSAGES_PATH = "/v1/conversations/{id}/messages";

  private Conversations() {
  }

  static ValidatableResponse start(TestUser user, Map<String, Object> body) {
    return given()
        .spec(Requests.spec(Service.CHAT_SERVICE, user))
        .body(body)
        .when()
        .post("/v1/conversations")
        .then();
  }

  static ValidatableResponse start(TestUser user, String listingId) {
    return start(user, Map.of("listingId", listingId));
  }

  static String startId(TestUser user, String listingId) {
    return start(user, listingId).statusCode(201).extract().path("id");
  }

  static ValidatableResponse get(TestUser user, String id) {
    return given()
        .spec(Requests.spec(Service.CHAT_SERVICE, user))
        .when()
        .get(CONVERSATION_PATH, id)
        .then();
  }

  static ValidatableResponse list(TestUser user, Map<String, Object> queryParams) {
    return given()
        .spec(Requests.spec(Service.CHAT_SERVICE, user))
        .queryParams(queryParams)
        .when()
        .get("/v1/conversations")
        .then();
  }

  static ValidatableResponse send(TestUser user, String id, String body) {
    Map<String, Object> request = new HashMap<>();
    request.put("body", body);
    return send(user, id, request);
  }

  static ValidatableResponse send(TestUser user, String id, Map<String, Object> request) {
    return given()
        .spec(Requests.spec(Service.CHAT_SERVICE, user))
        .body(request)
        .when()
        .post(MESSAGES_PATH, id)
        .then();
  }

  static String sendId(TestUser user, String id, String body) {
    return send(user, id, body).statusCode(201).extract().path("id");
  }

  static ValidatableResponse messages(TestUser user, String id, Map<String, Object> queryParams) {
    return given()
        .spec(Requests.spec(Service.CHAT_SERVICE, user))
        .queryParams(queryParams)
        .when()
        .get(MESSAGES_PATH, id)
        .then();
  }
}
