package com.metanet4j.sdk.protocol;

import com.metanet4j.base.constants.ProtocolConstant;
import com.metanet4j.bsv.primitives.Hash;
import com.metanet4j.bsv.primitives.Utils;
import com.metanet4j.bsv.script.Script;
import com.metanet4j.bsv.transaction.Transaction;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * BAP/AIP/B/MAP 协议的编解码常量与工具。
 *
 * <p>本类只做协议字节处理，不依赖 Spring、Mongo 或 BSON；调用方通过它读取协议字段，避免直接操作脚本。
 * 解析失败抛 {@link ProtocolException}，由调用方映射为自己的错误语义。
 */
public final class ProtocolCodec {
  /** BAP 协议地址。 */
  public static final String BAP = ProtocolConstant.BAP_PROTOCOL;

  /** AIP 签名协议地址。 */
  public static final String AIP = ProtocolConstant.AIP_PROTOCOL;

  /** B 协议地址。 */
  public static final String B = ProtocolConstant.B_PROTOCOL;

  /** MAP 协议地址。 */
  public static final String MAP = ProtocolConstant.MAP_PROTOCOL;

  private ProtocolCodec() {}

  /**
   * 计算文本的 SHA-256 十六进制摘要。
   *
   * @param text UTF-8 文本
   * @return 小写十六进制摘要
   */
  public static String hash(String text) {
    return hash(text.getBytes(StandardCharsets.UTF_8));
  }

  /**
   * 计算字节的 SHA-256 十六进制摘要。
   *
   * @param bytes 原始字节
   * @return 小写十六进制摘要
   */
  public static String hash(byte[] bytes) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  /**
   * 从链上地址派生 BAP ID。
   *
   * @param address 链上地址
   * @return BAP ID
   */
  public static String bapId(String address) {
    return Utils.toBase58(Hash.ripemd160(Hash.hex(Hash.sha256(address, "utf8")), "hex"));
  }

  /**
   * 校验 BAP ID 的 base58 与 20 字节形态。
   *
   * @param id BAP ID 原值
   * @throws ProtocolException BAP ID 不是 20 字节 base58 形态
   */
  public static void identifier(String id) {
    try {
      if (Utils.fromBase58(id).size() != 20) {
        throw new IllegalArgumentException();
      }
    } catch (Exception e) {
      throw new ProtocolException(ProtocolError.INVALID_IDENTIFIER);
    }
  }

  /**
   * 把协议字段的整数列表还原为字节。
   *
   * @param input 整数列表
   * @return 原始字节
   */
  public static byte[] bytes(List<Integer> input) {
    byte[] out = new byte[input.size()];
    for (int i = 0; i < out.length; i++) {
      out[i] = input.get(i).byteValue();
    }
    return out;
  }

  /**
   * 把字节按 UTF-8 解码为文本。
   *
   * @param data 原始字节
   * @return 文本
   */
  public static String text(byte[] data) {
    return new String(data, StandardCharsets.UTF_8);
  }

  /**
   * 取出交易各输出的锁定脚本十六进制。
   *
   * @param transaction 交易
   * @return 逐输出锁定脚本
   */
  public static List<String> scripts(Transaction transaction) {
    return transaction.outputs.stream().map(output -> output.lockingScript.toHex()).toList();
  }

  /**
   * 解析锁定脚本中 OP_RETURN 之后的协议字段。
   *
   * @param lockingScript 锁定脚本十六进制
   * @return 逐字段原始字节
   * @throws ProtocolException 脚本没有 OP_RETURN，或协议 cell 结构非法
   */
  public static List<byte[]> fields(String lockingScript) {
    var output = Script.fromHex(lockingScript).getChunks();
    var opReturn = output.stream().filter(chunk -> chunk.op == 0x6a).findFirst();
    if (opReturn.isEmpty() || opReturn.get().data == null) {
      throw new ProtocolException(ProtocolError.INVALID_PROTOCOL);
    }
    var payload = Script.fromHex(HexFormat.of().formatHex(bytes(opReturn.get().data)));
    List<byte[]> result = new ArrayList<>();
    for (var chunk : payload.getChunks()) {
      if (chunk.invalidLength || chunk.data == null) {
        throw new ProtocolException(ProtocolError.INVALID_PROTOCOL);
      }
      result.add(bytes(chunk.data));
    }
    return result;
  }

  /**
   * 解析一个 JSON 对象文本，返回保持字段顺序的映射。
   *
   * <p>协议字段（如 BAP ALIAS 的 schema）是普通 JSON；本类不依赖 BSON/Jackson，因此这里提供 一个最小严格 JSON 解析器。
   * 数字按整数、长整数、浮点顺序尝试，与文档模型读取行为一致。
   *
   * @param json JSON 对象文本
   * @return 字段顺序保持的映射
   */
  public static Map<String, Object> jsonObject(String json) {
    JsonParser parser = new JsonParser(json);
    Object value = parser.parseValue();
    parser.skipWhitespace();
    if (!parser.atEnd()) {
      throw new IllegalArgumentException("Trailing JSON content");
    }
    if (!(value instanceof Map<?, ?> document)) {
      throw new IllegalArgumentException("JSON value is not an object");
    }
    Map<String, Object> result = new LinkedHashMap<>();
    for (var entry : document.entrySet()) {
      result.put((String) entry.getKey(), entry.getValue());
    }
    return result;
  }

