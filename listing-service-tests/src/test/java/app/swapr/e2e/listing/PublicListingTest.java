package app.swapr.e2e.listing;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import io.restassured.response.ValidatableResponse;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PublicListingTest {

  @Test
  void anotherUserSeesThePublicViewWithoutValueBandStatusOrCoordinates() {
    TestUser owner = TestUsers.create();
    TestUser viewer = TestUsers.create();
    String id = Listings.createId(owner, "Chalk bag");

    ValidatableResponse response = Listings.get(viewer, id)
        .statusCode(200)
        .body("id", equalTo(id))
        .body("ownerId", equalTo(owner.id().toString()))
        .body("title", equalTo("Chalk bag"))
        .body("categoryId", equalTo(Listings.LEAF_CATEGORY_ID))
        .body("condition", equalTo("GOOD"))
        .body("city.name", equalTo("Zürich"))
        .body("$", not(hasKey("valueBand")))
        .body("$", not(hasKey("status")))
        .body("$", hasKey("distanceKm"))
        .body("distanceKm", nullValue());
    Listings.assertNoCoordinates(response);
  }

  @Test
  void listingOpenedFromTheViewersPointShowsTheSameDistanceAsBrowse() {
    TestUser owner = TestUsers.create();
    TestUser viewer = TestUsers.create();
    Centre centre = Centre.random();
    String id = centre.create(owner, "Ten", 10, Listings.LEAF_CATEGORY_ID);
    Map<String, Object> point = Map.of("latitude", centre.latitude(), "longitude", centre.longitude());

    int browsed = Listings.browse(viewer, centre.browseParams(50))
        .statusCode(200)
        .extract()
        .path("items.find { it.id == '" + id + "' }.distanceKm");
    ValidatableResponse response = Listings.get(viewer, id, point).statusCode(200);
    int distance = response.extract().path("distanceKm");

    assertTrue(Math.abs(distance - 10) <= 1, "distanceKm " + distance + " not within 1 of 10");
    assertEquals(browsed, distance);
    Listings.assertNoCoordinates(response);
  }

  @Test
  void listingOpenedWithAnIncompleteOrInvalidPointIsRejectedNamingTheField() {
    TestUser owner = TestUsers.create();
    TestUser viewer = TestUsers.create();
    String id = Listings.createId(owner, "Chalk bag");

    assertFlagged(viewer, id, Map.of("latitude", 47.3769), "longitude");
    assertFlagged(viewer, id, Map.of("longitude", 8.5417), "latitude");
    assertFlagged(viewer, id, Map.of("latitude", 91, "longitude", 8.5417), "latitude");
    assertFlagged(viewer, id, Map.of("latitude", 47.3769, "longitude", "east"), "longitude");
  }

  private static void assertFlagged(TestUser viewer, String id, Map<String, Object> point, String field) {
    Listings.get(viewer, id, point)
        .statusCode(400)
        .body("errors.field", contains(field));
  }
}
