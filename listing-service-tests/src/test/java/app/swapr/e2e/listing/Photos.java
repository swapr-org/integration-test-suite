package app.swapr.e2e.listing;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import app.swapr.e2e.TestUser;
import io.restassured.path.json.JsonPath;
import io.restassured.response.ValidatableResponse;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

final class Photos {

  static final String UPLOADS_PATH = "/v1/listings/{id}/photos/uploads";
  static final String PHOTOS_PATH = "/v1/listings/{id}/photos";
  static final String JPEG = "image/jpeg";
  static final String PNG = "image/png";
  static final String WEBP = "image/webp";

  private static final Duration S3_TIMEOUT = Duration.ofSeconds(30);
  private static final HttpClient S3 = HttpClient.newBuilder().connectTimeout(S3_TIMEOUT).build();

  private Photos() {
  }

  static byte[] jpeg() {
    return image(new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0});
  }

  static byte[] png() {
    return image(new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'});
  }

  static byte[] webp() {
    return image("RIFF\u0010\u0000\u0000\u0000WEBP".getBytes(StandardCharsets.US_ASCII));
  }

  static ValidatableResponse requestUpload(TestUser user, String listingId, String contentType, long sizeBytes) {
    return given()
        .spec(Requests.spec(Service.LISTING_SERVICE, user))
        .body(Map.of("contentType", contentType, "sizeBytes", sizeBytes))
        .when()
        .post(UPLOADS_PATH, listingId)
        .then();
  }

  static Upload newUpload(TestUser user, String listingId, String contentType, long sizeBytes) {
    JsonPath upload = requestUpload(user, listingId, contentType, sizeBytes)
        .statusCode(200)
        .extract()
        .jsonPath();
    return new Upload(upload.getString("photoId"), upload.getString("uploadUrl"),
        upload.getMap("headers", String.class, String.class));
  }

  static String upload(TestUser user, String listingId, String contentType, byte[] bytes) {
    Upload upload = newUpload(user, listingId, contentType, bytes.length);
    HttpResponse<String> response = putToS3(upload.uploadUrl(), upload.headers(), bytes);
    assertEquals(200, response.statusCode(), "S3 rejected the upload: " + response.body());
    return upload.photoId();
  }

  static HttpResponse<String> putToS3(String url, Map<String, String> headers, byte[] bytes) {
    HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url))
        .timeout(S3_TIMEOUT)
        .PUT(HttpRequest.BodyPublishers.ofByteArray(bytes));
    headers.forEach(request::header);
    return send(request.build(), HttpResponse.BodyHandlers.ofString());
  }

  static byte[] download(String url) {
    HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(S3_TIMEOUT).GET().build();
    HttpResponse<byte[]> response = send(request, HttpResponse.BodyHandlers.ofByteArray());
    assertEquals(200, response.statusCode(),
        () -> "S3 rejected the download: " + new String(response.body(), StandardCharsets.UTF_8));
    return response.body();
  }

  static ValidatableResponse set(TestUser user, String listingId, List<String> photoIds) {
    return given()
        .spec(Requests.spec(Service.LISTING_SERVICE, user))
        .body(Map.of("photoIds", photoIds))
        .when()
        .put(PHOTOS_PATH, listingId)
        .then();
  }

  private static byte[] image(byte[] signature) {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    bytes.writeBytes(signature);
    bytes.writeBytes(UUID.randomUUID().toString().getBytes(StandardCharsets.US_ASCII));
    return bytes.toByteArray();
  }

  private static <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> handler) {
    try {
      return S3.send(request, handler);
    } catch (IOException e) {
      throw new UncheckedIOException("Request to S3 failed", e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Interrupted while calling S3", e);
    }
  }

  record Upload(String photoId, String uploadUrl, Map<String, String> headers) {
  }
}
