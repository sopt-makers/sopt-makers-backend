package org.sopt.makers.clients.s3;

import java.util.Arrays;

final class CrewCsv {
  private CrewCsv() {}

  static void row(StringBuilder csv, String... cells) {
    csv.append(
            Arrays.stream(cells)
                .map(cell -> "\"" + cell.replace("\"", "\"\"") + "\"")
                .collect(java.util.stream.Collectors.joining(",")))
        .append("\n");
  }

  static String text(String value, boolean forceText) {
    if (value == null || value.isEmpty()) return "";
    char first = value.charAt(0);
    boolean unsafe =
        "=+-@＝＋－＠".indexOf(first) >= 0
            || first <= '\u0020'
            || Character.isWhitespace(first)
            || Character.isSpaceChar(first)
            || first == '\uFEFF';
    return forceText || unsafe ? "\t" + value : value;
  }
}
