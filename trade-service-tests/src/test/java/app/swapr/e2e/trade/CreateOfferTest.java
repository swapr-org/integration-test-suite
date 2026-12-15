package app.swapr.e2e.trade;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.List;
import org.junit.jupiter.api.Test;

class CreateOfferTest {

  @Test
  void offeringTwoItemsForOneListingPlusOneAdditionalItemCreatesPendingOffer() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    String a1 = Listings.create(a, "Chalk bag");
    String a2 = Listings.create(a, "Harness");
    String b1 = Listings.create(b, "Rope");
    String b2 = Listings.create(b, "Helmet");

    Offers.create(a, b1, List.of(a1, a2), List.of(b2))
        .then()
        .statusCode(201)
        .header("Location", containsString("/v1/offers/"))
        .body("id", notNullValue())
        .body("status", equalTo("PENDING"))
        .body("offererId", equalTo(a.id().toString()))
        .body("recipientId", equalTo(b.id().toString()))
        .body("listingId", equalTo(b1))
        .body("offeredItemIds", equalTo(List.of(a1, a2)))
        .body("requestedItemIds", equalTo(List.of(b1, b2)));
  }

  @Test
  void offerWithoutAdditionalItemsRequestsOnlyTheTarget() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    String a1 = Listings.create(a, "Chalk bag");
    String b1 = Listings.create(b, "Rope");

    Offers.create(a, b1, List.of(a1), List.of())
        .then()
        .statusCode(201)
        .body("status", equalTo("PENDING"))
        .body("offeredItemIds", equalTo(List.of(a1)))
        .body("requestedItemIds", equalTo(List.of(b1)));
  }
}
