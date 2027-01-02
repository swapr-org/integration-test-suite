package app.swapr.e2e;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;
import java.util.function.IntPredicate;
import java.util.function.Supplier;

final class Deletions {

  static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(30);

  private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
  private static final Duration RETRY_DELAY = Duration.ofSeconds(2);
  private static final int MAX_ATTEMPTS = 3;
  private static final HttpClient CLIENT = HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build();

  private Deletions() {
  }

  /** Sends the deletion, retrying transient failures, and returns why it failed, if it did. */
  static Optional<String> run(Supplier<HttpRequest> request, IntPredicate deleted) {
    try {
      HttpRequest built = request.get();
      for (int attempt = 1; ; attempt++) {
        String failure;
        try {
          int status = CLIENT.send(built, HttpResponse.BodyHandlers.discarding()).statusCode();
          if (deleted.test(status)) {
            return Optional.empty();
          }
          failure = "HTTP " + status;
          if (status / 100 != 5) {
            return Optional.of(failure);
          }
        } catch (IOException e) {
          failure = e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage());
        }
        if (attempt == MAX_ATTEMPTS) {
          return Optional.of(failure);
        }
        Thread.sleep(RETRY_DELAY);
      }
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return Optional.of("interrupted");
    } catch (RuntimeException e) {
      // The message of an invalid request can contain a header value, and CI logs are public.
      return Optional.of(e.getClass().getSimpleName());
    }
  }
}
