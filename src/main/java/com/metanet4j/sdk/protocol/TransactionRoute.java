package com.metanet4j.sdk.protocol;

/** 交易级分流结论：按首个输出的首个协议 cell 分类。 */
public enum TransactionRoute {
  /** BAP 协议输出。 */
  BAP,
  /** B 协议 + {@code text/markdown}。 */
  CONTENT,
  /** B 协议 + {@code image/*}。 */
  ASSET,
  /** B 协议 + 其他 MIME；由调用方决定如何处理。 */
  UNSUPPORTED_MIME,
  /** 首输出没有可识别的协议 cell；由调用方决定如何处理。 */
  UNSUPPORTED
}
