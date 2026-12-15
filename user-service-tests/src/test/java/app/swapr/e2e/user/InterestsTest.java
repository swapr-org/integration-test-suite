package app.swapr.e2e.user;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;

import app.swapr.e2e.Requests;
import app.swapr.e2e.Service;
import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class InterestsTest {

  @Test
  void savedInterestsAtSeveralLevelsAreReadBackSortedWithoutDuplicates() {
    TestUser user = TestUsers.create();
    Interests.Levels branch = Interests.branches(user).get(0);
    List<String> expected = Interests.sorted(branch.root(), branch.subtopic(), branch.leaf());

    Interests.put(user, List.of(branch.leaf(), branch.root(), branch.subtopic(), branch.root()))
        .statusCode(200)
        .body("categoryIds", equalTo(expected));

    Interests.get(user)
        .statusCode(200)
        .body("categoryIds", equalTo(expected));
  }

  @Test
  void savingSecondSetReplacesTheFirst() {
    TestUser user = TestUsers.create();
    List<Interests.Levels> branches = Interests.branches(user);
    Interests.Levels first = branches.get(0);
    Interests.Levels second = branches.get(branches.size() - 1);

    Interests.put(user, List.of(first.root(), first.leaf())).statusCode(200);
    Interests.put(user, List.of(second.subtopic())).statusCode(200)
        .body("categoryIds", contains(second.subtopic().toString()));

    Interests.get(user)
        .statusCode(200)
        .body("categoryIds", contains(second.subtopic().toString()));
  }

  @Test
  void freshUserHasNoInterestsAndIsNotOnboardedUntilTheySave() {
    TestUser user = TestUsers.create();

    Interests.get(user)
        .statusCode(200)
        .body("categoryIds", empty());
    onboarded(user, false);

    Interests.put(user, List.of(Interests.branches(user).get(0).leaf())).statusCode(200);
    onboarded(user, true);
  }

  @Test
  void twoUsersEachReadBackOnlyTheirOwnInterests() {
    TestUser first = TestUsers.create();
    TestUser second = TestUsers.create();
    List<Interests.Levels> branches = Interests.branches(first);
    UUID firstChoice = branches.get(0).leaf();
    UUID secondChoice = branches.get(branches.size() - 1).leaf();

    Interests.put(first, List.of(firstChoice)).statusCode(200);
    Interests.put(second, List.of(secondChoice)).statusCode(200);

    Interests.get(first).statusCode(200).body("categoryIds", contains(firstChoice.toString()));
    Interests.get(second).statusCode(200).body("categoryIds", contains(secondChoice.toString()));
  }

  @Test
  void deletingMyProfileRemovesMyInterestsAndOnboarding() {
    TestUser user = TestUsers.create();
    Interests.put(user, List.of(Interests.branches(user).get(0).leaf())).statusCode(200);

    given()
        .spec(Requests.spec(Service.USER_SERVICE, user))
        .when()
        .delete("/v1/users/me")
        .then()
        .statusCode(204);

    Interests.get(user)
        .statusCode(200)
        .body("categoryIds", empty());
    onboarded(user, false);
  }

  private static void onboarded(TestUser user, boolean expected) {
    given()
        .spec(Requests.spec(Service.USER_SERVICE, user))
        .when()
        .get("/v1/users/me")
        .then()
        .statusCode(200)
        .body("onboarded", equalTo(expected));
  }
}
