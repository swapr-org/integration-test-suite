package app.swapr.e2e.feed;

import static io.restassured.RestAssured.given;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import app.swapr.e2e.TestUser;
import java.util.List;
import java.util.Map;

record Categories(String siblingLeaf, String otherRootLeaf) {

  static final String INTEREST_LEAF_ID = "29da4654-6335-5625-8f72-24fa03d96697";

  static Categories fetch(TestUser user) {
    List<Map<String, Object>> roots = given()
        .spec(Requests.spec(Service.USER_SERVICE, user))
        .when()
        .get("/v1/taxonomy")
        .then()
        .statusCode(200)
        .extract()
        .jsonPath()
        .getList("$");

    String siblingLeaf = null;
    String otherRootLeaf = null;
    for (Map<String, Object> root : roots) {
      boolean interestRoot = false;
      for (Map<String, Object> subtopic : children(root)) {
        List<String> leaves = children(subtopic).stream().map(leaf -> (String) leaf.get("id")).toList();
        if (leaves.contains(INTEREST_LEAF_ID)) {
          interestRoot = true;
          siblingLeaf = leaves.stream().filter(id -> !INTEREST_LEAF_ID.equals(id)).findFirst().orElse(null);
        }
      }
      if (!interestRoot && otherRootLeaf == null) {
        otherRootLeaf = (String) children(children(root).get(0)).get(0).get("id");
      }
    }
    if (siblingLeaf == null || otherRootLeaf == null) {
      throw new AssertionError("The taxonomy has no sibling leaf or no leaf under another root");
    }
    return new Categories(siblingLeaf, otherRootLeaf);
  }

  @SuppressWarnings("unchecked")
  private static List<Map<String, Object>> children(Map<String, Object> node) {
    return (List<Map<String, Object>>) node.get("children");
  }
}
