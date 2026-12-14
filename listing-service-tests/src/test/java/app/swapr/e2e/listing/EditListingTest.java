package app.swapr.e2e.listing;

import static org.hamcrest.Matchers.equalTo;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class EditListingTest {

  private static TestUser owner;

  @BeforeAll
  static void createUser() {
    owner = TestUsers.create();
  }

  @Test
  void ownerCanEditAnAvailableListing() {
    Map<String, Object> edit = Listings.body("Chalk bag, brand new");
    edit.put("description", "Never used.");
    edit.put("condition", "NEW");
    edit.put("valueBand", "UNDER_25");
    edit.put("location", Listings.location("Bern", null, 46.948, 7.4474));

    String id = Listings.createId(owner, "Chalk bag");

    Listings.put(owner, id, edit)
        .statusCode(200)
        .body("title", equalTo("Chalk bag, brand new"))
        .body("description", equalTo("Never used."))
        .body("condition", equalTo("NEW"))
        .body("valueBand", equalTo("UNDER_25"))
        .body("city.name", equalTo("Bern"))
        .body("status", equalTo("AVAILABLE"));

    Listings.get(owner, id)
        .statusCode(200)
        .body("title", equalTo("Chalk bag, brand new"))
        .body("description", equalTo("Never used."))
        .body("condition", equalTo("NEW"))
        .body("valueBand", equalTo("UNDER_25"))
        .body("city.name", equalTo("Bern"));
  }

  @Test
  void ownerCannotEditWithdrawnListing() {
    String id = Listings.createId(owner, "Chalk bag");
    Listings.withdraw(owner, id).statusCode(204);

    Listings.put(owner, id, Listings.body("Changed")).statusCode(409);
  }
}
