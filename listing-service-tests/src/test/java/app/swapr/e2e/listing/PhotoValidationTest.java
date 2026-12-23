package app.swapr.e2e.listing;

import static org.hamcrest.Matchers.hasItem;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PhotoValidationTest {

  private static final long MAX_SIZE_BYTES = 5 * 1024 * 1024;

  @Test
  void uploadRequestForAnUnsupportedTypeOrSizeIsRejectedNamingTheField() {
    TestUser owner = TestUsers.create();
    String id = Listings.createId(owner, "Chalk bag");

    assertFlagged(owner, id, "application/pdf", 100, "contentType");
    assertFlagged(owner, id, Photos.PNG, MAX_SIZE_BYTES + 1, "sizeBytes");
    assertFlagged(owner, id, Photos.PNG, 0, "sizeBytes");
  }

  @Test
  void storageRejectsFilesThatDifferFromTheDeclaredSizeOrType() {
    TestUser owner = TestUsers.create();
    String id = Listings.createId(owner, "Chalk bag");
    byte[] png = Photos.png();

    Photos.Upload bySize = Photos.newUpload(owner, id, Photos.PNG, png.length);
    byte[] longer = Arrays.copyOf(png, png.length + 1);
    assertSignatureRejected(Photos.putToS3(bySize.uploadUrl(), bySize.headers(), longer));

    Photos.Upload byType = Photos.newUpload(owner, id, Photos.PNG, png.length);
    Map<String, String> headers = new HashMap<>(byType.headers());
    headers.put("Content-Type", Photos.JPEG);
    assertSignatureRejected(Photos.putToS3(byType.uploadUrl(), headers, png));
  }

  @Test
  void fileThatIsNotTheDeclaredImageCannotBeAttached() {
    TestUser owner = TestUsers.create();
    String id = Listings.createId(owner, "Chalk bag");
    byte[] text = "This is plain text, not an image.".getBytes(StandardCharsets.UTF_8);
    String photoId = Photos.upload(owner, id, Photos.PNG, text);

    assertRejected(owner, id, List.of(photoId));
  }

  @Test
  void photoListThatIsTooLongRepeatedMalformedOrNotUploadedIsRejected() {
    TestUser owner = TestUsers.create();
    String id = Listings.createId(owner, "Chalk bag");
    List<String> nine = new ArrayList<>();
    for (int i = 0; i < 9; i++) {
      nine.add(Photos.upload(owner, id, Photos.PNG, Photos.png()));
    }

    assertRejected(owner, id, nine);
    assertRejected(owner, id, List.of(nine.get(0), nine.get(0)));
    assertRejected(owner, id, List.of("not-a-uuid"));
    String neverUploaded = Photos.newUpload(owner, id, Photos.PNG, Photos.png().length).photoId();
    assertRejected(owner, id, List.of(neverUploaded));
    assertRejected(owner, id, List.of(UUID.randomUUID().toString()));
  }

  private static void assertFlagged(TestUser owner, String id, String contentType, long sizeBytes, String field) {
    Photos.requestUpload(owner, id, contentType, sizeBytes)
        .statusCode(400)
        .body("errors.field", hasItem(field));
  }

  private static void assertRejected(TestUser owner, String id, List<String> photoIds) {
    Photos.set(owner, id, photoIds)
        .statusCode(400)
        .body("errors.field", hasItem("photoIds"));
  }

  private static void assertSignatureRejected(HttpResponse<String> response) {
    assertEquals(403, response.statusCode(), response.body());
    assertTrue(response.body().contains("<Code>SignatureDoesNotMatch</Code>"), response.body());
  }
}
