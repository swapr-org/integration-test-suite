package app.swapr.e2e.trade;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ViewOffersTest {

  @Test
  void bothPartiesCanViewTheOfferAndThirdUserCannot() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    TestUser c = TestUsers.create();
    String a1 = Listings.create(a, "Chalk bag");
    String b1 = Listings.create(b, "Rope");
    String id = Offers.createId(a, b1, List.of(a1), List.of());

    Offers.get(a, id).statusCode(200).body("id", equalTo(id)).body("status", equalTo("PENDING"));
    Offers.get(b, id).statusCode(200).body("id", equalTo(id)).body("status", equalTo("PENDING"));
    Offers.get(c, id).statusCode(404);
  }

  @Test
  void sentAndReceivedListOffersNewestFirstAndPage() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    String a1 = Listings.create(a, "Chalk bag");
    String b1 = Listings.create(b, "Rope");
    String b2 = Listings.create(b, "Helmet");
    String first = Offers.createId(a, b1, List.of(a1), List.of());
    String second = Offers.createId(a, b2, List.of(a1), List.of());

    Offers.sent(a, Map.of()).statusCode(200).body("items.id", contains(second, first)).body("nextCursor", nullValue());
    Offers.received(b, Map.of()).statusCode(200).body("items.id", contains(second, first));
    Offers.received(a, Map.of()).statusCode(200).body("items", empty());
    Offers.sent(b, Map.of()).statusCode(200).body("items", empty());

    String cursor = Offers.sent(a, Map.of("limit", 1))
        .statusCode(200)
        .body("items.id", contains(second))
        .body("nextCursor", notNullValue())
        .extract()
        .path("nextCursor");

    Offers.sent(a, Map.of("limit", 1, "cursor", cursor))
        .statusCode(200)
        .body("items.id", contains(first))
        .body("nextCursor", nullValue());
  }
}
