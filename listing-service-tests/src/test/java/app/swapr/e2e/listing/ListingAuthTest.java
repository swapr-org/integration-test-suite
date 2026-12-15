package app.swapr.e2e.listing;

import static io.restassured.RestAssured.given;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ListingAuthTest {

  @Test
  void listingEndpointsRejectRequestsWithoutSignIn() {
    given()
        .spec(Requests.spec(Service.LISTING_SERVICE))
        .body(Listings.body("Chalk bag"))
        .when()
        .post("/v1/listings")
        .then()
        .statusCode(401);

    given()
        .spec(Requests.spec(Service.LISTING_SERVICE))
        .when()
        .get(Listings.LISTING_PATH, UUID.randomUUID())
        .then()
        .statusCode(401);

    given()
        .spec(Requests.spec(Service.LISTING_SERVICE))
        .body(Listings.body("Chalk bag"))
        .when()
        .put(Listings.LISTING_PATH, UUID.randomUUID())
        .then()
        .statusCode(401);

    given()
        .spec(Requests.spec(Service.LISTING_SERVICE))
        .when()
        .delete(Listings.LISTING_PATH, UUID.randomUUID())
        .then()
        .statusCode(401);
  }

  @Test
  void internalDeletionRejectsRequestsWithoutInternalToken() {
    given()
        .spec(Requests.spec(Service.LISTING_SERVICE))
        .when()
        .delete("/internal/v1/users/{userId}/listings", UUID.randomUUID())
        .then()
        .statusCode(401);
  }
}
