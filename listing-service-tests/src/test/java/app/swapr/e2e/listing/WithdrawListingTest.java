package app.swapr.e2e.listing;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.Map;
import org.junit.jupiter.api.Test;

class WithdrawListingTest {

  @Test
  void withdrawnListingIsHiddenFromOthersButKeptForTheOwner() {
    TestUser owner = TestUsers.create();
    TestUser other = TestUsers.create();
    String id = Listings.createId(owner, "Chalk bag");

    Listings.withdraw(owner, id).statusCode(204);

    Listings.get(other, id).statusCode(404);
    Listings.get(owner, id).statusCode(200).body("status", equalTo("WITHDRAWN"));
    Listings.mine(owner, Map.of())
        .statusCode(200)
        .body("items.findAll { it.id == '" + id + "' }.status", hasItem("WITHDRAWN"));

    Listings.withdraw(owner, id).statusCode(204);
  }
}
