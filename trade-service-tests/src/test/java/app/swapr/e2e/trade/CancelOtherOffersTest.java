package app.swapr.e2e.trade;

import static org.hamcrest.Matchers.equalTo;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.List;
import org.junit.jupiter.api.Test;

class CancelOtherOffersTest {

  @Test
  void acceptCancelsOtherPendingOffersSharingAnyOfTheItems() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    TestUser c = TestUsers.create();
    String a1 = Listings.create(a, "Chalk bag");
    String b1 = Listings.create(b, "Rope");
    String b2 = Listings.create(b, "Harness");
    String c1 = Listings.create(c, "Helmet");
    String c2 = Listings.create(c, "Carabiners");
    String accepted = Offers.createId(a, b1, List.of(a1), List.of());
    String sharingOfferedItem = Offers.createId(a, c1, List.of(a1), List.of());
    String sharingRequestedItem = Offers.createId(c, b1, List.of(c1), List.of());
    String unrelated = Offers.createId(c, b2, List.of(c2), List.of());

    Offers.accept(b, accepted).statusCode(200);

    Offers.get(a, sharingOfferedItem).statusCode(200).body("status", equalTo("CANCELLED"));
    Offers.get(c, sharingRequestedItem).statusCode(200).body("status", equalTo("CANCELLED"));
    Offers.get(c, unrelated).statusCode(200).body("status", equalTo("PENDING"));
  }
}
