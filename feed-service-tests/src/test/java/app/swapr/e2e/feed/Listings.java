package app.swapr.e2e.feed;

import static io.restassured.RestAssured.given;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import app.swapr.e2e.TestUser;
import java.util.List;
import java.util.Map;
import java.util.UUID;

final class Listings {

  private static final double KM_PER_DEGREE = 111.2;

  private Listings() {
  }

  static String create(TestUser user, String title, double kmNorth) {
    return create(user, title, kmNorth, Categories.INTEREST_LEAF_ID);
  }

  static String create(TestUser user, String title, double kmNorth, String categoryId) {
    Map<String, Object> location = Map.of(
        "latitude", Viewers.LATITUDE + kmNorth / KM_PER_DEGREE,
        "longitude", Viewers.LONGITUDE,
        "city", "Punta Arenas",
        "region", "Region of Magallanes",
        "countryCode", "CL");
    Map<String, Object> body = Map.of(
        "title", title,
        "description", "Lightly used, chalk bag included.",
        "categoryId", categoryId,
        "condition", "GOOD",
        "valueBand", "FROM_25_TO_75",
        "location", location);
    return given()
        .spec(Requests.spec(Service.LISTING_SERVICE, user))
        .body(body)
        .when()
        .post("/v1/listings")
        .then()
        .statusCode(201)
        .extract()
        .path("id");
  }

  static void withdraw(TestUser user, String id) {
    given()
        .spec(Requests.spec(Service.LISTING_SERVICE, user))
        .when()
        .delete("/v1/listings/{id}", id)
        .then()
        .statusCode(204);
  }

  static void trade(List<String> itemIds) {
    given()
        .spec(Requests.internalSpec(Service.LISTING_SERVICE))
        .body(Map.of("tradeId", UUID.randomUUID(), "itemIds", itemIds))
        .when()
        .post("/internal/v1/items/trade")
        .then()
        .statusCode(204);
  }
}
