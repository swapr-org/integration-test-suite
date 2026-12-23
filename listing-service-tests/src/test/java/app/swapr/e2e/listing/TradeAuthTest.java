package app.swapr.e2e.listing;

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

class TradeAuthTest {

  @Test
  void usersCannotTradeItems() {
    TestUser user = TestUsers.create();
    String id = Listings.createId(user, "Chalk bag");
    Map<String, Object> body = Trades.body(UUID.randomUUID(), List.of(id));

    given()
        .spec(Requests.spec(Service.LISTING_SERVICE))
        .body(body)
        .when()
        .post(Trades.PATH)
        .then()
        .statusCode(401);

    given()
        .spec(Requests.spec(Service.LISTING_SERVICE))
        .header("X-Internal-Token", "wrong-" + UUID.randomUUID())
        .body(body)
        .when()
        .post(Trades.PATH)
        .then()
        .statusCode(401);

    given()
        .spec(Requests.spec(Service.LISTING_SERVICE, user))
        .body(body)
        .when()
        .post(Trades.PATH)
        .then()
        .statusCode(401);

    given()
        .spec(Requests.internalSpec(Service.LISTING_SERVICE))
        .header("Authorization", "Bearer " + user.accessToken())
        .body(body)
        .when()
        .post(Trades.PATH)
        .then()
        .statusCode(403);

    Listings.get(user, id).statusCode(200).body("status", equalTo("AVAILABLE"));
  }
}
