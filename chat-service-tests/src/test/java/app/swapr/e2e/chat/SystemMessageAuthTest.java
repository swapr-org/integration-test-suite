package app.swapr.e2e.chat;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SystemMessageAuthTest {

  @Test
  void usersCannotPostSystemMessages() {
    TestUser user = TestUsers.create();
    Map<String, Object> body = SystemMessages.body(
        UUID.randomUUID().toString(), UUID.randomUUID(), user.id(), UUID.randomUUID(), "Offer made");

    given()
        .spec(Requests.spec(Service.CHAT_SERVICE))
        .body(body)
        .when()
        .post(SystemMessages.PATH)
        .then()
        .statusCode(401);

    given()
        .spec(Requests.spec(Service.CHAT_SERVICE, user))
        .body(body)
        .when()
        .post(SystemMessages.PATH)
        .then()
        .statusCode(401);

    given()
        .spec(Requests.internalSpec(Service.CHAT_SERVICE))
        .header("Authorization", "Bearer " + user.accessToken())
        .body(body)
        .when()
        .post(SystemMessages.PATH)
        .then()
        .statusCode(403);
  }

  @Test
  void publicSendIgnoresTypeAndOfferIdAndStoresUserMessage() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    String conversationId = Conversations.startId(a, Listings.create(b, "Chalk bag"));

    String messageId = Conversations.send(a, conversationId,
            Map.of("body", "Offer made", "type", "SYSTEM", "offerId", UUID.randomUUID()))
        .statusCode(201)
        .body("type", equalTo("USER"))
        .body("senderId", equalTo(a.id().toString()))
        .body("offerId", nullValue())
        .extract()
        .path("id");

    Conversations.messages(b, conversationId, Map.of())
        .statusCode(200)
        .body("items.id", contains(messageId))
        .body("items[0].type", equalTo("USER"))
        .body("items[0].senderId", equalTo(a.id().toString()))
        .body("items[0].offerId", nullValue());
  }
}
