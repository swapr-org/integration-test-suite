package app.swapr.e2e.feed;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FeedContentsTest {

  @Test
  void feedHoldsOnlyAvailableListingsWithinTheRadius() {
    TestUser viewer = Viewers.create();
    TestUser seller = TestUsers.create();
    String available = Listings.create(seller, "Available", 1);
    String outside = Listings.create(seller, "Outside", 20);
    String withdrawn = Listings.create(seller, "Withdrawn", 2);
    String traded = Listings.create(seller, "Traded", 3);
    Listings.withdraw(seller, withdrawn);
    Listings.trade(List.of(traded));

    List<String> feed = Feed.allIds(viewer);

    assertEquals(List.of(available), Feed.only(feed, List.of(available, outside, withdrawn, traded)));
  }

  @Test
  void feedLeavesOutOwnAndDismissedListings() {
    TestUser viewer = Viewers.create();
    TestUser seller = TestUsers.create();
    String own = Listings.create(viewer, "Own", 1);
    String kept = Listings.create(seller, "Kept", 1);
    String dismissed = Listings.create(seller, "Dismissed", 2);
    Viewers.dismiss(viewer, dismissed);

    List<String> feed = Feed.allIds(viewer);

    assertEquals(List.of(kept), Feed.only(feed, List.of(own, kept, dismissed)));
  }

  @Test
  void feedItemsHoldOnlyTheListingIdAndDistance() {
    TestUser viewer = Viewers.create();
    TestUser seller = TestUsers.create();
    String id = Listings.create(seller, "Chalk bag", 1);

    List<Feed.Page> pages = Feed.pagesFrom(viewer, Feed.MAX_LIMIT, null);

    assertTrue(Feed.ids(pages).contains(id), "The feed is missing the listing " + id);
    for (Feed.Page page : pages) {
      for (Map<String, Object> item : page.items()) {
        assertEquals(Set.of("listingId", "distanceKm"), item.keySet());
      }
    }
  }
}
