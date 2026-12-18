package org.sopt.makers.domain.playground.sopmodam.port;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.sopt.makers.domain.playground.sopmodam.SopmodamUser;
import org.sopt.makers.domain.playground.sopmodam.SopmodamWriter;

public interface SopmodamUserPort {

  Optional<SopmodamUser> findUser(Long userId);

  List<SopmodamUser> findAllBySoptGeneration(int generation);

  Map<Long, SopmodamWriter> getWriters(List<Long> userIds);
}
