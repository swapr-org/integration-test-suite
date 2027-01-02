package app.swapr.e2e.trade;

import static app.swapr.e2e.trade.OfferMessages.Message.system;
import static org.junit.jupiter.api.Assertions.assertEquals;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.List;
import org.junit.jupiter.api.Test;

class OfferCancellationMessagesTest {

  @Test
  void acceptPostsCancelledMessagesWhereEachCancelledOfferIsDiscussed() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    TestUser c = TestUsers.create();
    String a1 = Listings.create(a, "Chalk bag");
    String b1 = Listings.create(b, "Rope");
    String c1 = Listings.create(c, "Helmet");
    String accepted = Offers.createId(a, b1, List.of(a1), List.of());
    String sharingOfferedItem = Offers.createId(a, c1, List.of(a1), List.of());
    String sharingRequestedItem = Offers.createId(c, b1, List.of(c1), List.of());

    Offers.accept(b, accepted).statusCode(200);

    assertEquals(
        List.of(
            system(sharingOfferedItem, OfferMessages.MADE),
            system(sharingOfferedItem, OfferMessages.CANCELLED)),
        OfferMessages.await(a, c1, c, a, 2));
    assertEquals(
        List.of(
            system(sharingRequestedItem, OfferMessages.MADE),
            system(sharingRequestedItem, OfferMessages.CANCELLED)),
        OfferMessages.await(c, b1, b, c, 2));
  }

  @Test
  void cancellingItemsPostsOneCancelledMessageHoweverOftenItIsRepeated() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    String a1 = Listings.create(a, "Chalk bag");
    String b1 = Listings.create(b, "Rope");
    String cancelled = Offers.createId(a, b1, List.of(a1), List.of());

    OfferCancellations.cancel(List.of(a1)).then().statusCode(204);
    OfferCancellations.cancel(List.of(a1)).then().statusCode(204);
    String later = Offers.createId(a, b1, List.of(a1), List.of());

    assertEquals(
        List.of(
            system(cancelled, OfferMessages.MADE),
            system(cancelled, OfferMessages.CANCELLED),
            system(later, OfferMessages.MADE)),
        OfferMessages.await(a, b1, b, a, 3));
  }

  @Test
  void acceptWithAnUnavailableItemPostsTheInvalidMessage() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    String a1 = Listings.create(a, "Chalk bag");
    String a2 = Listings.create(a, "Harness");
    String b1 = Listings.create(b, "Rope");
    String offer = Offers.createId(a, b1, List.of(a1, a2), List.of());
    Listings.trade(List.of(a2));

    Offers.accept(b, offer).statusCode(409);

    assertEquals(
        List.of(system(offer, OfferMessages.MADE), system(offer, OfferMessages.INVALID)),
        OfferMessages.await(b, b1, b, a, 2));
  }
}
