package app.swapr.e2e.chat;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import io.restassured.response.Response;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class StartConversationTest {

  @Test
  void startingCreatesConversationAndStartingAgainReturnsTheSameOne() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    String listingId = Listings.create(b, "Chalk bag");

    Response created = Conversations.start(a, listingId)
        .statusCode(201)
        .body("ownerId", equalTo(b.id().toString()))
        .body("interestedUserId", equalTo(a.id().toString()))
        .body("listingId", equalTo(listingId))
        .body("latestMessage", nullValue())
        .extract()
        .response();
    String id = created.path("id");
    assertThat(created.header("Location"), endsWith("/v1/conversations/" + id));

    Conversations.start(a, listingId).statusCode(200).body("id", equalTo(id));
  }

  @Test
  void startingAgainStillReturnsTheConversationAfterTheListingIsWithdrawn() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    String listingId = Listings.create(b, "Chalk bag");
    String id = Conversations.startId(a, listingId);

    Listings.withdraw(b, listingId);

    Conversations.start(a, listingId).statusCode(200).body("id", equalTo(id));
  }

  @Test
  void startingAboutOwnListingIsRejectedNamingTheField() {
    TestUser a = TestUsers.create();
    String listingId = Listings.create(a, "My chalk bag");

    Conversations.start(a, listingId)
        .statusCode(400)
        .body("errors.field", contains("listingId"));
  }

  @Test
  void startingAboutUnavailableOrUnknownListingIsConflict() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    String withdrawn = Listings.create(b, "Chalk bag");
    Listings.withdraw(b, withdrawn);

    Conversations.start(a, withdrawn).statusCode(409);
    Conversations.start(a, UUID.randomUUID().toString()).statusCode(409);
  }

  @Test
  void startingWithoutListingIdIsRejectedNamingTheField() {
    TestUser a = TestUsers.create();

    Conversations.start(a, Map.of())
        .statusCode(400)
        .body("errors.field", contains("listingId"));
  }
}
