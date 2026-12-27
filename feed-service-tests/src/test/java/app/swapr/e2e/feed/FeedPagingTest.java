package app.swapr.e2e.feed;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class FeedPagingTest {

  private static final int SMALL_LIMIT = 2;

  @Test
  void smallPagesHoldTheSameOrderAsLargePagesWithoutRepeats() {
    TestUser viewer = Viewers.create();
    List<String> created = createListings(TestUsers.create());

    List<String> large = Feed.allIds(viewer);
    List<Feed.Page> small = Feed.pagesFrom(viewer, SMALL_LIMIT, null);
    List<String> paged = Feed.ids(small);

    assertEquals(created.size(), Feed.only(large, created).size());
    assertEquals(Feed.only(large, created), Feed.only(paged, created));
    assertEquals(paged.stream().distinct().toList(), paged, "A listing repeats across pages");
    for (Feed.Page page : small) {
      assertTrue(page.items().size() <= SMALL_LIMIT, "A page holds more than the limit: " + page.ids());
    }
    assertNull(small.getLast().nextCursor());
  }

  @Test
  void dismissingReturnedListingBetweenPagesCausesNoRepeatOrSkip() {
    TestUser viewer = Viewers.create();
    List<String> created = createListings(TestUsers.create());
    List<String> before = Feed.only(Feed.allIds(viewer), created);
    assertEquals(created.size(), before.size());

    List<String> returned = new ArrayList<>();
    Feed.Page page = Feed.page(viewer, SMALL_LIMIT, null);
    returned.addAll(page.ids());
    while (Feed.only(page.ids(), created).isEmpty() && page.nextCursor() != null) {
      page = Feed.page(viewer, SMALL_LIMIT, page.nextCursor());
      returned.addAll(page.ids());
    }
    assertNotNull(page.nextCursor(), "No page follows the first one holding a created listing");
    Viewers.dismiss(viewer, Feed.only(page.ids(), created).getLast());
    returned.addAll(Feed.ids(Feed.pagesFrom(viewer, SMALL_LIMIT, page.nextCursor())));

    assertEquals(before, Feed.only(returned, created));
  }

  private static List<String> createListings(TestUser seller) {
    List<String> created = new ArrayList<>();
    for (int i = 0; i < 3; i++) {
      created.add(Listings.create(seller, "Same point " + i, 1));
    }
    created.add(Listings.create(seller, "Two", 2));
    created.add(Listings.create(seller, "Three", 3));
    return created;
  }
}
