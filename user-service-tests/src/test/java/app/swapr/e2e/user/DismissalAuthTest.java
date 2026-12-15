package app.swapr.e2e.user;

import static io.restassured.RestAssured.given;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DismissalAuthTest {

  @Test
  void dismissalEndpointsRejectRequestsWithoutSignIn() {
    String path = Dismissals.PATH + "/" + UUID.randomUUID();

    given().spec(Requests.spec(Service.USER_SERVICE)).when().put(path).then().statusCode(401);
    given().spec(Requests.spec(Service.USER_SERVICE)).when().delete(path).then().statusCode(401);
    given().spec(Requests.spec(Service.USER_SERVICE)).when().get(Dismissals.PATH).then().statusCode(401);
  }

  @Test
  void internalEndpointNeedsTheInternalTokenAndRejectsUserTokens() {
    TestUser user = TestUsers.create();

    given()
        .spec(Requests.spec(Service.USER_SERVICE))
        .when()
        .get(Dismissals.INTERNAL_PATH, user.id())
        .then()
        .statusCode(401);

    given()
        .spec(Requests.spec(Service.USER_SERVICE))
        .header("X-Internal-Token", "wrong-" + UUID.randomUUID())
        .when()
        .get(Dismissals.INTERNAL_PATH, user.id())
        .then()
        .statusCode(401);

    given()
        .spec(Requests.internalSpec(Service.USER_SERVICE))
        .header("Authorization", "Bearer " + user.accessToken())
        .when()
        .get(Dismissals.INTERNAL_PATH, user.id())
        .then()
        .statusCode(403);
  }
}
