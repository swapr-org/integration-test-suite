package app.swapr.e2e.chat;

import static io.restassured.RestAssured.given;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import app.swapr.e2e.TestUser;
import java.util.HashMap;
import java.util.Map;

final class Listings {

  private static final String LEAF_CATEGORY_ID = "29da4654-6335-5625-8f72-24fa03d96697";

  private Listings() {
  }

  static String create(TestUser owner, String title) {
    Map<String, Object> location = new HashMap<>();
    location.put("latitude", 47.3769);
    location.put("longitude", 8.5417);
    location.put("city", "Zürich");
    location.put("region", "Zürich");
    location.put("countryCode", "CH");
    Map<String, Object> body = new HashMap<>();
    body.put("title", title);
    body.put("description", "Lightly used, chalk bag included.");
    body.put("categoryId", LEAF_CATEGORY_ID);
    body.put("condition", "GOOD");
    body.put("valueBand", "FROM_25_TO_75");
    body.put("location", location);
    return given()
        .spec(Requests.spec(Service.LISTING_SERVICE, owner))
        .body(body)
        .when()
        .post("/v1/listings")
        .then()
        .statusCode(201)
        .extract()
        .path("id");
  }

  static void withdraw(TestUser owner, String id) {
    given()
        .spec(Requests.spec(Service.LISTING_SERVICE, owner))
        .when()
        .delete("/v1/listings/{id}", id)
        .then()
        .statusCode(204);
  }
}