  /** 最小严格 JSON 解析器：只接受标准 JSON，重复键以后出现的值为准。 */
  private static final class JsonParser {
    private final String json;
    private int index;

    private JsonParser(String json) {
      this.json = json;
    }

    private boolean atEnd() {
      return index >= json.length();
    }

    private void skipWhitespace() {
      while (!atEnd() && Character.isWhitespace(json.charAt(index))) {
        index++;
      }
    }

    private Object parseValue() {
      skipWhitespace();
      if (atEnd()) {
        throw new IllegalArgumentException("Unexpected end of JSON");
      }
      char c = json.charAt(index);
      return switch (c) {
        case '{' -> parseObject();
        case '[' -> parseArray();
        case '"' -> parseString();
        case 't' -> parseLiteral("true", Boolean.TRUE);
        case 'f' -> parseLiteral("false", Boolean.FALSE);
        case 'n' -> parseLiteral("null", null);
        default -> parseNumber();
      };
    }

    private Map<String, Object> parseObject() {
      expect('{');
      Map<String, Object> result = new LinkedHashMap<>();
      skipWhitespace();
      if (!atEnd() && json.charAt(index) == '}') {
        index++;
        return result;
      }
      while (true) {
        skipWhitespace();
        String key = parseString();
        skipWhitespace();
        expect(':');
        result.put(key, parseValue());
        skipWhitespace();
        if (atEnd()) {
          throw new IllegalArgumentException("Unterminated JSON object");
        }
        char c = json.charAt(index++);
        if (c == '}') {
          return result;
        }
        if (c != ',') {
          throw new IllegalArgumentException("Expected ',' or '}'");
        }
      }
    }

    private List<Object> parseArray() {
      expect('[');
      List<Object> result = new ArrayList<>();
      skipWhitespace();
      if (!atEnd() && json.charAt(index) == ']') {
        index++;
        return result;
      }
      while (true) {
        result.add(parseValue());
        skipWhitespace();
        if (atEnd()) {
          throw new IllegalArgumentException("Unterminated JSON array");
        }
        char c = json.charAt(index++);
        if (c == ']') {
          return result;
        }
        if (c != ',') {
          throw new IllegalArgumentException("Expected ',' or ']'");
        }
      }
    }

    private String parseString() {
      expect('"');
      StringBuilder out = new StringBuilder();
      while (true) {
        if (atEnd()) {
          throw new IllegalArgumentException("Unterminated JSON string");
        }
        char c = json.charAt(index++);
        if (c == '"') {
          return out.toString();
        }
        if (c != '\\') {
          if (c < 0x20) {
            throw new IllegalArgumentException("Unescaped control character in JSON string");
          }
          out.append(c);
          continue;
        }
        if (atEnd()) {
          throw new IllegalArgumentException("Unterminated JSON escape");
        }
        char escape = json.charAt(index++);
        switch (escape) {
          case '"' -> out.append('"');
          case '\\' -> out.append('\\');
          case '/' -> out.append('/');
          case 'b' -> out.append('\b');
          case 'f' -> out.append('\f');
          case 'n' -> out.append('\n');
          case 'r' -> out.append('\r');
          case 't' -> out.append('\t');
          case 'u' -> out.append(parseUnicodeEscape());
          default -> throw new IllegalArgumentException("Invalid JSON escape");
        }
      }
    }

    private char parseUnicodeEscape() {
      if (index + 4 > json.length()) {
        throw new IllegalArgumentException("Truncated unicode escape");
      }
      int value = 0;
      for (int i = 0; i < 4; i++) {
        int digit = Character.digit(json.charAt(index++), 16);
        if (digit < 0) {
          throw new IllegalArgumentException("Invalid unicode escape");
        }
        value = value * 16 + digit;
      }
      return (char) value;
    }

    private Object parseLiteral(String literal, Object value) {
      if (!json.startsWith(literal, index)) {
        throw new IllegalArgumentException("Invalid JSON literal");
      }
      index += literal.length();
      return value;
    }

    private Object parseNumber() {
      int start = index;
      if (!atEnd() && (json.charAt(index) == '-' || json.charAt(index) == '+')) {
        index++;
      }
      boolean floating = false;
      while (!atEnd()) {
        char c = json.charAt(index);
        if (c >= '0' && c <= '9') {
          index++;
        } else if (c == '.' || c == 'e' || c == 'E' || c == '-' || c == '+') {
          floating = true;
          index++;
        } else {
          break;
        }
      }
      String token = json.substring(start, index);
      if (token.isEmpty() || "-".equals(token) || "+".equals(token)) {
        throw new IllegalArgumentException("Invalid JSON number");
      }
      if (!floating) {
        try {
          return Integer.parseInt(token);
        } catch (NumberFormatException ignored) {
          // 超出 32 位继续尝试长整数。
        }
        try {
          return Long.parseLong(token);
        } catch (NumberFormatException ignored) {
          // 超出 64 位按浮点解析，与文档模型的降级一致。
        }
      }
      try {
        return Double.parseDouble(token);
      } catch (NumberFormatException e) {
        throw new IllegalArgumentException("Invalid JSON number", e);
      }
    }

    private void expect(char expected) {
      if (atEnd() || json.charAt(index) != expected) {
        throw new IllegalArgumentException("Expected '" + expected + "'");
      }
      index++;
    }
  }
}
