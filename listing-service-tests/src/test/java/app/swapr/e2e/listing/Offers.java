package app.swapr.e2e.listing;

import static io.restassured.RestAssured.given;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import app.swapr.e2e.TestUser;
import io.restassured.response.ValidatableResponse;
import java.util.List;
import java.util.Map;

final class Offers {

  private Offers() {
  }

  static String createId(TestUser user, String listingId, String offeredItemId) {
    return given()
        .spec(Requests.spec(Service.TRADE_SERVICE, user))
        .body(Map.of(
            "listingId", listingId,
            "offeredItemIds", List.of(offeredItemId),
            "additionalItemIds", List.of()))
        .when()
        .post("/v1/offers")
        .then()
        .statusCode(201)
        .extract()
        .path("id");
  }

  static ValidatableResponse get(TestUser user, String id) {
    return given()
        .spec(Requests.spec(Service.TRADE_SERVICE, user))
        .when()
        .get("/v1/offers/{id}", id)
        .then();
  }

  static ValidatableResponse decline(TestUser user, String id) {
    return given()
        .spec(Requests.spec(Service.TRADE_SERVICE, user))
        .when()
        .post("/v1/offers/{id}/decline", id)
        .then();
  }
}
