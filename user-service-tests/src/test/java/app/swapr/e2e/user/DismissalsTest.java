package app.swapr.e2e.user;

import static io.restassured.RestAssured.given;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DismissalsTest {

  @Test
  void dismissedListingsAreListedNewestFirstWithTheirTimes() {
    TestUser user = TestUsers.create();
    UUID first = Dismissals.dismiss(user);
    UUID second = Dismissals.dismiss(user);

    var response = Dismissals.list(user)
        .statusCode(200)
        .body("items.listingId", contains(second.toString(), first.toString()))
        .body("items.dismissedAt", hasSize(2))
        .body("nextCursor", nullValue())
        .extract()
        .jsonPath();
    Instant secondAt = Instant.parse(response.getString("items[0].dismissedAt"));
    Instant firstAt = Instant.parse(response.getString("items[1].dismissedAt"));
    assertThat(secondAt.isAfter(firstAt), equalTo(true));
  }

  @Test
  void dismissingTheSameListingAgainKeepsOneEntryAndItsFirstTime() {
    TestUser user = TestUsers.create();
    UUID listingId = Dismissals.dismiss(user);
    String firstAt = Dismissals.list(user).statusCode(200).extract().jsonPath().getString("items[0].dismissedAt");

    Dismissals.put(user, listingId).statusCode(204);

    Dismissals.list(user)
        .statusCode(200)
        .body("items", hasSize(1))
        .body("items[0].listingId", equalTo(listingId.toString()))
        .body("items[0].dismissedAt", equalTo(firstAt));
  }

  @Test
  void undoRemovesTheEntryAndUndoingAnUnknownListingSucceeds() {
    TestUser user = TestUsers.create();
    UUID removed = Dismissals.dismiss(user);
    UUID kept = Dismissals.dismiss(user);

    Dismissals.delete(user, removed).statusCode(204);
    Dismissals.delete(user, UUID.randomUUID()).statusCode(204);

    Dismissals.list(user)
        .statusCode(200)
        .body("items.listingId", contains(kept.toString()));
  }

  @Test
  void freshUserCanDismissAndUserWithNoneHasAnEmptyList() {
    TestUser none = TestUsers.create();
    Dismissals.list(none)
        .statusCode(200)
        .body("items", empty())
        .body("nextCursor", nullValue());

    TestUser fresh = TestUsers.create();
    UUID listingId = Dismissals.dismiss(fresh);

    Dismissals.list(fresh)
        .statusCode(200)
        .body("items.listingId", contains(listingId.toString()));
  }

  @Test
  void twentyOneDismissalsArePagedWithoutOverlap() {
    TestUser user = TestUsers.create();
    Set<String> dismissed = new HashSet<>();
    for (int i = 0; i < 21; i++) {
      dismissed.add(Dismissals.dismiss(user).toString());
    }

    var firstPage = Dismissals.list(user)
        .statusCode(200)
        .body("items", hasSize(20))
        .body("nextCursor", notNullValue())
        .extract()
        .jsonPath();
    List<String> seen = new ArrayList<>(firstPage.getList("items.listingId", String.class));

    var secondPage = Dismissals.list(user, firstPage.getString("nextCursor"))
        .statusCode(200)
        .body("items", hasSize(1))
        .body("nextCursor", nullValue())
        .extract()
        .jsonPath();
    seen.addAll(secondPage.getList("items.listingId", String.class));

    assertThat(seen, hasSize(21));
    assertThat(new HashSet<>(seen), equalTo(dismissed));
  }

  @Test
  void internalEndpointReturnsExactlyTheUsersDismissedIdsAndReflectsUndo() {
    TestUser user = TestUsers.create();
    UUID first = Dismissals.dismiss(user);
    UUID second = Dismissals.dismiss(user);

    Dismissals.internal(user.id())
        .statusCode(200)
        .body("listingIds", containsInAnyOrder(first.toString(), second.toString()));

    Dismissals.delete(user, first).statusCode(204);

    Dismissals.internal(user.id())
        .statusCode(200)
        .body("listingIds", contains(second.toString()));

    Dismissals.internal(UUID.randomUUID())
        .statusCode(200)
        .body("listingIds", empty());
  }

  @Test
  void dismissalsAreInvisibleToAndUnchangeableByAnotherUser() {
    TestUser owner = TestUsers.create();
    TestUser other = TestUsers.create();
    UUID listingId = Dismissals.dismiss(owner);

    Dismissals.list(other)
        .statusCode(200)
        .body("items", empty());
    Dismissals.internal(other.id())
        .statusCode(200)
        .body("listingIds", empty());

    Dismissals.delete(other, listingId).statusCode(204);

    Dismissals.list(owner)
        .statusCode(200)
        .body("items.listingId", contains(listingId.toString()));
    Dismissals.internal(owner.id())
        .statusCode(200)
        .body("listingIds", contains(listingId.toString()));
  }

  @Test
  void deletingMyProfileRemovesMyDismissals() {
    TestUser user = TestUsers.create();
    Dismissals.dismiss(user);

    given()
        .spec(Requests.spec(Service.USER_SERVICE, user))
        .when()
        .delete("/v1/users/me")
        .then()
        .statusCode(204);

    Dismissals.internal(user.id())
        .statusCode(200)
        .body("listingIds", empty());
  }
}
