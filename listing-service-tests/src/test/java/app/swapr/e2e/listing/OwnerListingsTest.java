package app.swapr.e2e.listing;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OwnerListingsTest {

  @Test
  void ownerListingsAreOnlyTheUsersAvailableOnesNewestFirst() {
    TestUser owner = TestUsers.create();
    TestUser other = TestUsers.create();
    Centre centre = Centre.random();
    String bouldering = Listings.LEAF_CATEGORY_ID;
    String otherLeaf = Taxonomy.fetch(owner).leafOutsideClimbing();
    final String first = FeedCandidates.createAt(owner, centre, 0, bouldering, "UNDER_25");
    String withdrawn = FeedCandidates.createAt(owner, centre, 0, bouldering, "FROM_25_TO_75");
    final String second = FeedCandidates.createAt(owner, centre, 0, otherLeaf, "FROM_75_TO_200");
    String traded = FeedCandidates.createAt(owner, centre, 0, bouldering, "FROM_200_TO_500");
    final String third = FeedCandidates.createAt(owner, centre, 0, bouldering, "OVER_500");
    FeedCandidates.createAt(other, centre, 0, bouldering, "UNDER_25");
    Listings.withdraw(owner, withdrawn).statusCode(204);
    Trades.trade(UUID.randomUUID(), List.of(traded)).then().statusCode(204);

    FeedCandidates.ownerListings(owner.id())
        .statusCode(200)
        .body("listings.id", contains(third, second, first))
        .body("listings.categoryId", contains(bouldering, otherLeaf, bouldering))
        .body("listings.valueBand", contains("OVER_500", "FROM_75_TO_200", "UNDER_25"));
  }

  @Test
  void unknownUserGetsAnEmptyOwnerList() {
    FeedCandidates.ownerListings(UUID.randomUUID())
        .statusCode(200)
        .body("listings", empty());
  }
}
