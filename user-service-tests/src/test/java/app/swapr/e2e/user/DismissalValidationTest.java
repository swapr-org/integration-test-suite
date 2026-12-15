package app.swapr.e2e.user;

import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import io.restassured.response.ValidatableResponse;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class DismissalValidationTest {

  private static TestUser user;

  @BeforeAll
  static void createUser() {
    user = TestUsers.create();
  }

  @Test
  void malformedListingIdIsRejectedOnDismissAndUndo() {
    assertValidationProblem(Dismissals.put(user, "not-a-uuid"), "listingId");
    assertValidationProblem(Dismissals.delete(user, "not-a-uuid"), "listingId");
  }

  @Test
  void garbageCursorIsRejected() {
    assertValidationProblem(Dismissals.list(user, "!!not-a-cursor!!"), "cursor");
  }

  @Test
  void malformedUserIdIsRejectedOnTheInternalEndpoint() {
    assertValidationProblem(Dismissals.internal("not-a-uuid"), "userId");
  }

  private static void assertValidationProblem(ValidatableResponse response, String field) {
    response
        .statusCode(400)
        .body("type", anyOf(nullValue(), equalTo("about:blank")))
        .body("title", equalTo("Bad Request"))
        .body("status", equalTo(400))
        .body("errors.field", contains(field));
  }
}
