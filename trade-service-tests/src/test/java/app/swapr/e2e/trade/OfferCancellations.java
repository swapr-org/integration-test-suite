package app.swapr.e2e.trade;

import static io.restassured.RestAssured.given;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import io.restassured.response.Response;
import java.util.List;
import java.util.Map;

final class OfferCancellations {

  static final String PATH = "/internal/v1/offers/cancel";

  private OfferCancellations() {
  }

  static Map<String, Object> body(List<String> itemIds) {
    return Map.of("itemIds", itemIds);
  }

  static Response cancel(List<String> itemIds) {
    return given()
        .spec(Requests.internalSpec(Service.TRADE_SERVICE))
        .body(body(itemIds))
        .when()
        .post(PATH);
  }
}
