package app.swapr.e2e.user;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import io.restassured.response.ValidatableResponse;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class InterestValidationTest {

  private static TestUser user;
  private static UUID savedId;

  @BeforeAll
  static void createUserWithSavedInterest() {
    user = TestUsers.create();
    savedId = Interests.branches(user).get(0).leaf();
    Interests.put(user, List.of(savedId)).statusCode(200);
  }

  @Test
  void unknownCategoryIsRejectedAndTheStoredSetIsUnchanged() {
    assertValidationProblem(Interests.put(user, List.of(UUID.randomUUID())));

    Interests.get(user)
        .statusCode(200)
        .body("categoryIds", contains(savedId.toString()));
  }

  @Test
  void malformedUuidIsRejected() {
    assertValidationProblem(Interests.put(user, List.of("not-a-uuid")));
  }

  @Test
  void emptyListIsRejected() {
    assertValidationProblem(Interests.put(user, List.of()));
  }

  @Test
  void missingCategoryIdsIsRejected() {
    ValidatableResponse response = given()
        .spec(Requests.spec(Service.USER_SERVICE, user))
        .body(Map.of())
        .when()
        .put(Interests.PATH)
        .then();
    assertValidationProblem(response);
  }

  private static void assertValidationProblem(ValidatableResponse response) {
    response
        .statusCode(400)
        .body("type", anyOf(nullValue(), equalTo("about:blank")))
        .body("title", equalTo("Bad Request"))
        .body("status", equalTo(400))
        .body("detail", equalTo("The request has invalid fields."))
        .body("errors.field", contains("categoryIds"));
  }
}
