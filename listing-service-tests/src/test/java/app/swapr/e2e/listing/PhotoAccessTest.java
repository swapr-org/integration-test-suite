package app.swapr.e2e.listing;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PhotoAccessTest {

  @Test
  void photoUploadedForOneListingCannotBeAttachedToAnother() {
    TestUser owner = TestUsers.create();
    String first = Listings.createId(owner, "Chalk bag");
    String second = Listings.createId(owner, "Climbing rope");
    String photoId = Photos.upload(owner, first, Photos.PNG, Photos.png());

    Photos.set(owner, second, List.of(photoId))
        .statusCode(400)
        .body("errors.field", hasItem("photoIds"));
    Photos.set(owner, first, List.of(photoId)).statusCode(200);
  }

  @Test
  void anotherUserCannotUploadOrChangeListingPhotos() {
    TestUser owner = TestUsers.create();
    TestUser other = TestUsers.create();
    String id = Listings.createId(owner, "Chalk bag");
    String photoId = Photos.upload(owner, id, Photos.PNG, Photos.png());
    Photos.set(owner, id, List.of(photoId)).statusCode(200);

    Photos.requestUpload(other, id, Photos.PNG, 100).statusCode(403);
    Photos.set(other, id, List.of()).statusCode(403);

    Listings.get(owner, id).statusCode(200).body("photos.id", contains(photoId));
  }

  @Test
  void withdrawnListingKeepsItsPhotosButTheyCannotBeChanged() {
    TestUser owner = TestUsers.create();
    String id = Listings.createId(owner, "Chalk bag");
    byte[] png = Photos.png();
    String photoId = Photos.upload(owner, id, Photos.PNG, png);
    Photos.set(owner, id, List.of(photoId)).statusCode(200);
    Listings.withdraw(owner, id).statusCode(204);

    Photos.requestUpload(owner, id, Photos.PNG, 100).statusCode(409);
    Photos.set(owner, id, List.of()).statusCode(409);

    String url = Listings.get(owner, id)
        .statusCode(200)
        .body("photos.id", contains(photoId))
        .extract()
        .path("photos[0].url");
    assertArrayEquals(png, Photos.download(url));
  }

  @Test
  void photoEndpointsRejectRequestsWithoutSignIn() {
    given()
        .spec(Requests.spec(Service.LISTING_SERVICE))
        .body(Map.of("contentType", Photos.PNG, "sizeBytes", 100))
        .when()
        .post(Photos.UPLOADS_PATH, UUID.randomUUID())
        .then()
        .statusCode(401);

    given()
        .spec(Requests.spec(Service.LISTING_SERVICE))
        .body(Map.of("photoIds", List.of()))
        .when()
        .put(Photos.PHOTOS_PATH, UUID.randomUUID())
        .then()
        .statusCode(401);
  }
}
