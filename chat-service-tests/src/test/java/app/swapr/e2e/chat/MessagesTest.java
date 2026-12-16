package app.swapr.e2e.chat;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class MessagesTest {

  @Test
  void bothSendAndFetchMessagesOldestFirstWithAfterAndLimit() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    String conversationId = Conversations.startId(a, Listings.create(b, "Chalk bag"));

    List<String> ids = new ArrayList<>();
    ids.add(Conversations.send(a, conversationId, "Is it still available?")
        .statusCode(201)
        .body("senderId", equalTo(a.id().toString()))
        .body("body", equalTo("Is it still available?"))
        .body("conversationId", equalTo(conversationId))
        .extract()
        .path("id"));
    ids.add(Conversations.sendId(b, conversationId, "Yes, it is."));
    ids.add(Conversations.sendId(a, conversationId, "Great, when can we meet?"));
    ids.add(Conversations.sendId(b, conversationId, "Saturday works."));

    for (TestUser user : List.of(a, b)) {
      Conversations.messages(user, conversationId, Map.of())
          .statusCode(200)
          .body("items.id", contains(ids.toArray()))
          .body("items.body", contains(
              "Is it still available?", "Yes, it is.", "Great, when can we meet?", "Saturday works."))
          .body("items.senderId", contains(
              a.id().toString(), b.id().toString(), a.id().toString(), b.id().toString()));
    }

    Conversations.messages(b, conversationId, Map.of("after", ids.get(1)))
        .statusCode(200)
        .body("items.id", contains(ids.get(2), ids.get(3)));
    Conversations.messages(a, conversationId, Map.of("after", ids.get(3)))
        .statusCode(200)
        .body("items", empty());

    List<String> paged = new ArrayList<>();
    String after = null;
    for (int i = 0; i < ids.size(); i++) {
      Map<String, Object> params = after == null ? Map.of("limit", 1) : Map.of("limit", 1, "after", after);
      List<String> page = Conversations.messages(a, conversationId, params)
          .statusCode(200)
          .extract()
          .path("items.id");
      assertThat(page.size(), equalTo(1));
      paged.add(page.get(0));
      after = page.get(0);
    }
    assertThat(paged, equalTo(ids));
    Conversations.messages(a, conversationId, Map.of("limit", 1, "after", after))
        .statusCode(200)
        .body("items", empty());
  }
}
