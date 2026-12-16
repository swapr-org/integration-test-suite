package app.swapr.e2e.trade;

import static org.hamcrest.Matchers.hasItem;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.List;
import org.junit.jupiter.api.Test;

class OfferOwnListingTest {

  @Test
  void offerOnYourOwnListingIsRejectedNamingTheListing() {
    TestUser a = TestUsers.create();
    String a1 = Listings.create(a, "Chalk bag");
    String a2 = Listings.create(a, "Harness");

    Offers.create(a, a2, List.of(a1), List.of())
        .then()
        .statusCode(400)
        .body("errors.field", hasItem("listingId"));
  }
}
