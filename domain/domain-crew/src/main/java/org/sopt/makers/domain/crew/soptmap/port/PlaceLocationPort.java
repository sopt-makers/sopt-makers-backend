package org.sopt.makers.domain.crew.soptmap.port;

import org.sopt.makers.domain.crew.soptmap.PlaceLocation;

public interface PlaceLocationPort {
  PlaceLocation resolve(String address);
}
