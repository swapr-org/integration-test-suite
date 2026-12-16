package app.swapr.e2e.chat;

import static io.restassured.RestAssured.given;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class InternalCleanupAuthTest {

  @Test
  void deletingConversationsWithoutTheInternalTokenIsUnauthorized() {
    given()
        .spec(Requests.spec(Service.CHAT_SERVICE))
        .when()
        .delete("/internal/v1/users/{userId}/conversations", UUID.randomUUID())
        .then()
        .statusCode(401);
  }
}
