package app.swapr.e2e.user;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import io.restassured.path.json.JsonPath;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RankingProfilesTest {

  private static final double ZURICH_LATITUDE = 47.36667;
  private static final double ZURICH_LONGITUDE = 8.55;
  private static final double COORDINATE_TOLERANCE = 0.0001;
  private static final int OTHER_RADIUS_KM = 15;
  private static final int DEFAULT_RADIUS_KM = 25;
  private static final double SELECTED_LEAF_WEIGHT = 1.0;
  private static final double SELECTED_PARENT_WEIGHT = 0.5;

  @Test
  void oneUsersCityCentreRadiusAndWeightedInterestsAreReturned() {
    TestUser user = TestUsers.create();
    Profiles.setUp(user, "Ranked");
    Interests.Levels branch = Interests.branches(user).get(0);
    Interests.put(user, List.of(branch.leaf(), branch.subtopic())).statusCode(200);
    List<String> expectedIds = Interests.sorted(branch.leaf(), branch.subtopic());

    JsonPath response = RankingProfiles.get(user.id())
        .statusCode(200)
        .body("users.id", contains(user.id().toString()))
        .body("users[0].radiusKm", equalTo(Profiles.RADIUS_KM))
        .body("users[0].interests.categoryId", contains(expectedIds.toArray()))
        .extract()
        .jsonPath();

    assertEquals(ZURICH_LATITUDE, response.getDouble("users[0].location.latitude"), COORDINATE_TOLERANCE);
    assertEquals(ZURICH_LONGITUDE, response.getDouble("users[0].location.longitude"), COORDINATE_TOLERANCE);
    List<Double> expectedWeights = expectedIds.stream()
        .map(id -> id.equals(branch.leaf().toString()) ? SELECTED_LEAF_WEIGHT : SELECTED_PARENT_WEIGHT)
        .toList();
    assertEquals(expectedWeights, response.getList("users[0].interests.weight", Double.class));
  }

  @Test
  void manyUsersAreReturnedEachWithTheirOwnDataAndUnknownIdsAreLeftOut() {
    TestUser first = TestUsers.create();
    TestUser second = TestUsers.create();
    Profiles.setUp(first, "First");
    Map<String, Object> city = Profiles.setUp(second, "Second");
    given()
        .spec(Requests.spec(Service.USER_SERVICE, second))
        .body(Profiles.body("Second", city.get("id"), OTHER_RADIUS_KM))
        .when()
        .put("/v1/users/me")
        .then()
        .statusCode(200);
    List<Interests.Levels> branches = Interests.branches(first);
    UUID firstChoice = branches.get(0).leaf();
    UUID secondChoice = branches.get(branches.size() - 1).leaf();
    Interests.put(first, List.of(firstChoice)).statusCode(200);
    Interests.put(second, List.of(secondChoice)).statusCode(200);

    String firstUser = "users.find { it.id == '" + first.id() + "' }";
    String secondUser = "users.find { it.id == '" + second.id() + "' }";
    RankingProfiles.get(first.id(), UUID.randomUUID(), second.id())
        .statusCode(200)
        .body("users", hasSize(2))
        .body("users.id", containsInAnyOrder(first.id().toString(), second.id().toString()))
        .body(firstUser + ".radiusKm", equalTo(Profiles.RADIUS_KM))
        .body(firstUser + ".interests.categoryId", contains(firstChoice.toString()))
        .body(secondUser + ".radiusKm", equalTo(OTHER_RADIUS_KM))
        .body(secondUser + ".interests.categoryId", contains(secondChoice.toString()));
  }

  @Test
  void userWithoutCityOrInterestsHasNullLocationDefaultRadiusAndNoInterests() {
    TestUser user = TestUsers.create();
    given()
        .spec(Requests.spec(Service.USER_SERVICE, user))
        .when()
        .get("/v1/users/me")
        .then()
        .statusCode(200);

    RankingProfiles.get(user.id())
        .statusCode(200)
        .body("users.id", contains(user.id().toString()))
        .body("users[0]", hasKey("location"))
        .body("users[0].location", nullValue())
        .body("users[0].radiusKm", equalTo(DEFAULT_RADIUS_KM))
        .body("users[0].interests", empty());
  }

  @Test
  void onlyAnUnknownIdGivesAnEmptyList() {
    RankingProfiles.get(UUID.randomUUID())
        .statusCode(200)
        .body("users", empty());
  }
}
