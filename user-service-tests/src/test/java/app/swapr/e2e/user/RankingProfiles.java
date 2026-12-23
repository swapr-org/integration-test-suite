package app.swapr.e2e.user;

import static io.restassured.RestAssured.given;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import io.restassured.response.ValidatableResponse;
import java.util.Arrays;
import java.util.stream.Collectors;

final class RankingProfiles {

  static final String PATH = "/internal/v1/users";

  private RankingProfiles() {
  }

  static ValidatableResponse get(Object... ids) {
    return given()
        .spec(Requests.internalSpec(Service.USER_SERVICE))
        .queryParam("ids", Arrays.stream(ids).map(Object::toString).collect(Collectors.joining(",")))
        .when()
        .get(PATH)
        .then();
  }

  static ValidatableResponse getWithoutIds() {
    return given()
        .spec(Requests.internalSpec(Service.USER_SERVICE))
        .when()
        .get(PATH)
        .then();
  }
}
