package app.swapr.e2e.listing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FeedCandidatesTest {

  private static final double DISTANCE_TOLERANCE_METRES = 100;

  @Test
  void candidatesWithinRadiusAreReturnedNearestFirstWithTheirDetails() {
    TestUser seller = TestUsers.create();
    Centre centre = Centre.random();
    String bouldering = Listings.LEAF_CATEGORY_ID;
    String other = Taxonomy.fetch(seller).leafOutsideClimbing();
    String thirty = FeedCandidates.createAt(seller, centre, 30, bouldering, "OVER_500");
    String three = FeedCandidates.createAt(seller, centre, 3, bouldering, "UNDER_25");
    String ten = FeedCandidates.createAt(seller, centre, 10, other, "FROM_75_TO_200");
    String eighty = FeedCandidates.createAt(seller, centre, 80, bouldering, "FROM_25_TO_75");

    List<Map<String, Object>> own = candidatesAmong(
        FeedCandidates.params(centre, 50, UUID.randomUUID()), List.of(three, ten, thirty, eighty));

    assertEquals(List.of(three, ten, thirty), ids(own));
    assertCandidate(own.get(0), seller, bouldering, "UNDER_25", 3_000);
    assertCandidate(own.get(1), seller, other, "FROM_75_TO_200", 10_000);
    assertCandidate(own.get(2), seller, bouldering, "OVER_500", 30_000);
  }

  @Test
  void excludedOwnersWithdrawnAndTradedListingsAreNotCandidates() {
    TestUser seller = TestUsers.create();
    TestUser excluded = TestUsers.create();
    Centre centre = Centre.random();
    String category = Listings.LEAF_CATEGORY_ID;
    String available = centre.create(seller, "Available", 3, category);
    String withdrawn = centre.create(seller, "Withdrawn", 4, category);
    String traded = centre.create(seller, "Traded", 5, category);
    String excludedListing = centre.create(excluded, "Excluded", 3, category);
    Listings.withdraw(seller, withdrawn).statusCode(204);
    Trades.trade(UUID.randomUUID(), List.of(traded)).then().statusCode(204);

    List<Map<String, Object>> created = candidatesAmong(
        FeedCandidates.params(centre, 50, excluded.id()),
        List.of(available, withdrawn, traded, excludedListing));

    assertEquals(List.of(available), ids(created));
  }

  private static List<Map<String, Object>> candidatesAmong(Map<String, Object> params, List<String> createdIds) {
    List<Map<String, Object>> listings = FeedCandidates.candidates(params)
        .statusCode(200)
        .extract()
        .jsonPath()
        .getList("listings");
    return listings.stream()
        .filter(listing -> createdIds.contains(listing.get("id")))
        .toList();
  }

  private static List<String> ids(List<Map<String, Object>> listings) {
    return listings.stream().map(listing -> (String) listing.get("id")).toList();
  }

  private static void assertCandidate(Map<String, Object> listing, TestUser owner, String categoryId,
      String valueBand, double distanceMetres) {
    assertEquals(owner.id().toString(), listing.get("ownerId"));
    assertEquals(categoryId, listing.get("categoryId"));
    assertEquals(valueBand, listing.get("valueBand"));
    assertEquals(distanceMetres, ((Number) listing.get("distanceMetres")).doubleValue(), DISTANCE_TOLERANCE_METRES);
  }
}
