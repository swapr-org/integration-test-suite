package app.swapr.e2e.listing;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import io.restassured.response.ValidatableResponse;
import java.util.List;
import org.junit.jupiter.api.Test;

class ListingPhotosTest {

  @Test
  void ownerAttachesEachImageTypeAndTheListingServesTheUploadedFilesInOrder() {
    TestUser owner = TestUsers.create();
    String id = Listings.createId(owner, "Chalk bag");
    byte[] jpeg = Photos.jpeg();
    byte[] png = Photos.png();
    byte[] webp = Photos.webp();
    String jpegId = Photos.upload(owner, id, Photos.JPEG, jpeg);
    String pngId = Photos.upload(owner, id, Photos.PNG, png);
    String webpId = Photos.upload(owner, id, Photos.WEBP, webp);

    Photos.set(owner, id, List.of(jpegId, pngId, webpId))
        .statusCode(200)
        .body("photos.id", contains(jpegId, pngId, webpId));

    ValidatableResponse listing = Listings.get(owner, id)
        .statusCode(200)
        .body("photos.id", contains(jpegId, pngId, webpId));
    List<String> urls = listing.extract().jsonPath().getList("photos.url", String.class);
    assertArrayEquals(jpeg, Photos.download(urls.get(0)));
    assertArrayEquals(png, Photos.download(urls.get(1)));
    assertArrayEquals(webp, Photos.download(urls.get(2)));
  }

  @Test
  void ownerReordersAndRemovesPhotosAndRemovedPhotosStayRemoved() {
    TestUser owner = TestUsers.create();
    String id = Listings.createId(owner, "Chalk bag");
    String first = Photos.upload(owner, id, Photos.JPEG, Photos.jpeg());
    String second = Photos.upload(owner, id, Photos.PNG, Photos.png());
    String third = Photos.upload(owner, id, Photos.WEBP, Photos.webp());
    Photos.set(owner, id, List.of(first, second, third)).statusCode(200);

    Photos.set(owner, id, List.of(third, first))
        .statusCode(200)
        .body("photos.id", contains(third, first));
    Listings.get(owner, id).statusCode(200).body("photos.id", contains(third, first));

    Photos.set(owner, id, List.of(third, first, second))
        .statusCode(400)
        .body("errors.field", hasItem("photoIds"));

    Photos.set(owner, id, List.of())
        .statusCode(200)
        .body("photos", empty());
    Listings.get(owner, id).statusCode(200).body("photos", empty());
  }

  @Test
  void othersSeeThePhotosInOrderAndBrowseShowsTheFirstAsTheCover() {
    TestUser owner = TestUsers.create();
    TestUser viewer = TestUsers.create();
    Centre centre = Centre.random();
    String withPhotos = centre.create(owner, "With photos", 3, Listings.LEAF_CATEGORY_ID);
    byte[] jpeg = Photos.jpeg();
    byte[] png = Photos.png();
    String jpegId = Photos.upload(owner, withPhotos, Photos.JPEG, jpeg);
    String pngId = Photos.upload(owner, withPhotos, Photos.PNG, png);
    Photos.set(owner, withPhotos, List.of(pngId, jpegId)).statusCode(200);

    List<String> urls = Listings.get(viewer, withPhotos)
        .statusCode(200)
        .body("photos.id", contains(pngId, jpegId))
        .extract()
        .jsonPath()
        .getList("photos.url", String.class);
    assertArrayEquals(png, Photos.download(urls.get(0)));
    assertArrayEquals(jpeg, Photos.download(urls.get(1)));

    String without = centre.create(owner, "Without photos", 5, Listings.LEAF_CATEGORY_ID);

    String covered = "items.find { it.id == '" + withPhotos + "' }";
    String uncovered = "items.find { it.id == '" + without + "' }";
    String coverUrl = Listings.browse(viewer, centre.browseParams(50))
        .statusCode(200)
        .body(covered + ".coverPhoto.id", equalTo(pngId))
        .body(uncovered, hasKey("coverPhoto"))
        .body(uncovered + ".coverPhoto", nullValue())
        .extract()
        .path(covered + ".coverPhoto.url");
    assertArrayEquals(png, Photos.download(coverUrl));
  }
}
