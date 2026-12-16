package app.swapr.e2e.listing;

import static io.restassured.RestAssured.given;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import app.swapr.e2e.TestUser;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

record Taxonomy(String rootOfClimbing, String leafOutsideClimbing, boolean leafOutsideClimbingSharesRoot) {

  static Taxonomy fetch(TestUser user) {
    List<Map<String, Object>> roots = given()
        .spec(Requests.spec(Service.USER_SERVICE, user))
        .when()
        .get("/v1/taxonomy")
        .then()
        .statusCode(200)
        .extract()
        .jsonPath()
        .getList("$");

    Map<String, Object> climbingRoot = roots.stream()
        .filter(root -> find(root, Listings.NON_LEAF_CATEGORY_ID) != null)
        .findFirst()
        .orElseThrow(() -> new AssertionError("Climbing is not in the taxonomy"));
    Map<String, Object> climbing = find(climbingRoot, Listings.NON_LEAF_CATEGORY_ID);

    List<String> climbingLeaves = leaves(climbing);
    String sameRoot = leaves(climbingRoot).stream()
        .filter(id -> !climbingLeaves.contains(id))
        .findFirst()
        .orElse(null);
    if (sameRoot != null) {
      return new Taxonomy((String) climbingRoot.get("id"), sameRoot, true);
    }
    String otherRoot = roots.stream()
        .filter(root -> root != climbingRoot)
        .flatMap(root -> leaves(root).stream())
        .findFirst()
        .orElseThrow(() -> new AssertionError("No leaf outside Climbing"));
    return new Taxonomy((String) climbingRoot.get("id"), otherRoot, false);
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> find(Map<String, Object> node, String id) {
    if (id.equals(node.get("id"))) {
      return node;
    }
    for (Map<String, Object> child : (List<Map<String, Object>>) node.get("children")) {
      Map<String, Object> found = find(child, id);
      if (found != null) {
        return found;
      }
    }
    return null;
  }

  @SuppressWarnings("unchecked")
  private static List<String> leaves(Map<String, Object> node) {
    List<String> leaves = new ArrayList<>();
    if (Boolean.TRUE.equals(node.get("leaf"))) {
      leaves.add((String) node.get("id"));
    }
    for (Map<String, Object> child : (List<Map<String, Object>>) node.get("children")) {
      leaves.addAll(leaves(child));
    }
    return leaves;
  }
}
