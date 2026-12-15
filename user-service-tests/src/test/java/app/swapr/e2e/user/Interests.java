package app.swapr.e2e.user;

import static io.restassured.RestAssured.given;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import app.swapr.e2e.TestUser;
import io.restassured.response.ValidatableResponse;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

final class Interests {

  static final String PATH = "/v1/users/me/interests";

  private Interests() {
  }

  record Levels(UUID root, UUID subtopic, UUID leaf) {
  }

  static List<Levels> branches(TestUser user) {
    List<Map<String, Object>> roots = given()
        .spec(Requests.spec(Service.USER_SERVICE, user))
        .when()
        .get("/v1/taxonomy")
        .then()
        .statusCode(200)
        .extract()
        .jsonPath()
        .getList("$");
    List<Levels> branches = new ArrayList<>();
    for (Map<String, Object> root : roots) {
      for (Map<String, Object> subtopic : children(root)) {
        for (Map<String, Object> leaf : children(subtopic)) {
          branches.add(new Levels(id(root), id(subtopic), id(leaf)));
        }
      }
    }
    return branches;
  }

  static ValidatableResponse put(TestUser user, Object categoryIds) {
    return given()
        .spec(Requests.spec(Service.USER_SERVICE, user))
        .body(Map.of("categoryIds", categoryIds))
        .when()
        .put(PATH)
        .then();
  }

  static ValidatableResponse get(TestUser user) {
    return given()
        .spec(Requests.spec(Service.USER_SERVICE, user))
        .when()
        .get(PATH)
        .then();
  }

  static List<String> sorted(UUID... ids) {
    return Arrays.stream(ids).sorted().map(UUID::toString).toList();
  }

  @SuppressWarnings("unchecked")
  private static List<Map<String, Object>> children(Map<String, Object> node) {
    return (List<Map<String, Object>>) node.get("children");
  }

  private static UUID id(Map<String, Object> node) {
    return UUID.fromString((String) node.get("id"));
  }
}
