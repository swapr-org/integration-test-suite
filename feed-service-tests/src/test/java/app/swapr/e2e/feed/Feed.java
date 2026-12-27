package app.swapr.e2e.feed;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertTrue;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import app.swapr.e2e.TestUser;
import io.restassured.path.json.JsonPath;
import io.restassured.response.ValidatableResponse;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class Feed {

  static final String PATH = "/v1/feed";
  static final int MAX_LIMIT = 50;

  private static final int MAX_PAGES = 200;

  private Feed() {
  }

  record Page(List<Map<String, Object>> items, String nextCursor) {

    List<String> ids() {
      return items.stream().map(item -> (String) item.get("listingId")).toList();
    }
  }

  static ValidatableResponse get(TestUser viewer, Map<String, Object> queryParams) {
    return given()
        .spec(Requests.spec(Service.FEED_SERVICE, viewer))
        .queryParams(queryParams)
        .when()
        .get(PATH)
        .then();
  }

  static Page page(TestUser viewer, int limit, String cursor) {
    Map<String, Object> params = new HashMap<>();
    params.put("limit", limit);
    if (cursor != null) {
      params.put("cursor", cursor);
    }
    JsonPath body = get(viewer, params).statusCode(200).extract().jsonPath();
    return new Page(body.getList("items"), body.getString("nextCursor"));
  }

  static List<Page> pagesFrom(TestUser viewer, int limit, String cursor) {
    List<Page> pages = new ArrayList<>();
    String next = cursor;
    do {
      Page page = page(viewer, limit, next);
      pages.add(page);
      next = page.nextCursor();
      assertTrue(pages.size() < MAX_PAGES, "The feed did not end within " + MAX_PAGES + " pages");
    } while (next != null);
    return pages;
  }

  static List<String> ids(List<Page> pages) {
    return pages.stream().flatMap(page -> page.ids().stream()).toList();
  }

  static List<String> allIds(TestUser viewer) {
    return ids(pagesFrom(viewer, MAX_LIMIT, null));
  }

  static List<String> only(List<String> ids, List<String> created) {
    return ids.stream().filter(created::contains).toList();
  }
}
