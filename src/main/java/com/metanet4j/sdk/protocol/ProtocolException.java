package com.metanet4j.sdk.protocol;

/** 协议解析失败：用 {@link ProtocolError} 表达失败类别，由调用方映射为自己的错误语义。 */
public final class ProtocolException extends RuntimeException {
  private final ProtocolError error;

  /**
   * 构造协议解析异常。
   *
   * @param error 失败类别
   */
  public ProtocolException(ProtocolError error) {
    super(error.name());
    this.error = error;
  }

  /**
   * 返回失败类别。
   *
   * @return 失败类别
   */
  public ProtocolError error() {
    return error;
  }
}
