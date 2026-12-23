package app.swapr.e2e.user;

import static io.restassured.RestAssured.given;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RankingProfileAuthTest {

  @Test
  void usersCannotFetchRankingProfilesAndOnlyTheInternalTokenIsAccepted() {
    TestUser user = TestUsers.create();

    given()
        .spec(Requests.spec(Service.USER_SERVICE))
        .queryParam("ids", user.id())
        .when()
        .get(RankingProfiles.PATH)
        .then()
        .statusCode(401);

    given()
        .spec(Requests.spec(Service.USER_SERVICE))
        .header("X-Internal-Token", "wrong-" + UUID.randomUUID())
        .queryParam("ids", user.id())
        .when()
        .get(RankingProfiles.PATH)
        .then()
        .statusCode(401);

    given()
        .spec(Requests.spec(Service.USER_SERVICE, user))
        .queryParam("ids", user.id())
        .when()
        .get(RankingProfiles.PATH)
        .then()
        .statusCode(401);

    given()
        .spec(Requests.internalSpec(Service.USER_SERVICE))
        .header("Authorization", "Bearer " + user.accessToken())
        .queryParam("ids", user.id())
        .when()
        .get(RankingProfiles.PATH)
        .then()
        .statusCode(403);
  }
}
