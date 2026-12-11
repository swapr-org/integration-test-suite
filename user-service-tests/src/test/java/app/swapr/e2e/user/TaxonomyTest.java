package app.swapr.e2e.user;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import io.restassured.path.json.JsonPath;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TaxonomyTest {

  private static final String PATH = "/v1/taxonomy";
  private static final int MIN_ROOTS = 12;
  private static final int MAX_ROOTS = 18;
  private static final int MAX_CHILDREN = 25;
  private static final int DEPTH = 3;
  private static final Set<String> NODE_FIELDS = Set.of("id", "name", "leaf", "children");
  private static final String BOULDERING_GEAR_ID = "29da4654-6335-5625-8f72-24fa03d96697";

  @Test
  void signedInUserFetchesWellFormedThreeLevelTreeTheSameEveryTime() {
    TestUser user = TestUsers.create();
    String body = fetch(user);
    List<Map<String, Object>> roots = JsonPath.from(body).getList("$");

    assertTrue(roots.size() >= MIN_ROOTS && roots.size() <= MAX_ROOTS,
        "Expected " + MIN_ROOTS + "-" + MAX_ROOTS + " roots, got " + roots.size());
    Set<String> ids = new HashSet<>();
    checkLevel(roots, 1, "root", ids);
    assertEquals(body, fetch(user), "A second call returned a different tree");
  }

  @Test
  void categoryIdsAreStableAcrossEnvironments() {
    List<Map<String, Object>> roots = JsonPath.from(fetch(TestUsers.create())).getList("$");
    Map<String, Object> outdoors = child(roots, "Outdoors");
    Map<String, Object> climbing = child(children(outdoors), "Climbing");
    Map<String, Object> bouldering = child(children(climbing), "Bouldering gear");

    assertEquals(BOULDERING_GEAR_ID, bouldering.get("id"));
    assertEquals(true, bouldering.get("leaf"));
  }

  @Test
  void taxonomyRequiresSignIn() {
    given()
        .spec(Requests.spec(Service.USER_SERVICE))
        .when()
        .get(PATH)
        .then()
        .statusCode(401)
        .contentType(startsWith("application/problem+json"))
        .body("status", equalTo(401));
  }

  private static void checkLevel(List<Map<String, Object>> nodes, int depth, String parent, Set<String> ids) {
    assertTrue(nodes.size() <= MAX_CHILDREN, parent + " has " + nodes.size() + " children");
    Set<String> names = new HashSet<>();
    for (Map<String, Object> node : nodes) {
      assertEquals(NODE_FIELDS, node.keySet(), "Fields of " + node.get("name") + " under " + parent);
      String id = assertInstanceOf(String.class, node.get("id"), "id of " + node.get("name"));
      assertEquals(id, UUID.fromString(id).toString(), "Not a canonical UUID: " + id);
      assertTrue(ids.add(id), "Duplicate ID " + id);
      String name = assertInstanceOf(String.class, node.get("name"), "name of " + id);
      assertFalse(name.isBlank(), "Blank name for " + id);
      assertTrue(names.add(name), "Duplicate sibling name '" + name + "' under " + parent);
      List<Map<String, Object>> children = children(node);
      if (depth < DEPTH) {
        assertEquals(false, node.get("leaf"), name + " at level " + depth + " should not be a leaf");
        assertFalse(children.isEmpty(), name + " at level " + depth + " has no children");
        checkLevel(children, depth + 1, name, ids);
      } else {
        assertEquals(true, node.get("leaf"), name + " at level " + depth + " should be a leaf");
        assertTrue(children.isEmpty(), name + " at level " + depth + " has children");
      }
    }
  }

  @SuppressWarnings("unchecked")
  private static List<Map<String, Object>> children(Map<String, Object> node) {
    return assertInstanceOf(List.class, node.get("children"), "children of " + node.get("name"));
  }

  private static Map<String, Object> child(List<Map<String, Object>> nodes, String name) {
    return nodes.stream()
        .filter(node -> name.equals(node.get("name")))
        .findFirst()
        .orElseThrow(() -> new AssertionError("No category named '" + name + "'"));
  }

  private static String fetch(TestUser user) {
    return given()
        .spec(Requests.spec(Service.USER_SERVICE, user))
        .when()
        .get(PATH)
        .then()
        .statusCode(200)
        .extract()
        .asString();
  }
}
