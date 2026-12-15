package app.swapr.e2e.listing;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import io.restassured.response.ValidatableResponse;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class CreateListingTest {

  private static TestUser owner;

  @BeforeAll
  static void createUser() {
    owner = TestUsers.create();
  }

  @Test
  void validListingIsCreatedWithTheOwnerViewAndNoCoordinates() {
    ValidatableResponse created = Listings.create(owner, Listings.body("Chalk bag")).then()
        .statusCode(201)
        .body("id", notNullValue());
    String id = created.extract().path("id");
    created.header("Location", containsString("/v1/listings/" + id));
    assertOwnerView(created, id);
    Listings.assertNoCoordinates(created);

    ValidatableResponse fetched = Listings.get(owner, id).statusCode(200);
    assertOwnerView(fetched, id);
    Listings.assertNoCoordinates(fetched);
  }

  @Test
  void listingWithUnknownOrNonLeafCategoryIsRejectedNamingCategoryId() {
    Map<String, Object> unknown = Listings.body("Chalk bag");
    unknown.put("categoryId", UUID.randomUUID());
    assertCategoryRejected(Listings.create(owner, unknown).then());

    Map<String, Object> nonLeaf = Listings.body("Chalk bag");
    nonLeaf.put("categoryId", Listings.NON_LEAF_CATEGORY_ID);
    assertCategoryRejected(Listings.create(owner, nonLeaf).then());
  }

  @Test
  void invalidFieldsAreAllRejectedAndNamed() {
    Map<String, Object> body = Listings.body("   ");
    body.put("description", "a".repeat(2001));
    body.put("condition", "BROKEN");
    body.remove("valueBand");
    Map<String, Object> location = Listings.location("Zürich", "Zürich", 91, 8.5417);
    location.put("countryCode", "CHE");
    body.put("location", location);

    Listings.create(owner, body).then()
        .statusCode(400)
        .body("title", equalTo("Bad Request"))
        .body("status", equalTo(400))
        .body("errors.field", containsInAnyOrder(
            "title", "description", "condition", "valueBand", "location.latitude", "location.countryCode"));
  }

  private static void assertOwnerView(ValidatableResponse response, String id) {
    response
        .body("id", equalTo(id))
        .body("ownerId", equalTo(owner.id().toString()))
        .body("title", equalTo("Chalk bag"))
        .body("description", equalTo("Lightly used, chalk bag included."))
        .body("categoryId", equalTo(Listings.LEAF_CATEGORY_ID))
        .body("condition", equalTo("GOOD"))
        .body("valueBand", equalTo("FROM_25_TO_75"))
        .body("status", equalTo("AVAILABLE"))
        .body("city.name", equalTo("Zürich"))
        .body("city.region", equalTo("Zürich"))
        .body("city.countryCode", equalTo("CH"))
        .body("createdAt", notNullValue())
        .body("updatedAt", notNullValue());
  }

  private static void assertCategoryRejected(ValidatableResponse response) {
    response
        .statusCode(400)
        .body("errors.field", containsInAnyOrder("categoryId"));
  }
}
