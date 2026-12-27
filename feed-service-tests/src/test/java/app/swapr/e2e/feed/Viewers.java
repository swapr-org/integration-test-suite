package app.swapr.e2e.feed;

import static io.restassured.RestAssured.given;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.List;
import java.util.Map;

final class Viewers {

  static final double LATITUDE = -53.16282;
  static final double LONGITUDE = -70.90922;
  static final int RADIUS_KM = 5;

  private static final String CITY_NAME = "Punta Arenas";
  private static final String CITY_COUNTRY = "CL";

  private Viewers() {
  }

  static TestUser create() {
    TestUser viewer = createWithoutInterests();
    given()
        .spec(Requests.spec(Service.USER_SERVICE, viewer))
        .body(Map.of("categoryIds", List.of(Categories.INTEREST_LEAF_ID)))
        .when()
        .put("/v1/users/me/interests")
        .then()
        .statusCode(200);
    return viewer;
  }

  static TestUser createWithoutInterests() {
    TestUser viewer = TestUsers.create();
    List<Map<String, Object>> cities = given()
        .spec(Requests.spec(Service.USER_SERVICE, viewer))
        .queryParam("query", CITY_NAME)
        .when()
        .get("/v1/cities")
        .then()
        .statusCode(200)
        .extract()
        .jsonPath()
        .getList("$");
    Object cityId = cities.stream()
        .filter(city -> CITY_NAME.equals(city.get("name")) && CITY_COUNTRY.equals(city.get("countryCode")))
        .map(city -> city.get("id"))
        .findFirst()
        .orElseThrow(() -> new AssertionError("City search did not return " + CITY_NAME + ": " + cities));
    given()
        .spec(Requests.spec(Service.USER_SERVICE, viewer))
        .body(Map.of("displayName", "Feed viewer", "cityId", cityId, "radiusKm", RADIUS_KM))
        .when()
        .put("/v1/users/me")
        .then()
        .statusCode(200);
    return viewer;
  }

  static void dismiss(TestUser viewer, String listingId) {
    given()
        .spec(Requests.spec(Service.USER_SERVICE, viewer))
        .when()
        .put("/v1/users/me/dismissals/{listingId}", listingId)
        .then()
        .statusCode(204);
  }
}
