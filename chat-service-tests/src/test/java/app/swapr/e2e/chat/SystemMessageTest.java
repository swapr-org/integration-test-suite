package app.swapr.e2e.chat;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SystemMessageTest {

  @Test
  void systemMessageCreatesTheConversationThatStartingThenReturns() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    String listingId = Listings.create(b, "Chalk bag");
    UUID offerId = UUID.randomUUID();

    String conversationId = SystemMessages.post(listingId, b, a, offerId, "Offer made")
        .statusCode(201)
        .body("type", equalTo("SYSTEM"))
        .body("senderId", nullValue())
        .body("offerId", equalTo(offerId.toString()))
        .body("body", equalTo("Offer made"))
        .body("conversationId", notNullValue())
        .extract()
        .path("conversationId");

    for (TestUser user : List.of(a, b)) {
      Conversations.get(user, conversationId)
          .statusCode(200)
          .body("listingId", equalTo(listingId))
          .body("ownerId", equalTo(b.id().toString()))
          .body("interestedUserId", equalTo(a.id().toString()));
    }

    Conversations.start(a, listingId).statusCode(200).body("id", equalTo(conversationId));
  }

  @Test
  void systemMessageAppearsInTimelineOrderBetweenUserMessages() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    String listingId = Listings.create(b, "Chalk bag");
    String conversationId = Conversations.startId(a, listingId);
    UUID offerId = UUID.randomUUID();

    String first = Conversations.sendId(a, conversationId, "Is it still available?");
    String second = SystemMessages.post(listingId, b, a, offerId, "Offer made")
        .statusCode(201)
        .body("conversationId", equalTo(conversationId))
        .extract()
        .path("id");
    String third = Conversations.sendId(b, conversationId, "Yes, it is.");

    for (TestUser user : List.of(a, b)) {
      Conversations.messages(user, conversationId, Map.of())
          .statusCode(200)
          .body("items.id", contains(first, second, third))
          .body("items.type", contains("USER", "SYSTEM", "USER"))
          .body("items.senderId", contains(a.id().toString(), null, b.id().toString()))
          .body("items.offerId", contains(null, offerId.toString(), null));
    }

    Conversations.messages(a, conversationId, Map.of("after", first))
        .statusCode(200)
        .body("items.id", contains(second, third));
  }

  @Test
  void systemMessageMovesItsConversationToTheTopAsTheLatestMessage() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    TestUser d = TestUsers.create();
    String listingId = Listings.create(b, "Chalk bag");
    String withB = Conversations.startId(a, listingId);
    String withD = Conversations.startId(a, Listings.create(d, "Rope"));
    Conversations.sendId(a, withB, "First");
    Conversations.sendId(a, withD, "Second");
    Conversations.list(a, Map.of()).statusCode(200).body("items.id", contains(withD, withB));
    UUID offerId = UUID.randomUUID();

    String systemMessageId = SystemMessages.post(listingId, b, a, offerId, "Offer made")
        .statusCode(201)
        .extract()
        .path("id");

    Conversations.list(a, Map.of())
        .statusCode(200)
        .body("items.id", contains(withB, withD))
        .body("items[0].latestMessage.id", equalTo(systemMessageId))
        .body("items[0].latestMessage.type", equalTo("SYSTEM"))
        .body("items[0].latestMessage.offerId", equalTo(offerId.toString()));
  }
}
