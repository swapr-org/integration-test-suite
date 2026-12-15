package app.swapr.e2e.chat;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ConversationAccessTest {

  @Test
  void nonParticipantAndUnknownIdBothGetNotFound() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    TestUser c = TestUsers.create();
    String id = Conversations.startId(a, Listings.create(b, "Chalk bag"));

    Conversations.get(c, id).statusCode(404);
    Conversations.messages(c, id, Map.of()).statusCode(404);
    Conversations.send(c, id, "Hello").statusCode(404);

    String unknown = UUID.randomUUID().toString();
    Conversations.get(a, unknown).statusCode(404);
    Conversations.messages(a, unknown, Map.of()).statusCode(404);
    Conversations.send(a, unknown, "Hello").statusCode(404);
  }
}
