package app.swapr.e2e.trade;

import static app.swapr.e2e.trade.OfferMessages.Message.system;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import app.swapr.e2e.trade.OfferMessages.Message;
import java.util.List;
import org.junit.jupiter.api.Test;

class OfferActivityMessagesTest {

  @Test
  void makingAndAcceptingAnOfferPostsMessagesIdentifyingItForBothUsers() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    String a1 = Listings.create(a, "Chalk bag");
    String a2 = Listings.create(a, "Harness");
    String b1 = Listings.create(b, "Rope");

    String offer = Offers.createId(a, b1, List.of(a1, a2), List.of());

    List<Message> made = List.of(system(offer, OfferMessages.MADE));
    List<Message> seenByOfferer = OfferMessages.await(a, b1, b, a, 1);
    assertEquals(made, seenByOfferer);
    assertEquals(made, OfferMessages.await(b, b1, b, a, 1));
    Offers.get(a, seenByOfferer.getFirst().offerId())
        .statusCode(200)
        .body("offeredItemIds", equalTo(List.of(a1, a2)))
        .body("requestedItemIds", equalTo(List.of(b1)));

    Offers.accept(b, offer).statusCode(200);

    List<Message> accepted = List.of(system(offer, OfferMessages.MADE), system(offer, OfferMessages.ACCEPTED));
    assertEquals(accepted, OfferMessages.await(a, b1, b, a, 2));
    assertEquals(accepted, OfferMessages.await(b, b1, b, a, 2));
  }

  @Test
  void withdrawingAndDecliningOffersPostsMessagesInTheOrderOfTheChanges() {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    String a1 = Listings.create(a, "Chalk bag");
    String b1 = Listings.create(b, "Rope");

    String withdrawn = Offers.createId(a, b1, List.of(a1), List.of());
    Offers.withdraw(a, withdrawn).statusCode(200);
    String declined = Offers.createId(a, b1, List.of(a1), List.of());
    Offers.decline(b, declined).statusCode(200);

    assertEquals(
        List.of(
            system(withdrawn, OfferMessages.MADE),
            system(withdrawn, OfferMessages.WITHDRAWN),
            system(declined, OfferMessages.MADE),
            system(declined, OfferMessages.DECLINED)),
        OfferMessages.await(a, b1, b, a, 4));
  }
}
