package app.swapr.e2e.listing;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import io.restassured.response.ValidatableResponse;
import org.junit.jupiter.api.Test;

class PublicListingTest {

  @Test
  void anotherUserSeesThePublicViewWithoutValueBandStatusOrCoordinates() {
    TestUser owner = TestUsers.create();
    TestUser viewer = TestUsers.create();
    String id = Listings.createId(owner, "Chalk bag");

    ValidatableResponse response = Listings.get(viewer, id)
        .statusCode(200)
        .body("id", equalTo(id))
        .body("ownerId", equalTo(owner.id().toString()))
        .body("title", equalTo("Chalk bag"))
        .body("categoryId", equalTo(Listings.LEAF_CATEGORY_ID))
        .body("condition", equalTo("GOOD"))
        .body("city.name", equalTo("Zürich"))
        .body("$", not(hasKey("valueBand")))
        .body("$", not(hasKey("status")));
    Listings.assertNoCoordinates(response);
  }
}
