package app.swapr.e2e;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.net.URI;
import java.net.http.HttpRequest;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

final class CreatedUsers implements AutoCloseable {

  static final CreatedUsers INSTANCE = new CreatedUsers();

  private static final Logger LOG = System.getLogger(CreatedUsers.class.getName());
  private static final int NO_CONTENT = 204;
  private static final String LOCAL_HOST = "localhost";

  private final Map<UUID, TestUser> users = new LinkedHashMap<>();

  private CreatedUsers() {
  }

  synchronized void record(UUID id, String email) {
    users.put(id, new TestUser(id, email, null));
  }

  synchronized void signedIn(TestUser user) {
    users.put(user.id(), user);
  }

  @Override
  public void close() {
    List<TestUser> toDelete;
    synchronized (this) {
      toDelete = List.copyOf(users.values());
      users.clear();
    }
    if (toDelete.isEmpty()) {
      return;
    }
    List<Service> dataServices = new ArrayList<>();
    for (Service service : Service.values()) {
      if (service.userDataDeletion().isPresent()) {
        dataServices.add(service);
      }
    }
    Set<Service> localServices = localServices(dataServices);
    Optional<String> token = Config.get(Config.INTERNAL_TOKEN);
    Set<Service> withoutToken = EnumSet.noneOf(Service.class);
    List<String> failures = new ArrayList<>();
    int dataDeleted = 0;
    int dataSkipped = 0;
    int usersDeleted = 0;
    for (TestUser user : toDelete) {
      for (Service service : dataServices) {
        UserDataDeletion deletion = service.userDataDeletion().orElseThrow();
        if (user.accessToken() == null || localServices.contains(service)) {
          dataSkipped++;
        } else if (deletion.internal() && token.isEmpty()) {
          withoutToken.add(service);
        } else {
          Optional<String> failure = deleteData(service, deletion, user, token);
          if (failure.isEmpty()) {
            dataDeleted++;
          } else {
            failures.add(service.displayName() + ", user " + user.id() + ": " + failure.get());
          }
        }
      }
      Optional<String> failure = SupabaseAuth.deleteUser(user.id());
      if (failure.isEmpty()) {
        usersDeleted++;
      } else {
        failures.add("Supabase, user " + user.id() + ": " + failure.get());
      }
    }
    if (!withoutToken.isEmpty()) {
      failures.add(String.join(", ", withoutToken.stream().map(Service::displayName).toList())
          + ": setting " + Config.INTERNAL_TOKEN + " is missing");
    }
    int dataTotal = toDelete.size() * dataServices.size() - dataSkipped;
    LOG.log(Level.INFO, "Test user cleanup: deleted user data " + dataDeleted + " of " + dataTotal
        + " time(s), skipped " + dataSkipped + ", and deleted " + usersDeleted + " of " + toDelete.size()
        + " user(s)");
    if (!failures.isEmpty()) {
      String message = "Test user cleanup failed:\n  - " + String.join("\n  - ", failures);
      LOG.log(Level.ERROR, message);
      throw new IllegalStateException(message);
    }
  }

  /** Internal deletions exist only under the qa profile, so a service on localhost has none. */
  private static Set<Service> localServices(List<Service> services) {
    Set<Service> local = EnumSet.noneOf(Service.class);
    for (Service service : services) {
      if (service.userDataDeletion().orElseThrow().internal()
          && LOCAL_HOST.equals(URI.create(service.baseUrl()).getHost())) {
        local.add(service);
        LOG.log(Level.INFO, "Skipping " + service.displayName() + " user data deletion on " + LOCAL_HOST
            + ": the deletion exists only in qa"
            + (service == Service.LISTING_SERVICE ? "; photo files may remain in the QA bucket" : ""));
      }
    }
    return local;
  }

  private static Optional<String> deleteData(Service service, UserDataDeletion deletion, TestUser user,
      Optional<String> token) {
    return Deletions.run(() -> {
      String path = deletion.path().replace("{userId}", user.id().toString());
      HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(service.baseUrl() + path))
          .timeout(Deletions.REQUEST_TIMEOUT)
          .DELETE();
      if (deletion.internal()) {
        request.header("X-Internal-Token", token.orElseThrow());
      } else {
        request.header("Authorization", "Bearer " + user.accessToken());
      }
      return request.build();
    }, status -> status == NO_CONTENT);
  }
}
