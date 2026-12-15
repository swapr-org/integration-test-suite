package app.swapr.e2e.trade;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.List;
import org.junit.jupiter.api.Test;

class SharedItemsTest {

  @Test
  void theSameItemCanBeInSeveralPendingOffers() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    TestUser c = TestUsers.create();
    String a1 = Listings.create(a, "Chalk bag");
    String c1 = Listings.create(c, "Helmet");
    String b1 = Listings.create(b, "Rope");
    String b2 = Listings.create(b, "Harness");
    String b3 = Listings.create(b, "Carabiners");

    Offers.create(a, b1, List.of(a1), List.of()).then().statusCode(201);
    Offers.create(a, b2, List.of(a1), List.of()).then().statusCode(201);

    Offers.create(a, b3, List.of(a1), List.of(b1)).then().statusCode(201);
    Offers.create(c, b1, List.of(c1), List.of(b3)).then().statusCode(201);
    Offers.create(c, b3, List.of(c1), List.of()).then().statusCode(201);
  }
}
