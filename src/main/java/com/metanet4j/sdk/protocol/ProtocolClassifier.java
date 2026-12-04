package com.metanet4j.sdk.protocol;

import com.metanet4j.bsv.transaction.Transaction;
import java.util.List;

/**
 * 按首个输出的首个协议 cell 对交易做交易级分类，供调用方选择后续解析分支。
 *
 * <p>分类只读协议地址与 B 的 MIME 字段，与 {@code reference/bap-master} 的字段布局一致；同时接受 {@code 6a} 与
 * {@code 006a} 前缀（签名原文仍以 {@code 0x6a} 起始，由各协议解析器处理）。
 */
public final class ProtocolClassifier {
  private static final String MARKDOWN = "text/markdown";
  private static final String IMAGE_PREFIX = "image/";

  private ProtocolClassifier() {}

  /**
   * 分类一笔已解析交易。
   *
   * @param transaction 原交易
   * @return 交易级分类
   * @throws ProtocolException 首输出没有 OP_RETURN 协议 cell
   */
  public static TransactionRoute classify(Transaction transaction) {
    if (transaction.outputs.isEmpty()) {
      throw new ProtocolException(ProtocolError.INVALID_PROTOCOL);
    }
    List<byte[]> fields =
        ProtocolCodec.fields(transaction.outputs.getFirst().lockingScript.toHex());
    if (fields.isEmpty()) {
      return TransactionRoute.UNSUPPORTED;
    }
    String protocol = ProtocolCodec.text(fields.getFirst());
    if (ProtocolCodec.BAP.equals(protocol)) {
      return TransactionRoute.BAP;
    }
    if (!ProtocolCodec.B.equals(protocol) || fields.size() < 3) {
      return TransactionRoute.UNSUPPORTED;
    }
    String mime = ProtocolCodec.text(fields.get(2));
    if (MARKDOWN.equals(mime)) {
      return TransactionRoute.CONTENT;
    }
    if (mime.startsWith(IMAGE_PREFIX)) {
      return TransactionRoute.ASSET;
    }
    return TransactionRoute.UNSUPPORTED_MIME;
  }
}
