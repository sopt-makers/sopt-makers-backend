package org.sopt.makers.domain.crew.soptmap.port;

import java.math.BigDecimal;
import java.util.List;

public interface NearbyStationPort {
  List<Long> findNearbyStationIds(BigDecimal latitude, BigDecimal longitude);
}
