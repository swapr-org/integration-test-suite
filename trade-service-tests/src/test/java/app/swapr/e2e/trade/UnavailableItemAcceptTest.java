package app.swapr.e2e.trade;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.List;
import org.junit.jupiter.api.Test;

class UnavailableItemAcceptTest {

  @Test
  void acceptWithAnUnavailableItemChangesNoItemAndMakesTheOfferInvalid() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    TestUser c = TestUsers.create();
    String a1 = Listings.create(a, "Chalk bag");
    String a2 = Listings.create(a, "Harness");
    String b1 = Listings.create(b, "Rope");
    String c1 = Listings.create(c, "Helmet");
    String id = Offers.createId(a, b1, List.of(a1, a2), List.of());
    final String sharing = Offers.createId(c, b1, List.of(c1), List.of());
    Listings.trade(List.of(a2));

    Offers.accept(b, id).statusCode(409).body("itemIds", contains(a2));

    Offers.get(b, id).statusCode(200).body("status", equalTo("INVALID"));
    Listings.get(a, a1).statusCode(200).body("status", equalTo("AVAILABLE"));
    Listings.get(b, b1).statusCode(200).body("status", equalTo("AVAILABLE"));
    Offers.get(c, sharing).statusCode(200).body("status", equalTo("PENDING"));
  }
}
