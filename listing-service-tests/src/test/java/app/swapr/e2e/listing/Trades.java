package app.swapr.e2e.listing;

import static io.restassured.RestAssured.given;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import io.restassured.response.Response;
import java.util.List;
import java.util.Map;
import java.util.UUID;

final class Trades {

  static final String PATH = "/internal/v1/items/trade";

  private Trades() {
  }

  static Map<String, Object> body(UUID tradeId, List<String> itemIds) {
    return Map.of("tradeId", tradeId, "itemIds", itemIds);
  }

  static Response trade(UUID tradeId, List<String> itemIds) {
    return given()
        .spec(Requests.internalSpec(Service.LISTING_SERVICE))
        .body(body(tradeId, itemIds))
        .when()
        .post(PATH);
  }
}
