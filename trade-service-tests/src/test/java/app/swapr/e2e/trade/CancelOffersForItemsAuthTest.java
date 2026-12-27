package app.swapr.e2e.trade;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CancelOffersForItemsAuthTest {

  @Test
  void usersCannotCancelOffersForItems() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    String a1 = Listings.create(a, "Chalk bag");
    String b1 = Listings.create(b, "Rope");
    String id = Offers.createId(a, b1, List.of(a1), List.of());
    Map<String, Object> body = OfferCancellations.body(List.of(a1));

    given()
        .spec(Requests.spec(Service.TRADE_SERVICE))
        .body(body)
        .when()
        .post(OfferCancellations.PATH)
        .then()
        .statusCode(401);

    given()
        .spec(Requests.spec(Service.TRADE_SERVICE))
        .header("X-Internal-Token", "wrong-" + UUID.randomUUID())
        .body(body)
        .when()
        .post(OfferCancellations.PATH)
        .then()
        .statusCode(401);

    given()
        .spec(Requests.spec(Service.TRADE_SERVICE, a))
        .body(body)
        .when()
        .post(OfferCancellations.PATH)
        .then()
        .statusCode(401);

    given()
        .spec(Requests.internalSpec(Service.TRADE_SERVICE))
        .header("Authorization", "Bearer " + a.accessToken())
        .body(body)
        .when()
        .post(OfferCancellations.PATH)
        .then()
        .statusCode(403);

    Offers.get(a, id).statusCode(200).body("status", equalTo("PENDING"));
  }
}
