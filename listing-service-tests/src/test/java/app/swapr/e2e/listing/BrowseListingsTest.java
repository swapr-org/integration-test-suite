package app.swapr.e2e.listing;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import io.restassured.path.json.JsonPath;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class BrowseListingsTest {

  private static final String BOULDERING = Listings.LEAF_CATEGORY_ID;
  private static final String CLIMBING = Listings.NON_LEAF_CATEGORY_ID;

  @Test
  void browseReturnsListingsWithinRadiusNearestFirst() {
    TestUser seller = TestUsers.create();
    TestUser viewer = TestUsers.create();
    Centre centre = Centre.random();
    String thirty = centre.create(seller, "Thirty", 30, BOULDERING);
    String three = centre.create(seller, "Three", 3, BOULDERING);
    String ten = centre.create(seller, "Ten", 10, BOULDERING);
    String eighty = centre.create(seller, "Eighty", 80, BOULDERING);

    List<Map<String, Object>> items = Listings.browse(viewer, centre.browseParams(50))
        .statusCode(200)
        .extract()
        .jsonPath()
        .getList("items");

    List<String> ids = ids(items);
    assertTrue(!ids.contains(eighty), "The listing 80 km away was returned");
    List<Map<String, Object>> own = items.stream()
        .filter(item -> List.of(three, ten, thirty).contains(item.get("id")))
        .toList();
    assertEquals(List.of(three, ten, thirty), ids(own));
    assertWithinOne(3, own.get(0));
    assertWithinOne(10, own.get(1));
    assertWithinOne(30, own.get(2));
  }

  @Test
  void resultsShowCityAndDistanceButNoValueBandStatusOrLocation() {
    TestUser seller = TestUsers.create();
    TestUser viewer = TestUsers.create();
    Centre centre = Centre.random();
    String id = centre.create(seller, "Chalk bag", 3, BOULDERING);

    Listings.browse(viewer, centre.browseParams(50))
        .statusCode(200)
        .body("items.find { it.id == '" + id + "' }.city.name", equalTo("Open Ocean"))
        .body("items.find { it.id == '" + id + "' }.city.region", equalTo("Pacific"))
        .body("items.find { it.id == '" + id + "' }.city.countryCode", equalTo("CH"))
        .body("items.find { it.id == '" + id + "' }.distanceKm", notNullValue())
        .body("items.find { it.id == '" + id + "' }", not(hasKey("valueBand")))
        .body("items.find { it.id == '" + id + "' }", not(hasKey("status")))
        .body("items.find { it.id == '" + id + "' }", not(hasKey("latitude")))
        .body("items.find { it.id == '" + id + "' }", not(hasKey("longitude")))
        .body("items.find { it.id == '" + id + "' }", not(hasKey("location")))
        .body("items.find { it.id == '" + id + "' }.city", not(hasKey("latitude")))
        .body("items.find { it.id == '" + id + "' }.city", not(hasKey("longitude")));
  }

  @Test
  void ownAndWithdrawnListingsAreExcluded() {
    TestUser seller = TestUsers.create();
    TestUser viewer = TestUsers.create();
    Centre centre = Centre.random();
    String kept = centre.create(seller, "Kept", 3, BOULDERING);
    String withdrawn = centre.create(seller, "Withdrawn", 5, BOULDERING);

    Listings.browse(seller, centre.browseParams(50))
        .statusCode(200)
        .body("items.id", not(hasItem(kept)))
        .body("items.id", not(hasItem(withdrawn)));

    Listings.browse(viewer, centre.browseParams(50))
        .statusCode(200)
        .body("items.id", hasItem(withdrawn));

    Listings.withdraw(seller, withdrawn).statusCode(204);

    Listings.browse(viewer, centre.browseParams(50))
        .statusCode(200)
        .body("items.id", hasItem(kept))
        .body("items.id", not(hasItem(withdrawn)));
  }

  @Test
  void categoryFilterIncludesEverythingBeneathTheCategory() {
    TestUser seller = TestUsers.create();
    TestUser viewer = TestUsers.create();
    Centre centre = Centre.random();
    Taxonomy taxonomy = Taxonomy.fetch(viewer);
    String bouldering = centre.create(seller, "Bouldering", 3, BOULDERING);
    String other = centre.create(seller, "Other leaf", 4, taxonomy.leafOutsideClimbing());

    Map<String, Object> params = centre.browseParams(50);
    params.put("categoryId", CLIMBING);
    List<String> underClimbing = ids(browseItems(viewer, params));
    assertTrue(underClimbing.contains(bouldering), "Bouldering missing under Climbing");
    assertTrue(!underClimbing.contains(other), "Leaf outside Climbing returned under Climbing");

    params.put("categoryId", taxonomy.rootOfClimbing());
    List<String> underRoot = ids(browseItems(viewer, params));
    assertTrue(underRoot.contains(bouldering), "Bouldering missing under its root");
    assertEquals(taxonomy.leafOutsideClimbingSharesRoot(), underRoot.contains(other));

    params.put("categoryId", BOULDERING);
    List<String> underLeaf = ids(browseItems(viewer, params));
    assertTrue(underLeaf.contains(bouldering), "Bouldering missing under itself");
    assertTrue(!underLeaf.contains(other), "Other leaf returned under Bouldering");
  }

  @Test
  void unknownCategoryIsRejectedNamingTheField() {
    TestUser viewer = TestUsers.create();
    Map<String, Object> params = Centre.random().params(50);
    params.put("categoryId", UUID.randomUUID().toString());

    Listings.browse(viewer, params)
        .statusCode(400)
        .body("errors.field", contains("categoryId"));
  }

  @Test
  void browsePagesThroughEveryListingOnceInStableOrder() {
    TestUser seller = TestUsers.create();
    Centre centre = Centre.random();
    List<String> created = new ArrayList<>();
    for (int i = 0; i < 3; i++) {
      created.add(centre.create(seller, "Same point " + i, 0, BOULDERING));
    }
    created.add(centre.create(seller, "Five", 5, BOULDERING));
    created.add(centre.create(seller, "Twelve", 12, BOULDERING));

    Map<String, Object> params = centre.params(50);
    params.put("limit", 2);
    TestUser viewer = TestUsers.create();
    List<Map<String, Object>> all = new ArrayList<>();
    int pages = 0;
    String cursor = null;
    do {
      Map<String, Object> pageParams = new HashMap<>(params);
      if (cursor != null) {
        pageParams.put("cursor", cursor);
      }
      JsonPath page = Listings.browse(viewer, pageParams).statusCode(200).extract().jsonPath();
      List<Map<String, Object>> items = page.getList("items");
      all.addAll(items);
      cursor = page.getString("nextCursor");
      pages++;
      assertTrue(items.size() <= 2, "Page " + pages + " holds " + items.size() + " items" + foreign(all, created));
    } while (cursor != null && pages < 100);

    assertNull(cursor, "Cursor still left after the cap of 100 pages" + foreign(all, created));
    List<Map<String, Object>> own = all.stream()
        .filter(item -> created.contains(item.get("id")))
        .toList();
    assertEquals(created.stream().sorted().toList(), ids(own).stream().sorted().toList(),
        "Created listings not returned exactly once" + foreign(all, created));
    int previous = 0;
    for (Map<String, Object> item : own) {
      int distance = (Integer) item.get("distanceKm");
      assertTrue(distance >= previous,
          "Distances decrease: " + previous + " then " + distance + foreign(all, created));
      previous = distance;
    }
  }

  @Test
  void invalidParametersAreRejectedNamingEachField() {
    TestUser viewer = TestUsers.create();
    Centre centre = Centre.random();

    Map<String, Object> missingLatitude = centre.params(50);
    missingLatitude.remove("latitude");
    assertFlagged(viewer, missingLatitude, "latitude");

    Map<String, Object> badLongitude = centre.params(50);
    badLongitude.put("longitude", 200);
    assertFlagged(viewer, badLongitude, "longitude");

    assertFlagged(viewer, centre.params(0), "radiusKm");
    assertFlagged(viewer, centre.params(101), "radiusKm");

    Map<String, Object> badLimit = centre.params(50);
    badLimit.put("limit", 51);
    assertFlagged(viewer, badLimit, "limit");

    Map<String, Object> badCursor = centre.params(50);
    badCursor.put("cursor", "not-a-cursor!");
    assertFlagged(viewer, badCursor, "cursor");

    Map<String, Object> badCategory = centre.params(50);
    badCategory.put("categoryId", "not-a-uuid");
    assertFlagged(viewer, badCategory, "categoryId");
  }

  @Test
  void browseRequiresSignIn() {
    given()
        .spec(Requests.spec(Service.LISTING_SERVICE))
        .queryParams(Centre.random().params(50))
        .when()
        .get(Listings.BROWSE_PATH)
        .then()
        .statusCode(401);
  }

  private static String foreign(List<Map<String, Object>> items, List<String> createdIds) {
    return items.stream()
        .filter(item -> !createdIds.contains(item.get("id")))
        .map(item -> "\n  id=" + item.get("id") + " ownerId=" + item.get("ownerId") + " title=" + item.get("title")
            + " distanceKm=" + item.get("distanceKm") + " createdAt=" + item.get("createdAt"))
        .collect(Collectors.joining("", "\nFound but not created:", ""));
  }

  private static void assertFlagged(TestUser viewer, Map<String, Object> params, String field) {
    Listings.browse(viewer, params)
        .statusCode(400)
        .body("errors.field", hasItem(field));
  }

  private static List<Map<String, Object>> browseItems(TestUser viewer, Map<String, Object> params) {
    return Listings.browse(viewer, params).statusCode(200).extract().jsonPath().getList("items");
  }

  private static List<String> ids(List<Map<String, Object>> items) {
    return items.stream().map(item -> (String) item.get("id")).toList();
  }

  private static void assertWithinOne(int expectedKm, Map<String, Object> item) {
    int actual = (Integer) item.get("distanceKm");
    assertTrue(Math.abs(actual - expectedKm) <= 1, "distanceKm " + actual + " not within 1 of " + expectedKm);
  }
}
