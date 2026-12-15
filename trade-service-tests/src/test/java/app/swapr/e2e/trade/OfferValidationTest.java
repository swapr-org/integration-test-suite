package app.swapr.e2e.trade;

import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class OfferValidationTest {

  private static List<String> ids(int count) {
    return Stream.generate(() -> UUID.randomUUID().toString()).limit(count).toList();
  }

  @Test
  void noOfferedItemsIsRejected() {
    TestUser a = TestUsers.create();

    Offers.create(a, UUID.randomUUID().toString(), List.of(), List.of())
        .then()
        .statusCode(400)
        .body("errors.field", hasItem("offeredItemIds"));
  }

  @Test
  void sixOfferedItemsAreRejected() {
    TestUser a = TestUsers.create();

    Offers.create(a, UUID.randomUUID().toString(), ids(6), List.of())
        .then()
        .statusCode(400)
        .body("errors.field", hasItem("offeredItemIds"));
  }

  @Test
  void fiveAdditionalItemsAreRejected() {
    TestUser a = TestUsers.create();

    Offers.create(a, UUID.randomUUID().toString(), ids(1), ids(5))
        .then()
        .statusCode(400)
        .body("errors.field", hasItem("additionalItemIds"));
  }

  @Test
  void duplicateIdIsRejected() {
    TestUser a = TestUsers.create();
    String id = UUID.randomUUID().toString();

    Offers.create(a, UUID.randomUUID().toString(), List.of(id, id), List.of())
        .then()
        .statusCode(400)
        .body("errors", not(empty()));
  }
}
