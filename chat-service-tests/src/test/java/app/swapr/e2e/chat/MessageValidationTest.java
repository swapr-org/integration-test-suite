package app.swapr.e2e.chat;

import static org.hamcrest.Matchers.contains;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MessageValidationTest {

  @Test
  void blankAndTooLongBodiesAreRejectedNamingTheField() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    String conversationId = Conversations.startId(a, Listings.create(b, "Chalk bag"));

    Conversations.send(a, conversationId, "   ").statusCode(400).body("errors.field", contains("body"));
    Conversations.send(a, conversationId, "x".repeat(2001)).statusCode(400).body("errors.field", contains("body"));
  }

  @Test
  void afterFromAnotherConversationIsRejectedNamingTheField() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    TestUser d = TestUsers.create();
    String conversationId = Conversations.startId(a, Listings.create(b, "Chalk bag"));
    String otherConversationId = Conversations.startId(a, Listings.create(d, "Rope"));
    String foreignMessageId = Conversations.sendId(a, otherConversationId, "Hello");

    Conversations.messages(a, conversationId, Map.of("after", foreignMessageId))
        .statusCode(400)
        .body("errors.field", contains("after"));
  }
}
