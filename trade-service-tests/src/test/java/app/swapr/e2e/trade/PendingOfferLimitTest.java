package app.swapr.e2e.trade;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.List;
import org.junit.jupiter.api.Test;

class PendingOfferLimitTest {

  @Test
  void secondPendingOfferOnTheSameListingIsRejectedUntilTheFirstIsWithdrawn() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    String a1 = Listings.create(a, "Chalk bag");
    String b1 = Listings.create(b, "Rope");
    String first = Offers.createId(a, b1, List.of(a1), List.of());

    Offers.create(a, b1, List.of(a1), List.of()).then().statusCode(409);

    Offers.withdraw(a, first).statusCode(200);
    Offers.create(a, b1, List.of(a1), List.of()).then().statusCode(201);
  }
}
