package app.swapr.e2e.trade;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.List;
import org.junit.jupiter.api.Test;

class DeclineOfferTest {

  @Test
  void onlyTheListingOwnerDeclinesAndDeclinedOfferCannotBeAccepted() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    TestUser c = TestUsers.create();
    String a1 = Listings.create(a, "Chalk bag");
    String b1 = Listings.create(b, "Rope");
    String id = Offers.createId(a, b1, List.of(a1), List.of());

    Offers.decline(a, id).statusCode(403);
    Offers.decline(c, id).statusCode(404);

    Offers.decline(b, id).statusCode(200).body("status", equalTo("DECLINED"));

    Offers.accept(b, id).statusCode(409).body("itemIds", nullValue());
    Offers.get(b, id).statusCode(200).body("status", equalTo("DECLINED"));
    Listings.get(a, a1).statusCode(200).body("status", equalTo("AVAILABLE"));
    Listings.get(b, b1).statusCode(200).body("status", equalTo("AVAILABLE"));
  }
}
