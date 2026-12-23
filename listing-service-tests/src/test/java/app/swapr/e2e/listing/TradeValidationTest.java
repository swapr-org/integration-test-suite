package app.swapr.e2e.listing;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.hasItem;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TradeValidationTest {

  @Test
  void invalidTradeRequestsAreRejectedNamingTheField() {
    String itemId = UUID.randomUUID().toString();
    UUID tradeId = UUID.randomUUID();

    assertFlagged(Map.of("itemIds", List.of(itemId)), "tradeId");
    assertFlagged(Map.of("tradeId", tradeId), "itemIds");
    assertFlagged(Trades.body(tradeId, List.of()), "itemIds");
    assertFlagged(Map.of("tradeId", tradeId, "itemIds", Arrays.asList(itemId, null)), "itemIds");
  }

  private static void assertFlagged(Map<String, Object> body, String field) {
    given()
        .spec(Requests.internalSpec(Service.LISTING_SERVICE))
        .body(body)
        .when()
        .post(Trades.PATH)
        .then()
        .statusCode(400)
        .body("errors.field", hasItem(field));
  }
}
