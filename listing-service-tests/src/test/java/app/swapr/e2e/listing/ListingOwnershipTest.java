package app.swapr.e2e.listing;

import static org.hamcrest.Matchers.equalTo;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import org.junit.jupiter.api.Test;

class ListingOwnershipTest {

  @Test
  void anotherUserCannotEditOrWithdrawAnAvailableListing() {
    TestUser owner = TestUsers.create();
    TestUser other = TestUsers.create();
    String id = Listings.createId(owner, "Chalk bag");

    Listings.put(other, id, Listings.body("Hijacked")).statusCode(403);
    Listings.withdraw(other, id).statusCode(403);

    Listings.get(owner, id)
        .statusCode(200)
        .body("title", equalTo("Chalk bag"))
        .body("status", equalTo("AVAILABLE"));
  }
}
