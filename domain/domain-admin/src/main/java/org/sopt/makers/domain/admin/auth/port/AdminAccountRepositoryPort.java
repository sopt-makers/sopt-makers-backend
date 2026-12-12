package org.sopt.makers.domain.admin.auth.port;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.sopt.makers.domain.admin.auth.AdminAccount;

public interface AdminAccountRepositoryPort {

  AdminAccount save(AdminAccount adminAccount);

  Optional<AdminAccount> findById(Long id);

  /** 없는 id는 결과에서 빠진다. */
  List<AdminAccount> findAllByIds(Collection<Long> ids);

  Optional<AdminAccount> findByEmail(String email);

  boolean existsByEmail(String email);
}
