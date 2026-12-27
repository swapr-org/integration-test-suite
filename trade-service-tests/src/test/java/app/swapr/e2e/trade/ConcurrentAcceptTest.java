package app.swapr.e2e.trade;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.oneOf;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import io.restassured.response.ValidatableResponse;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

class ConcurrentAcceptTest {

  @Test
  void onlyOneOfTwoSimultaneousAcceptsSharingAnItemSucceeds() throws InterruptedException, ExecutionException {
    TestUser a = TestUsers.create();
    TestUser b = TestUsers.create();
    TestUser c = TestUsers.create();
    String a1 = Listings.create(a, "Chalk bag");
    String b1 = Listings.create(b, "Rope");
    String c1 = Listings.create(c, "Helmet");
    String toB = Offers.createId(a, b1, List.of(a1), List.of());
    String toC = Offers.createId(a, c1, List.of(a1), List.of());
    CountDownLatch start = new CountDownLatch(1);
    Future<ValidatableResponse> first;
    Future<ValidatableResponse> second;

    try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
      first = executor.submit(() -> accept(start, b, toB));
      second = executor.submit(() -> accept(start, c, toC));
      start.countDown();
    }

    boolean firstWon = first.get().extract().statusCode() == 200;
    ValidatableResponse winner = firstWon ? first.get() : second.get();
    ValidatableResponse loser = firstWon ? second.get() : first.get();
    winner.statusCode(200).body("status", equalTo("ACCEPTED"));
    loser.statusCode(409);
    Offers.get(a, firstWon ? toB : toC).statusCode(200).body("status", equalTo("ACCEPTED"));
    Offers.get(a, firstWon ? toC : toB).statusCode(200).body("status", oneOf("INVALID", "CANCELLED"));
    Listings.get(firstWon ? c : b, firstWon ? c1 : b1).statusCode(200).body("status", equalTo("AVAILABLE"));
  }

  private static ValidatableResponse accept(CountDownLatch start, TestUser user, String id)
      throws InterruptedException {
    start.await();
    return Offers.accept(user, id);
  }
}
