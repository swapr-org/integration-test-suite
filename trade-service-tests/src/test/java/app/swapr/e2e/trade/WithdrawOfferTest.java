package app.swapr.e2e.trade;

import static org.hamcrest.Matchers.equalTo;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.List;
import org.junit.jupiter.api.Test;

class WithdrawOfferTest {

  @Test
  void offererWithdrawsPendingOfferAndOthersAreRefused() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    TestUser c = TestUsers.create();
    String a1 = Listings.create(a, "Chalk bag");
    String b1 = Listings.create(b, "Rope");
    String id = Offers.createId(a, b1, List.of(a1), List.of());

    Offers.withdraw(b, id).statusCode(403);
    Offers.withdraw(c, id).statusCode(404);

    Offers.withdraw(a, id).statusCode(200).body("status", equalTo("WITHDRAWN"));
    Offers.get(a, id).statusCode(200).body("status", equalTo("WITHDRAWN"));
    Offers.get(b, id).statusCode(200).body("status", equalTo("WITHDRAWN"));

    Offers.withdraw(a, id).statusCode(409);
  }
}
