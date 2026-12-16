package app.swapr.e2e.chat;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ConversationListTest {

  @Test
  void conversationsAreListedByRecentActivityWithTheirLatestMessageAndPaged() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    TestUser d = TestUsers.create();
    String withB = Conversations.startId(a, Listings.create(b, "Chalk bag"));

    Conversations.list(b, Map.of())
        .statusCode(200)
        .body("items.id", contains(withB))
        .body("items[0].latestMessage", nullValue());

    String withD = Conversations.startId(a, Listings.create(d, "Rope"));
    Conversations.sendId(a, withB, "First");
    Conversations.sendId(a, withD, "Second");

    Conversations.list(a, Map.of())
        .statusCode(200)
        .body("items.id", contains(withD, withB))
        .body("items.latestMessage.body", contains("Second", "First"))
        .body("nextCursor", nullValue());

    Conversations.sendId(b, withB, "Third");

    Conversations.list(a, Map.of())
        .statusCode(200)
        .body("items.id", contains(withB, withD))
        .body("items.latestMessage.body", contains("Third", "Second"));

    String cursor = Conversations.list(a, Map.of("limit", 1))
        .statusCode(200)
        .body("items.id", contains(withB))
        .body("nextCursor", notNullValue())
        .extract()
        .path("nextCursor");
    Conversations.list(a, Map.of("limit", 1, "cursor", cursor))
        .statusCode(200)
        .body("items.id", contains(withD))
        .body("nextCursor", nullValue());
  }
}
