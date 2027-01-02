package app.swapr.e2e.listing;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import app.swapr.e2e.TestUser;
import io.restassured.response.Response;
import io.restassured.response.ValidatableResponse;
import java.util.HashMap;
import java.util.Map;

final class Listings {

  static final String LEAF_CATEGORY_ID = "29da4654-6335-5625-8f72-24fa03d96697";
  static final String NON_LEAF_CATEGORY_ID = "d87a58c5-9986-5e7d-9b72-5e597c9c0b0c";
  static final String ME_PATH = "/v1/listings/me";
  static final String LISTING_PATH = "/v1/listings/{id}";
  static final String BROWSE_PATH = "/v1/listings";
  static final String USER_LISTINGS_PATH = "/v1/users/{userId}/listings";

  private Listings() {
  }

  static Map<String, Object> location(String city, String region, double latitude, double longitude) {
    Map<String, Object> location = new HashMap<>();
    location.put("latitude", latitude);
    location.put("longitude", longitude);
    location.put("city", city);
    location.put("region", region);
    location.put("countryCode", "CH");
    return location;
  }

  static Map<String, Object> zurich() {
    return location("Zürich", "Zürich", 47.3769, 8.5417);
  }

  static Map<String, Object> body(String title) {
    Map<String, Object> body = new HashMap<>();
    body.put("title", title);
    body.put("description", "Lightly used, chalk bag included.");
    body.put("categoryId", LEAF_CATEGORY_ID);
    body.put("condition", "GOOD");
    body.put("valueBand", "FROM_25_TO_75");
    body.put("location", zurich());
    return body;
  }

  static Map<String, Object> body(String title, double latitude, double longitude, String categoryId) {
    Map<String, Object> body = body(title);
    body.put("categoryId", categoryId);
    body.put("location", location("Open Ocean", "Pacific", latitude, longitude));
    return body;
  }

  static String createIdAt(TestUser user, String title, double latitude, double longitude, String categoryId) {
    return create(user, body(title, latitude, longitude, categoryId))
        .then()
        .statusCode(201)
        .extract()
        .path("id");
  }

  static ValidatableResponse browse(TestUser user, Map<String, Object> queryParams) {
    return given()
        .spec(Requests.spec(Service.LISTING_SERVICE, user))
        .queryParams(queryParams)
        .when()
        .get(BROWSE_PATH)
        .then();
  }

  static Response create(TestUser user, Map<String, Object> body) {
    return given()
        .spec(Requests.spec(Service.LISTING_SERVICE, user))
        .body(body)
        .when()
        .post("/v1/listings");
  }

  static String createId(TestUser user, String title) {
    return create(user, body(title))
        .then()
        .statusCode(201)
        .extract()
        .path("id");
  }

  static ValidatableResponse get(TestUser user, String id) {
    return given()
        .spec(Requests.spec(Service.LISTING_SERVICE, user))
        .when()
        .get(LISTING_PATH, id)
        .then();
  }

  static ValidatableResponse get(TestUser user, String id, Map<String, Object> queryParams) {
    return given()
        .spec(Requests.spec(Service.LISTING_SERVICE, user))
        .queryParams(queryParams)
        .when()
        .get(LISTING_PATH, id)
        .then();
  }

  static ValidatableResponse put(TestUser user, String id, Map<String, Object> body) {
    return given()
        .spec(Requests.spec(Service.LISTING_SERVICE, user))
        .body(body)
        .when()
        .put(LISTING_PATH, id)
        .then();
  }

  static ValidatableResponse withdraw(TestUser user, String id) {
    return given()
        .spec(Requests.spec(Service.LISTING_SERVICE, user))
        .when()
        .delete(LISTING_PATH, id)
        .then();
  }

  static ValidatableResponse mine(TestUser user, Map<String, Object> queryParams) {
    return given()
        .spec(Requests.spec(Service.LISTING_SERVICE, user))
        .queryParams(queryParams)
        .when()
        .get(ME_PATH)
        .then();
  }

  static ValidatableResponse ofUser(TestUser viewer, Object userId, Map<String, Object> queryParams) {
    return given()
        .spec(Requests.spec(Service.LISTING_SERVICE, viewer))
        .queryParams(queryParams)
        .when()
        .get(USER_LISTINGS_PATH, userId)
        .then();
  }

  static void assertNoCoordinates(ValidatableResponse response) {
    response
        .body("$", not(hasKey("location")))
        .body("$", not(hasKey("latitude")))
        .body("$", not(hasKey("longitude")))
        .body("city", not(hasKey("latitude")))
        .body("city", not(hasKey("longitude")));
  }
}
