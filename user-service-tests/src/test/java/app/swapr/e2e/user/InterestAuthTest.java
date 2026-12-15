package app.swapr.e2e.user;

import static io.restassured.RestAssured.given;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class InterestAuthTest {

  @Test
  void interestEndpointsRejectRequestsWithoutSignIn() {
    given()
        .spec(Requests.spec(Service.USER_SERVICE))
        .when()
        .get(Interests.PATH)
        .then()
        .statusCode(401);

    given()
        .spec(Requests.spec(Service.USER_SERVICE))
        .body(Map.of("categoryIds", List.of(UUID.randomUUID())))
        .when()
        .put(Interests.PATH)
        .then()
        .statusCode(401);
  }
}
