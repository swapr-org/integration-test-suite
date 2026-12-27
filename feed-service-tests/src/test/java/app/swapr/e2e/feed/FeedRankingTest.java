package app.swapr.e2e.feed;

import static org.junit.jupiter.api.Assertions.assertEquals;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.List;
import org.junit.jupiter.api.Test;

class FeedRankingTest {

  @Test
  void listingsAtTheSameDistanceRankByCategoryCloseness() {
    TestUser viewer = Viewers.create();
    TestUser seller = TestUsers.create();
    Categories categories = Categories.fetch(viewer);
    String otherRoot = Listings.create(seller, "Other root", 1, categories.otherRootLeaf());
    String sibling = Listings.create(seller, "Sibling leaf", 1, categories.siblingLeaf());
    String interest = Listings.create(seller, "Interest leaf", 1);

    List<String> feed = Feed.allIds(viewer);

    assertEquals(List.of(interest, sibling, otherRoot), Feed.only(feed, List.of(interest, sibling, otherRoot)));
  }

  @Test
  void nearerListingRanksFirstWithinOneCategory() {
    TestUser viewer = Viewers.create();
    TestUser seller = TestUsers.create();
    String far = Listings.create(seller, "Far", 4);
    String near = Listings.create(seller, "Near", 1);

    List<String> feed = Feed.allIds(viewer);

    assertEquals(List.of(near, far), Feed.only(feed, List.of(near, far)));
  }
}
