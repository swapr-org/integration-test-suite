package app.swapr.e2e.listing;

import static org.hamcrest.Matchers.equalTo;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import org.junit.jupiter.api.Test;

class WithdrawListingOffersTest {

  @Test
  void withdrawingAnItemCancelsPendingOffersThatOfferOrRequestIt() {
    TestUser owner = TestUsers.create();
    TestUser b = TestUsers.create();
    TestUser c = TestUsers.create();
    String item = Listings.createId(owner, "Chalk bag");
    String otherItem = Listings.createId(owner, "Helmet");
    String b1 = Listings.createId(b, "Rope");
    String b2 = Listings.createId(b, "Harness");
    String c1 = Listings.createId(c, "Carabiners");
    String offeringItem = Offers.createId(owner, b1, item);
    String requestingItem = Offers.createId(c, item, c1);
    String withoutItem = Offers.createId(owner, b2, otherItem);

    Listings.withdraw(owner, item).statusCode(204);

    Offers.get(owner, offeringItem).statusCode(200).body("status", equalTo("CANCELLED"));
    Offers.get(c, requestingItem).statusCode(200).body("status", equalTo("CANCELLED"));
    Offers.get(owner, withoutItem).statusCode(200).body("status", equalTo("PENDING"));
  }

  @Test
  void withdrawingAnItemLeavesItsDeclinedOfferDeclined() {
    TestUser owner = TestUsers.create();
    TestUser other = TestUsers.create();
    String item = Listings.createId(owner, "Chalk bag");
    String requested = Listings.createId(other, "Rope");
    String offer = Offers.createId(owner, requested, item);
    Offers.decline(other, offer).statusCode(200);

    Listings.withdraw(owner, item).statusCode(204);

    Offers.get(owner, offer).statusCode(200).body("status", equalTo("DECLINED"));
  }

  @Test
  void refusedWithdrawalByNonOwnerLeavesTheOfferPending() {
    TestUser owner = TestUsers.create();
    TestUser other = TestUsers.create();
    String item = Listings.createId(owner, "Chalk bag");
    String offered = Listings.createId(other, "Rope");
    String offer = Offers.createId(other, item, offered);

    Listings.withdraw(other, item).statusCode(403);

    Offers.get(other, offer).statusCode(200).body("status", equalTo("PENDING"));
  }
}
