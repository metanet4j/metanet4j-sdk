package com.metanet4j.sdk.protocol;

/** 协议解析失败的类别；不绑定 HTTP 状态码或任何对外错误码。 */
public enum ProtocolError {
  /** 首输出没有可解析的 OP_RETURN 协议 cell，或协议 cell 结构非法。 */
  INVALID_PROTOCOL,
  /** BAP ID 不是 20 字节 base58 形态。 */
  INVALID_IDENTIFIER
}
