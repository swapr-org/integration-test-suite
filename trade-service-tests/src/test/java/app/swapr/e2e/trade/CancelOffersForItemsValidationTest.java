package app.swapr.e2e.trade;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.hasItem;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CancelOffersForItemsValidationTest {

  @Test
  void invalidCancelRequestsAreRejectedNamingTheField() {
    String itemId = UUID.randomUUID().toString();

    assertItemIdsFlagged(Map.of());
    assertItemIdsFlagged(OfferCancellations.body(List.of()));
    assertItemIdsFlagged(OfferCancellations.body(Arrays.asList(itemId, null)));
  }

  private static void assertItemIdsFlagged(Map<String, Object> body) {
    given()
        .spec(Requests.internalSpec(Service.TRADE_SERVICE))
        .body(body)
        .when()
        .post(OfferCancellations.PATH)
        .then()
        .statusCode(400)
        .body("errors.field", hasItem("itemIds"));
  }
}
