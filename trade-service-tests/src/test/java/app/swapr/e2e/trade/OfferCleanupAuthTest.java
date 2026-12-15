package app.swapr.e2e.trade;

import static io.restassured.RestAssured.given;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OfferCleanupAuthTest {

  @Test
  void deletingOffersOfOneUserWithoutTheInternalTokenIsUnauthorized() {
    given()
        .spec(Requests.spec(Service.TRADE_SERVICE))
        .when()
        .delete("/internal/v1/users/{userId}/offers", UUID.randomUUID())
        .then()
        .statusCode(401);
  }
}
