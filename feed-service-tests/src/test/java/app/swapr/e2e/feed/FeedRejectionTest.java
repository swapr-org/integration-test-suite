package app.swapr.e2e.feed;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsStringIgnoringCase;
import static org.hamcrest.Matchers.not;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FeedRejectionTest {

  @Test
  void viewerWithoutProfileIsToldLocationAndInterestsAreMissing() {
    Feed.get(TestUsers.create(), Map.of())
        .statusCode(409)
        .body("detail", containsStringIgnoringCase("location"))
        .body("detail", containsStringIgnoringCase("interests"));
  }

  @Test
  void viewerWithCityButNoInterestsIsToldInterestsAreMissing() {
    Feed.get(Viewers.createWithoutInterests(), Map.of())
        .statusCode(409)
        .body("detail", containsStringIgnoringCase("interests"))
        .body("detail", not(containsStringIgnoringCase("location")));
  }

  @Test
  void invalidLimitAndCursorAreBothFlagged() {
    TestUser viewer = TestUsers.create();

    Feed.get(viewer, Map.of("limit", 0, "cursor", "not-a-cursor!"))
        .statusCode(400)
        .body("errors.field", containsInAnyOrder("limit", "cursor"));
  }

  @Test
  void feedRequiresSignIn() {
    given()
        .spec(Requests.spec(Service.FEED_SERVICE))
        .when()
        .get(Feed.PATH)
        .then()
        .statusCode(401);
  }
}
