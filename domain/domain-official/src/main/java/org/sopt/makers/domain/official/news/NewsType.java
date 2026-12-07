package org.sopt.makers.domain.official.news;

import java.net.URI;
import java.util.Locale;
import java.util.Set;

public enum NewsType {
  BLOG,
  INSTAGRAM,
  OTHER;
  private static final Set<String> BLOG_DOMAINS =
      Set.of(
          "blog.naver.com",
          "tistory.com",
          "velog.io",
          "brunch.co.kr",
          "medium.com",
          "blog.sopt.org");

  public static NewsType fromLink(String link) {
    try {
      String host = URI.create(link).getHost();
      if (host == null) return OTHER;
      host = host.toLowerCase(Locale.ROOT);
      if (matches(host, "instagram.com")) return INSTAGRAM;
      for (String domain : BLOG_DOMAINS) if (matches(host, domain)) return BLOG;
    } catch (IllegalArgumentException | NullPointerException ignored) {
      return OTHER;
    }
    return OTHER;
  }

  private static boolean matches(String host, String domain) {
    return host.equals(domain) || host.endsWith("." + domain);
  }
}
