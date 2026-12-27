package app.swapr.e2e.listing;

import static io.restassured.RestAssured.given;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class FeedCandidateAuthTest {

  @Test
  void usersCannotFetchCandidates() {
    TestUser user = TestUsers.create();
    Map<String, Object> params = FeedCandidates.params(Centre.random(), 50, user.id());

    assertUsersRejected(user, spec -> spec.queryParams(params).get(FeedCandidates.PATH));
  }

  @Test
  void usersCannotFetchOwnerListings() {
    TestUser user = TestUsers.create();

    assertUsersRejected(user, spec -> spec.get(FeedCandidates.OWNER_PATH, user.id()));
  }

  private static void assertUsersRejected(TestUser user, Function<RequestSpecification, Response> call) {
    call.apply(given().spec(Requests.spec(Service.LISTING_SERVICE)))
        .then()
        .statusCode(401);

    call.apply(given()
            .spec(Requests.spec(Service.LISTING_SERVICE))
            .header("X-Internal-Token", "wrong-" + UUID.randomUUID()))
        .then()
        .statusCode(401);

    call.apply(given().spec(Requests.spec(Service.LISTING_SERVICE, user)))
        .then()
        .statusCode(401);

    call.apply(given()
            .spec(Requests.internalSpec(Service.LISTING_SERVICE))
            .header("Authorization", "Bearer " + user.accessToken()))
        .then()
        .statusCode(403);
  }
}
