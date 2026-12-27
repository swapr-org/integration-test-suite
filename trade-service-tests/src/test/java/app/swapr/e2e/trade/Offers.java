package app.swapr.e2e.trade;

import static io.restassured.RestAssured.given;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import app.swapr.e2e.TestUser;
import io.restassured.response.Response;
import io.restassured.response.ValidatableResponse;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class Offers {

  private static final String OFFER_PATH = "/v1/offers/{id}";

  private Offers() {
  }

  static Response create(TestUser user, String listingId, List<String> offered, List<String> additional) {
    Map<String, Object> body = new HashMap<>();
    body.put("listingId", listingId);
    body.put("offeredItemIds", offered);
    body.put("additionalItemIds", additional);
    return given()
        .spec(Requests.spec(Service.TRADE_SERVICE, user))
        .body(body)
        .when()
        .post("/v1/offers");
  }

  static String createId(TestUser user, String listingId, List<String> offered, List<String> additional) {
    return create(user, listingId, offered, additional)
        .then()
        .statusCode(201)
        .extract()
        .path("id");
  }

  static ValidatableResponse get(TestUser user, String id) {
    return given()
        .spec(Requests.spec(Service.TRADE_SERVICE, user))
        .when()
        .get(OFFER_PATH, id)
        .then();
  }

  static ValidatableResponse sent(TestUser user, Map<String, Object> queryParams) {
    return page(user, "/v1/offers/sent", queryParams);
  }

  static ValidatableResponse received(TestUser user, Map<String, Object> queryParams) {
    return page(user, "/v1/offers/received", queryParams);
  }

  static ValidatableResponse accept(TestUser user, String id) {
    return action(user, "/v1/offers/{id}/accept", id);
  }

  static ValidatableResponse decline(TestUser user, String id) {
    return action(user, "/v1/offers/{id}/decline", id);
  }

  static ValidatableResponse withdraw(TestUser user, String id) {
    return action(user, "/v1/offers/{id}/withdraw", id);
  }

  private static ValidatableResponse action(TestUser user, String path, String id) {
    return given()
        .spec(Requests.spec(Service.TRADE_SERVICE, user))
        .when()
        .post(path, id)
        .then();
  }

  private static ValidatableResponse page(TestUser user, String path, Map<String, Object> queryParams) {
    return given()
        .spec(Requests.spec(Service.TRADE_SERVICE, user))
        .queryParams(queryParams)
        .when()
        .get(path)
        .then();
  }
}
