package com.metanet4j.sdk.protocol;

import com.metanet4j.bsv.transaction.Transaction;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.List;

/** 协议层测试向量：手工拼 OP_RETURN 脚本与最小交易，不依赖业务测试资源。 */
final class ProtocolVectors {
  private ProtocolVectors() {}

  static byte[] bytes(String value) {
    return value.getBytes(StandardCharsets.UTF_8);
  }

  static String opReturnScript(List<byte[]> fields) {
    StringBuilder script = new StringBuilder("6a");
    for (byte[] field : fields) {
      script.append(push(field));
    }
    return script.toString();
  }

  static String transactionHex(String script) {
    StringBuilder raw = new StringBuilder("01000000");
    raw.append("01").append("01".repeat(32)).append("00000000").append("00").append("ffffffff");
    raw.append("01").append("0000000000000000");
    raw.append(String.format("%02x", HexFormat.of().parseHex(script).length)).append(script);
    raw.append("00000000");
    return raw.toString();
  }

  static String transactionHexWithoutOutputs() {
    return "01000000" + "01" + "01".repeat(32) + "00000000" + "00" + "ffffffff" + "00" + "00000000";
  }

  static Transaction transaction(String script) {
    return Transaction.fromHex(transactionHex(script));
  }

  private static String push(byte[] data) {
    if (data.length > 75) {
      throw new IllegalArgumentException("测试向量的单字段长度不超过 75 字节");
    }
    return String.format("%02x", data.length) + HexFormat.of().formatHex(data);
  }
}
