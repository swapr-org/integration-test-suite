package app.swapr.e2e.user;

import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;

import io.restassured.response.ValidatableResponse;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class RankingProfileValidationTest {

  private static final int MAX_IDS = 100;

  @Test
  void missingEmptyMalformedOrTooManyIdsAreRejected() {
    assertIdsProblem(RankingProfiles.getWithoutIds());
    assertIdsProblem(RankingProfiles.get(""));
    assertIdsProblem(RankingProfiles.get(UUID.randomUUID(), "not-a-uuid", UUID.randomUUID()));
    assertIdsProblem(RankingProfiles.get(distinctIds(MAX_IDS + 1)));
  }

  @Test
  void oneHundredDistinctIdsAreAccepted() {
    RankingProfiles.get(distinctIds(MAX_IDS)).statusCode(200);
  }

  private static Object[] distinctIds(int count) {
    return Stream.generate(UUID::randomUUID).limit(count).toArray();
  }

  private static void assertIdsProblem(ValidatableResponse response) {
    response
        .statusCode(400)
        .body("type", anyOf(nullValue(), equalTo("about:blank")))
        .body("title", equalTo("Bad Request"))
        .body("status", equalTo(400))
        .body("errors.field", contains("ids"));
  }
}
