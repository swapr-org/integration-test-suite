package app.swapr.e2e.trade;

import static org.hamcrest.Matchers.contains;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.List;
import org.junit.jupiter.api.Test;

class OfferItemAvailabilityTest {

  @Test
  void withdrawnOfferedItemIsRejected() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    String a1 = Listings.create(a, "Chalk bag");
    String a2 = Listings.create(a, "Harness");
    String b1 = Listings.create(b, "Rope");
    Listings.withdraw(a, a2);

    Offers.create(a, b1, List.of(a1, a2), List.of())
        .then()
        .statusCode(409)
        .body("itemIds", contains(a2));
  }

  @Test
  void withdrawnAdditionalItemIsRejected() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    String a1 = Listings.create(a, "Chalk bag");
    String b1 = Listings.create(b, "Rope");
    String b2 = Listings.create(b, "Helmet");
    Listings.withdraw(b, b2);

    Offers.create(a, b1, List.of(a1), List.of(b2))
        .then()
        .statusCode(409)
        .body("itemIds", contains(b2));
  }

  @Test
  void withdrawnTargetListingIsRejected() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    String a1 = Listings.create(a, "Chalk bag");
    String b1 = Listings.create(b, "Rope");
    Listings.withdraw(b, b1);

    Offers.create(a, b1, List.of(a1), List.of())
        .then()
        .statusCode(409)
        .body("itemIds", contains(b1));
  }
}
