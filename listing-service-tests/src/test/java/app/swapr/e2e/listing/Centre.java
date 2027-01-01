package app.swapr.e2e.listing;

import app.swapr.e2e.TestUser;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

record Centre(double latitude, double longitude) {

  private static final double KM_PER_DEGREE = 111.2;
  private static final int MAX_BROWSE_LIMIT = 50;

  static Centre random() {
    ThreadLocalRandom random = ThreadLocalRandom.current();
    return new Centre(random.nextDouble(-50, -40), random.nextDouble(-140, -110));
  }

  double latitudeKmNorth(double km) {
    return latitude + km / KM_PER_DEGREE;
  }

  String create(TestUser user, String title, double km, String categoryId) {
    return Listings.createIdAt(user, title, latitudeKmNorth(km), longitude, categoryId);
  }

  Map<String, Object> params(int radiusKm) {
    Map<String, Object> params = new HashMap<>();
    params.put("latitude", latitude);
    params.put("longitude", longitude);
    params.put("radiusKm", radiusKm);
    return params;
  }

  Map<String, Object> browseParams(int radiusKm) {
    Map<String, Object> params = params(radiusKm);
    params.put("limit", MAX_BROWSE_LIMIT);
    return params;
  }
}
