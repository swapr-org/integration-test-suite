package app.swapr.e2e.trade;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.List;
import org.junit.jupiter.api.Test;

class AcceptOfferTest {

  @Test
  void onlyTheListingOwnerAcceptsAndEveryItemInTheOfferBecomesTraded() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    TestUser c = TestUsers.create();
    String a1 = Listings.create(a, "Chalk bag");
    String a2 = Listings.create(a, "Harness");
    String b1 = Listings.create(b, "Rope");
    String b2 = Listings.create(b, "Helmet");
    String id = Offers.createId(a, b1, List.of(a1, a2), List.of(b2));

    Offers.accept(a, id).statusCode(403);
    Offers.accept(c, id).statusCode(404);

    Offers.accept(b, id).statusCode(200).body("status", equalTo("ACCEPTED"));
    Offers.get(a, id).statusCode(200).body("status", equalTo("ACCEPTED"));
    Offers.get(b, id).statusCode(200).body("status", equalTo("ACCEPTED"));
    Listings.get(a, a1).statusCode(200).body("status", equalTo("TRADED"));
    Listings.get(a, a2).statusCode(200).body("status", equalTo("TRADED"));
    Listings.get(b, b1).statusCode(200).body("status", equalTo("TRADED"));
    Listings.get(b, b2).statusCode(200).body("status", equalTo("TRADED"));

    Offers.accept(b, id).statusCode(409).body("itemIds", nullValue());
    Offers.decline(b, id).statusCode(409).body("itemIds", nullValue());
    Offers.withdraw(a, id).statusCode(409);
  }
}
