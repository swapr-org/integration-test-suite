package app.swapr.e2e.listing;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MyListingsTest {

  @Test
  void myListingsAreOwnNewestFirstAndPagedWithoutRepeats() {
    TestUser owner = TestUsers.create();
    TestUser other = TestUsers.create();
    Listings.createId(owner, "First");
    Listings.createId(owner, "Second");
    String third = Listings.createId(owner, "Third");
    Listings.createId(other, "Not mine");
    Listings.withdraw(owner, third).statusCode(204);

    Listings.mine(owner, Map.of())
        .statusCode(200)
        .body("items.title", contains("Third", "Second", "First"))
        .body("items.status", contains("WITHDRAWN", "AVAILABLE", "AVAILABLE"))
        .body("nextCursor", nullValue());

    String cursor = Listings.mine(owner, Map.of("limit", 2))
        .statusCode(200)
        .body("items.title", contains("Third", "Second"))
        .body("nextCursor", notNullValue())
        .extract()
        .path("nextCursor");

    Listings.mine(owner, Map.of("limit", 2, "cursor", cursor))
        .statusCode(200)
        .body("items.title", contains("First"))
        .body("nextCursor", nullValue());
  }

  @Test
  void userWithoutListingsGetsAnEmptyList() {
    TestUser user = TestUsers.create();

    Listings.mine(user, Map.of())
        .statusCode(200)
        .body("items", empty())
        .body("nextCursor", nullValue());
  }

  @Test
  void limitBelowOneIsRejectedNamingTheField() {
    TestUser user = TestUsers.create();

    Listings.mine(user, Map.of("limit", 0))
        .statusCode(400)
        .body("errors.field", contains("limit"))
        .body("status", equalTo(400));
  }
}
