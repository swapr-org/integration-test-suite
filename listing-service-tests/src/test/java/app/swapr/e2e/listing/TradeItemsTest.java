package app.swapr.e2e.listing;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TradeItemsTest {

  @Test
  void tradedItemsLeaveBrowsingButStayInTheirOwnersHistory() {
    TestUser first = TestUsers.create();
    TestUser second = TestUsers.create();
    TestUser viewer = TestUsers.create();
    Centre centre = Centre.random();
    String firstItem = centre.create(first, "First", 3, Listings.LEAF_CATEGORY_ID);
    String secondItem = centre.create(second, "Second", 5, Listings.LEAF_CATEGORY_ID);
    Listings.browse(viewer, centre.browseParams(50))
        .statusCode(200)
        .body("items.id", hasItem(firstItem))
        .body("items.id", hasItem(secondItem));

    Trades.trade(UUID.randomUUID(), List.of(firstItem, secondItem)).then().statusCode(204);

    Listings.browse(viewer, centre.browseParams(50))
        .statusCode(200)
        .body("items.id", not(hasItem(firstItem)))
        .body("items.id", not(hasItem(secondItem)));
    Listings.get(viewer, firstItem).statusCode(404);
    Listings.get(viewer, secondItem).statusCode(404);
    assertTradedForOwner(first, firstItem);
    assertTradedForOwner(second, secondItem);
  }

  @Test
  void tradedItemCannotBeEditedOrWithdrawn() {
    TestUser owner = TestUsers.create();
    String id = Listings.createId(owner, "Chalk bag");
    Trades.trade(UUID.randomUUID(), List.of(id)).then().statusCode(204);

    Listings.put(owner, id, Listings.body("Changed")).statusCode(409);
    Listings.withdraw(owner, id).statusCode(409);

    Listings.get(owner, id).statusCode(200).body("status", equalTo("TRADED"));
  }

  @Test
  void nothingIsTradedWhenAnyItemIsUnavailableAndThoseItemsAreNamed() {
    TestUser owner = TestUsers.create();
    String available = Listings.createId(owner, "Available");
    String withdrawn = Listings.createId(owner, "Withdrawn");
    Listings.withdraw(owner, withdrawn).statusCode(204);
    String traded = Listings.createId(owner, "Traded");
    Trades.trade(UUID.randomUUID(), List.of(traded)).then().statusCode(204);
    String unknown = UUID.randomUUID().toString();

    Trades.trade(UUID.randomUUID(), List.of(available, unknown, withdrawn, traded))
        .then()
        .statusCode(409)
        .body("itemIds", contains(unknown, withdrawn, traded));

    Listings.get(owner, available).statusCode(200).body("status", equalTo("AVAILABLE"));
  }

  @Test
  void repeatingTradeHasNoFurtherEffect() {
    TestUser owner = TestUsers.create();
    String first = Listings.createId(owner, "First");
    String second = Listings.createId(owner, "Second");
    UUID tradeId = UUID.randomUUID();
    Trades.trade(tradeId, List.of(first, second)).then().statusCode(204);
    String firstUpdatedAt = updatedAt(owner, first);
    String secondUpdatedAt = updatedAt(owner, second);

    Trades.trade(tradeId, List.of(first, second)).then().statusCode(204);

    assertEquals(firstUpdatedAt, updatedAt(owner, first));
    assertEquals(secondUpdatedAt, updatedAt(owner, second));
    Trades.trade(UUID.randomUUID(), List.of(first, second))
        .then()
        .statusCode(409)
        .body("itemIds", contains(first, second));
  }

  private static void assertTradedForOwner(TestUser owner, String id) {
    Listings.get(owner, id).statusCode(200).body("status", equalTo("TRADED"));
    Listings.mine(owner, Map.of())
        .statusCode(200)
        .body("items.findAll { it.id == '" + id + "' }.status", contains("TRADED"));
  }

  private static String updatedAt(TestUser owner, String id) {
    return Listings.get(owner, id).statusCode(200).extract().path("updatedAt");
  }
}
