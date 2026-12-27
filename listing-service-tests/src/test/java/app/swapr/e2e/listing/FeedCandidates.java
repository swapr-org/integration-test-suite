package app.swapr.e2e.listing;

import static io.restassured.RestAssured.given;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import app.swapr.e2e.TestUser;
import io.restassured.response.ValidatableResponse;
import java.util.Map;
import java.util.UUID;

final class FeedCandidates {

  static final String PATH = "/internal/v1/listings";
  static final String OWNER_PATH = "/internal/v1/users/{userId}/listings";

  private FeedCandidates() {
  }

  static String createAt(TestUser user, Centre centre, double km, String categoryId, String valueBand) {
    Map<String, Object> body = Listings.body("Candidate", centre.latitudeKmNorth(km), centre.longitude(), categoryId);
    body.put("valueBand", valueBand);
    return Listings.create(user, body)
        .then()
        .statusCode(201)
        .extract()
        .path("id");
  }

  static ValidatableResponse candidates(Map<String, Object> queryParams) {
    return given()
        .spec(Requests.internalSpec(Service.LISTING_SERVICE))
        .queryParams(queryParams)
        .when()
        .get(PATH)
        .then();
  }

  static ValidatableResponse ownerListings(Object userId) {
    return given()
        .spec(Requests.internalSpec(Service.LISTING_SERVICE))
        .when()
        .get(OWNER_PATH, userId)
        .then();
  }

  static Map<String, Object> params(Centre centre, int radiusKm, UUID excludeOwnerId) {
    Map<String, Object> params = centre.params(radiusKm);
    params.put("excludeOwnerId", excludeOwnerId.toString());
    return params;
  }
}
