package app.swapr.e2e.listing;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;

import app.swapr.e2e.TestUser;
import app.swapr.e2e.TestUsers;
import io.restassured.response.Response;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

class ConcurrentTradeTest {

  @Test
  void onlyOneOfTwoSimultaneousTradesSharingAnItemSucceeds() throws InterruptedException, ExecutionException {
    TestUser owner = TestUsers.create();
    String shared = Listings.createId(owner, "Shared");
    String firstOwn = Listings.createId(owner, "First");
    String secondOwn = Listings.createId(owner, "Second");
    CountDownLatch start = new CountDownLatch(1);
    Future<Response> first;
    Future<Response> second;

    try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
      first = executor.submit(() -> trade(start, UUID.randomUUID(), List.of(shared, firstOwn)));
      second = executor.submit(() -> trade(start, UUID.randomUUID(), List.of(shared, secondOwn)));
      start.countDown();
    }

    boolean firstWon = first.get().statusCode() == 204;
    Response winner = firstWon ? first.get() : second.get();
    Response loser = firstWon ? second.get() : first.get();
    winner.then().statusCode(204);
    loser.then().statusCode(409).body("itemIds", contains(shared));
    Listings.get(owner, firstWon ? secondOwn : firstOwn).statusCode(200).body("status", equalTo("AVAILABLE"));
  }

  @Test
  void sameTradeSentTwiceAtOnceSucceedsBothTimes() throws InterruptedException, ExecutionException {
    TestUser owner = TestUsers.create();
    String first = Listings.createId(owner, "First");
    String second = Listings.createId(owner, "Second");
    UUID tradeId = UUID.randomUUID();
    CountDownLatch start = new CountDownLatch(1);
    List<Future<Response>> responses;

    try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
      responses = List.of(
          executor.submit(() -> trade(start, tradeId, List.of(first, second))),
          executor.submit(() -> trade(start, tradeId, List.of(first, second))));
      start.countDown();
    }

    assertTraded(responses.get(0).get());
    assertTraded(responses.get(1).get());
  }

  private static void assertTraded(Response response) {
    assertEquals(204, response.statusCode(),
        () -> "Status " + response.statusCode() + " with body: " + response.asString());
  }

  private static Response trade(CountDownLatch start, UUID tradeId, List<String> itemIds) throws InterruptedException {
    start.await();
    return Trades.trade(tradeId, itemIds);
  }
}
