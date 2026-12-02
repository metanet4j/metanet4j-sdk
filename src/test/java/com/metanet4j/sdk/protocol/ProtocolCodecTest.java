package com.metanet4j.sdk.protocol;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.metanet4j.bsv.transaction.Transaction;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ProtocolCodecTest {

  @Test
  void hashesTextAsLowercaseSha256Hex() {
    assertEquals(
        "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
        ProtocolCodec.hash("abc"));
  }

  @Test
  void hashesBytesWithUtf8TextEquivalence() {
    assertEquals(ProtocolCodec.hash("abc"), ProtocolCodec.hash(ProtocolVectors.bytes("abc")));
  }

  @Test
  void derivedBapIdPassesIdentifierValidation() {
    String address = "1BgGZ9tcN4rm9KBzDn7KprQz87SZ26SAMH";

    ProtocolCodec.identifier(ProtocolCodec.bapId(address));
  }

  @Test
  void rejectsIdentifierThatIsNotTwentyByteBase58() {
    ProtocolException notBase58 =
        assertThrows(ProtocolException.class, () -> ProtocolCodec.identifier("not-a-bap-id"));
    assertEquals(ProtocolError.INVALID_IDENTIFIER, notBase58.error());

    ProtocolException wrongLength =
        assertThrows(
            ProtocolException.class,
            () -> ProtocolCodec.identifier("1BgGZ9tcN4rm9KBzDn7KprQz87SZ26SAMH"));
    assertEquals(ProtocolError.INVALID_IDENTIFIER, wrongLength.error());
  }

  @Test
  void roundTripsBytesAndText() {
    byte[] raw = ProtocolVectors.bytes("hello");

    assertArrayEquals(raw, ProtocolCodec.bytes(toIntegers(raw)));
    assertEquals("hello", ProtocolCodec.text(raw));
  }

  @Test
  void returnsEachOutputLockingScript() {
    String script =
        ProtocolVectors.opReturnScript(List.of(ProtocolVectors.bytes(ProtocolCodec.BAP)));
    Transaction transaction = ProtocolVectors.transaction(script);

    assertEquals(List.of(script), ProtocolCodec.scripts(transaction));
  }

  @Test
  void parsesOpReturnCells() {
    List<byte[]> fields =
        List.of(
            ProtocolVectors.bytes(ProtocolCodec.B),
            ProtocolVectors.bytes("hello"),
            ProtocolVectors.bytes("text/markdown"),
            ProtocolVectors.bytes("utf-8"));
    String script = ProtocolVectors.opReturnScript(fields);

    List<byte[]> parsed = ProtocolCodec.fields(script);

    assertEquals(fields.size(), parsed.size());
    for (int index = 0; index < fields.size(); index++) {
      assertArrayEquals(fields.get(index), parsed.get(index));
    }
  }

  @Test
  void parsesOpFalseReturnPrefix() {
    String script =
        "00"
            + ProtocolVectors.opReturnScript(
                List.of(ProtocolVectors.bytes(ProtocolCodec.B), ProtocolVectors.bytes("hello")));

    List<byte[]> parsed = ProtocolCodec.fields(script);

    assertEquals(2, parsed.size());
    assertEquals(ProtocolCodec.B, ProtocolCodec.text(parsed.getFirst()));
  }

  @Test
  void rejectsScriptWithoutOpReturn() {
    ProtocolException error =
        assertThrows(
            ProtocolException.class,
            () -> ProtocolCodec.fields("76a914" + "11".repeat(20) + "88ac"));
    assertEquals(ProtocolError.INVALID_PROTOCOL, error.error());
  }

  @Test
  void rejectsTruncatedPushDataCell() {
    ProtocolException error =
        assertThrows(ProtocolException.class, () -> ProtocolCodec.fields("6a4c0a11"));
    assertEquals(ProtocolError.INVALID_PROTOCOL, error.error());
  }

  @Test
  void parsesJsonObjectWithFieldOrderAndNumbers() {
    Map<String, Object> document = ProtocolCodec.jsonObject("{\"b\":1,\"a\":[true,null,\"x\"]}");

    assertEquals(List.of("b", "a"), List.copyOf(document.keySet()));
    assertEquals(Integer.valueOf(1), document.get("b"));
    assertEquals(Arrays.asList(true, null, "x"), document.get("a"));
  }

  @Test
  void rejectsJsonThatIsNotAnObject() {
    assertThrows(IllegalArgumentException.class, () -> ProtocolCodec.jsonObject("[1]"));
    assertThrows(IllegalArgumentException.class, () -> ProtocolCodec.jsonObject("{\"a\":1}x"));
  }

  private static List<Integer> toIntegers(byte[] raw) {
    List<Integer> values = new ArrayList<>();
    for (byte value : raw) {
      values.add((int) value);
    }
    return values;
  }
}
