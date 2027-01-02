package app.swapr.e2e.listing;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import io.restassured.path.json.JsonPath;
import io.restassured.response.ValidatableResponse;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class UserListingsTest {

  @Test
  void anotherUserSeesOnlyTheOwnersAvailableListingsNewestFirstInThePublicView() {
    TestUser owner = TestUsers.create();
    TestUser other = TestUsers.create();
    final String first = Listings.createId(owner, "First");
    String withdrawn = Listings.createId(owner, "Withdrawn");
    final String second = Listings.createId(owner, "Second");
    String traded = Listings.createId(owner, "Traded");
    final String third = Listings.createId(owner, "Third");
    Listings.createId(other, "Not the owner's");
    Listings.withdraw(owner, withdrawn).statusCode(204);
    Trades.trade(UUID.randomUUID(), List.of(traded)).then().statusCode(204);

    TestUser viewer = TestUsers.create();

    ValidatableResponse response = Listings.ofUser(viewer, owner.id(), Map.of())
        .statusCode(200)
        .body("items.id", contains(third, second, first))
        .body("items.title", contains("Third", "Second", "First"))
        .body("nextCursor", nullValue());
    assertPublicView(response, owner);
  }

  @Test
  void pagingReturnsEveryAvailableListingOnceNewestFirst() {
    TestUser owner = TestUsers.create();
    TestUser viewer = TestUsers.create();
    List<String> newestFirst = new ArrayList<>();
    for (int i = 0; i < 5; i++) {
      newestFirst.addFirst(Listings.createId(owner, "Listing " + i));
    }

    List<String> returned = new ArrayList<>();
    int pages = 0;
    String cursor = null;
    do {
      Map<String, Object> params = new HashMap<>();
      params.put("limit", 2);
      if (cursor != null) {
        params.put("cursor", cursor);
      }
      JsonPath page = Listings.ofUser(viewer, owner.id(), params).statusCode(200).extract().jsonPath();
      List<String> ids = page.getList("items.id");
      assertTrue(ids.size() <= 2, "Page holds " + ids.size() + " items");
      returned.addAll(ids);
      cursor = page.getString("nextCursor");
      pages++;
    } while (cursor != null && pages < 5);

    assertNull(cursor, "Cursor still left after " + pages + " pages");
    assertEquals(newestFirst, returned);
  }

  @Test
  void ownerAskingForTheirOwnListingsGetsThePublicView() {
    TestUser owner = TestUsers.create();
    String id = Listings.createId(owner, "Chalk bag");

    ValidatableResponse response = Listings.ofUser(owner, owner.id(), Map.of())
        .statusCode(200)
        .body("items.id", contains(id));
    assertPublicView(response, owner);
  }

  @Test
  void userWithoutListingsGivesAnEmptyPage() {
    TestUser viewer = TestUsers.create();

    Listings.ofUser(viewer, UUID.randomUUID(), Map.of())
        .statusCode(200)
        .body("items", empty())
        .body("nextCursor", nullValue());
  }

  @Test
  void invalidLimitAndCursorAreRejectedNamingBothFields() {
    TestUser viewer = TestUsers.create();

    Listings.ofUser(viewer, UUID.randomUUID(), Map.of("limit", 0, "cursor", "not-a-cursor!"))
        .statusCode(400)
        .body("errors.field", containsInAnyOrder("limit", "cursor"));
  }

  @Test
  void userListingsRequireSignIn() {
    given()
        .spec(Requests.spec(Service.LISTING_SERVICE))
        .when()
        .get(Listings.USER_LISTINGS_PATH, UUID.randomUUID())
        .then()
        .statusCode(401);
  }

  private static void assertPublicView(ValidatableResponse response, TestUser owner) {
    response
        .body("items.ownerId", everyItem(equalTo(owner.id().toString())))
        .body("items", everyItem(not(hasKey("valueBand"))))
        .body("items", everyItem(not(hasKey("status"))))
        .body("items", everyItem(hasKey("distanceKm")))
        .body("items.distanceKm", everyItem(nullValue()));
  }
}
