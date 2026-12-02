package com.metanet4j.sdk.protocol;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.metanet4j.bsv.transaction.Transaction;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProtocolClassifierTest {

  @Test
  void classifiesIdentityTransactionAsBap() {
    String script =
        ProtocolVectors.opReturnScript(
            List.of(ProtocolVectors.bytes(ProtocolCodec.BAP), ProtocolVectors.bytes("ID")));

    assertEquals(TransactionRoute.BAP, ProtocolClassifier.classify(tx(script)));
  }

  @Test
  void classifiesAliasTransactionAsBap() {
    String script =
        ProtocolVectors.opReturnScript(
            List.of(ProtocolVectors.bytes(ProtocolCodec.BAP), ProtocolVectors.bytes("ALIAS")));

    assertEquals(TransactionRoute.BAP, ProtocolClassifier.classify(tx(script)));
  }

  @Test
  void classifiesMarkdownContentAsContent() {
    String script = contentScript("hello", "text/markdown");

    assertEquals(TransactionRoute.CONTENT, ProtocolClassifier.classify(tx(script)));
  }

  @Test
  void classifiesImageTransactionAsAsset() {
    String script = contentScript("image", "image/png");

    assertEquals(TransactionRoute.ASSET, ProtocolClassifier.classify(tx(script)));
  }

  @Test
  void classifiesOtherMimeAsUnsupportedMime() {
    String script = contentScript("hello", "text/plain");

    assertEquals(TransactionRoute.UNSUPPORTED_MIME, ProtocolClassifier.classify(tx(script)));
  }

  @Test
  void classifiesNonProtocolOutputAsUnsupported() {
    String script = ProtocolVectors.opReturnScript(List.of(ProtocolVectors.bytes("HELLO")));

    assertEquals(TransactionRoute.UNSUPPORTED, ProtocolClassifier.classify(tx(script)));
  }

  @Test
  void classifiesShortBFieldsAsUnsupported() {
    String script =
        ProtocolVectors.opReturnScript(
            List.of(ProtocolVectors.bytes(ProtocolCodec.B), ProtocolVectors.bytes("hello")));

    assertEquals(TransactionRoute.UNSUPPORTED, ProtocolClassifier.classify(tx(script)));
  }

  @Test
  void acceptsOpFalseReturnPrefix() {
    String script =
        "00"
            + ProtocolVectors.opReturnScript(
                List.of(ProtocolVectors.bytes(ProtocolCodec.BAP), ProtocolVectors.bytes("ID")));

    assertEquals(TransactionRoute.BAP, ProtocolClassifier.classify(tx(script)));
  }

  @Test
  void rejectsFirstOutputWithoutOpReturn() {
    Transaction transaction =
        ProtocolVectors.transaction("76a914" + "11".repeat(20) + "88ac");

    ProtocolException error =
        assertThrows(ProtocolException.class, () -> ProtocolClassifier.classify(transaction));
    assertEquals(ProtocolError.INVALID_PROTOCOL, error.error());
  }

  @Test
  void rejectsTransactionWithoutOutputs() {
    Transaction transaction =
        Transaction.fromHex(ProtocolVectors.transactionHexWithoutOutputs());

    ProtocolException error =
        assertThrows(ProtocolException.class, () -> ProtocolClassifier.classify(transaction));
    assertEquals(ProtocolError.INVALID_PROTOCOL, error.error());
  }

  private static String contentScript(String body, String mime) {
    return ProtocolVectors.opReturnScript(
        List.of(
            ProtocolVectors.bytes(ProtocolCodec.B),
            ProtocolVectors.bytes(body),
            ProtocolVectors.bytes(mime),
            ProtocolVectors.bytes("utf-8")));
  }

  private static Transaction tx(String script) {
    return ProtocolVectors.transaction(script);
  }
}
