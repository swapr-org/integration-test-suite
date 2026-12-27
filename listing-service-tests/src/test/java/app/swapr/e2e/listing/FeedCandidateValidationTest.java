package app.swapr.e2e.listing;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FeedCandidateValidationTest {

  @Test
  void invalidCandidateRequestsAreRejectedNamingEachField() {
    FeedCandidates.candidates(Map.of())
        .statusCode(400)
        .body("errors.field", containsInAnyOrder("latitude", "longitude", "radiusKm", "excludeOwnerId"));

    assertFlagged("latitude", 91);
    assertFlagged("longitude", 181);
    assertFlagged("radiusKm", 0);
    assertFlagged("radiusKm", 101);
    assertFlagged("excludeOwnerId", "not-a-uuid");
  }

  @Test
  void malformedUserIdIsRejectedNamingTheField() {
    FeedCandidates.ownerListings("not-a-uuid")
        .statusCode(400)
        .body("errors.field", contains("userId"));
  }

  private static void assertFlagged(String field, Object value) {
    Map<String, Object> params = FeedCandidates.params(Centre.random(), 50, UUID.randomUUID());
    params.put(field, value);

    FeedCandidates.candidates(params)
        .statusCode(400)
        .body("errors.field", contains(field));
  }
}
