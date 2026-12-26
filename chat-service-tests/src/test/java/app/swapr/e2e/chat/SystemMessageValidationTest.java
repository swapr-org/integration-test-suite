package app.swapr.e2e.chat;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SystemMessageValidationTest {

  @Test
  void invalidSystemMessagesAreRejectedNamingEveryField() {
    SystemMessages.post(Map.of("body", "   "))
        .statusCode(400)
        .body("errors.field",
            containsInAnyOrder("listingId", "ownerId", "interestedUserId", "offerId", "body"));

    UUID userId = UUID.randomUUID();
    SystemMessages.post(SystemMessages.body(
            UUID.randomUUID().toString(), userId, userId, UUID.randomUUID(), "Offer made"))
        .statusCode(400)
        .body("errors.field", contains("interestedUserId"));
  }
}
