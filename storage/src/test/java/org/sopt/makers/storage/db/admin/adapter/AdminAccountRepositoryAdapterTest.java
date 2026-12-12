package org.sopt.makers.storage.db.admin.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.sopt.makers.domain.admin.auth.AdminAccount;
import org.sopt.makers.domain.admin.auth.AdminAccountType;
import org.sopt.makers.storage.support.AdminJpaTestConfig;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ContextConfiguration;

@DataJpaTest
@ContextConfiguration(classes = AdminJpaTestConfig.class)
@Import(AdminAccountRepositoryAdapter.class)
class AdminAccountRepositoryAdapterTest {

  @Autowired private AdminAccountRepositoryAdapter adapter;

  @Test
  @DisplayName("여러 id를 한 번에 읽고, 없는 id는 결과에서 빠진다")
  void findsAllByIds() {
    AdminAccount first = adapter.save(account("a@sopt.org", "메이커스"));
    AdminAccount second = adapter.save(account("b@sopt.org", "솝트"));

    List<AdminAccount> found = adapter.findAllByIds(List.of(first.id(), second.id(), -1L));

    assertThat(found).extracting(AdminAccount::name).containsExactlyInAnyOrder("메이커스", "솝트");
  }

  private static AdminAccount account(String email, String name) {
    return new AdminAccount(null, email, "encoded", name, AdminAccountType.MAKERS);
  }
}
