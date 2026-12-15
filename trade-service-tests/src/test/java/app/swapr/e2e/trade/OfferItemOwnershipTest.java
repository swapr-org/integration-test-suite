package app.swapr.e2e.trade;

import static org.hamcrest.Matchers.contains;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.List;
import org.junit.jupiter.api.Test;

class OfferItemOwnershipTest {

  @Test
  void offeringAnotherUsersItemAsYourOwnIsRejected() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    String a1 = Listings.create(a, "Chalk bag");
    String b1 = Listings.create(b, "Rope");
    String b2 = Listings.create(b, "Helmet");

    Offers.create(a, b1, List.of(a1, b2), List.of())
        .then()
        .statusCode(409)
        .body("itemIds", contains(b2));
  }

  @Test
  void requestingAnItemThatIsNotTheTargetOwnersIsRejected() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    TestUser c = TestUsers.create();
    String a1 = Listings.create(a, "Chalk bag");
    String a2 = Listings.create(a, "Harness");
    String b1 = Listings.create(b, "Rope");
    String c1 = Listings.create(c, "Helmet");

    Offers.create(a, b1, List.of(a1), List.of(a2))
        .then()
        .statusCode(409)
        .body("itemIds", contains(a2));

    Offers.create(a, b1, List.of(a1), List.of(c1))
        .then()
        .statusCode(409)
        .body("itemIds", contains(c1));
  }
}
