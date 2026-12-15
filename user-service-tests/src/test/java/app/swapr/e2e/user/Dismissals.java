package app.swapr.e2e.user;

import static io.restassured.RestAssured.given;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import app.swapr.e2e.TestUser;
import io.restassured.response.ValidatableResponse;
import java.util.UUID;

final class Dismissals {

  static final String PATH = "/v1/users/me/dismissals";
  static final String INTERNAL_PATH = "/internal/v1/users/{userId}/dismissals";

  private Dismissals() {
  }

  static ValidatableResponse put(TestUser user, Object listingId) {
    return given()
        .spec(Requests.spec(Service.USER_SERVICE, user))
        .when()
        .put(PATH + "/{listingId}", listingId)
        .then();
  }

  static ValidatableResponse delete(TestUser user, Object listingId) {
    return given()
        .spec(Requests.spec(Service.USER_SERVICE, user))
        .when()
        .delete(PATH + "/{listingId}", listingId)
        .then();
  }

  static ValidatableResponse list(TestUser user) {
    return given()
        .spec(Requests.spec(Service.USER_SERVICE, user))
        .when()
        .get(PATH)
        .then();
  }

  static ValidatableResponse list(TestUser user, String cursor) {
    return given()
        .spec(Requests.spec(Service.USER_SERVICE, user))
        .queryParam("cursor", cursor)
        .when()
        .get(PATH)
        .then();
  }

  static ValidatableResponse internal(Object userId) {
    return given()
        .spec(Requests.internalSpec(Service.USER_SERVICE))
        .when()
        .get(INTERNAL_PATH, userId)
        .then();
  }

  static UUID dismiss(TestUser user) {
    UUID listingId = UUID.randomUUID();
    put(user, listingId).statusCode(204);
    return listingId;
  }
}
