package app.swapr.e2e.trade;

import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CancelOffersForItemsTest {

  @Test
  void cancellingItemsCancelsPendingOffersHoldingThemOnEitherSide() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    TestUser c = TestUsers.create();
    String a1 = Listings.create(a, "Chalk bag");
    String b1 = Listings.create(b, "Rope");
    String b2 = Listings.create(b, "Harness");
    String c1 = Listings.create(c, "Helmet");
    String c2 = Listings.create(c, "Carabiners");
    String holdingOfferedItem = Offers.createId(a, b1, List.of(a1), List.of());
    String holdingRequestedItem = Offers.createId(c, b2, List.of(c1), List.of());
    String unrelated = Offers.createId(c, b1, List.of(c2), List.of());

    OfferCancellations.cancel(List.of(a1, b2)).then().statusCode(204);

    Offers.get(a, holdingOfferedItem).statusCode(200).body("status", equalTo("CANCELLED"));
    Offers.get(c, holdingRequestedItem).statusCode(200).body("status", equalTo("CANCELLED"));
    Offers.get(c, unrelated).statusCode(200).body("status", equalTo("PENDING"));
  }

  @Test
  void cancellingItemsLeavesOffersThatAreNoLongerPendingAsTheyWere() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    String a1 = Listings.create(a, "Chalk bag");
    String b1 = Listings.create(b, "Rope");
    String b2 = Listings.create(b, "Harness");
    String b3 = Listings.create(b, "Helmet");
    String declined = Offers.createId(a, b1, List.of(a1), List.of());
    Offers.decline(b, declined).statusCode(200);
    String withdrawn = Offers.createId(a, b2, List.of(a1), List.of());
    Offers.withdraw(a, withdrawn).statusCode(200);
    String accepted = Offers.createId(a, b3, List.of(a1), List.of());
    Offers.accept(b, accepted).statusCode(200);

    OfferCancellations.cancel(List.of(a1)).then().statusCode(204);

    Offers.get(a, declined).statusCode(200).body("status", equalTo("DECLINED"));
    Offers.get(a, withdrawn).statusCode(200).body("status", equalTo("WITHDRAWN"));
    Offers.get(a, accepted).statusCode(200).body("status", equalTo("ACCEPTED"));
  }

  @Test
  void repeatingCancelHasNoFurtherEffect() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    String a1 = Listings.create(a, "Chalk bag");
    String b1 = Listings.create(b, "Rope");
    String id = Offers.createId(a, b1, List.of(a1), List.of());
    OfferCancellations.cancel(List.of(a1)).then().statusCode(204);
    String updatedAt = Offers.get(a, id)
        .statusCode(200)
        .body("status", equalTo("CANCELLED"))
        .extract()
        .path("updatedAt");

    OfferCancellations.cancel(List.of(a1)).then().statusCode(204);

    assertEquals(updatedAt, Offers.get(a, id).statusCode(200).extract().path("updatedAt"));
  }

  @Test
  void cancellingAnUnknownItemSucceeds() {
    OfferCancellations.cancel(List.of(UUID.randomUUID().toString())).then().statusCode(204);
  }
}
