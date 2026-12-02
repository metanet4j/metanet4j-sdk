/**
 * 读侧协议层：BAP/AIP/B/MAP 的协议地址常量、OP_RETURN 协议 cell 解析与交易级分类。
 *
 * <p>本包只处理链上协议字节，不依赖 Spring、Mongo、BSON 与 HTTP；错误以 {@link
 * com.metanet4j.sdk.protocol.ProtocolException} 表达，状态码与对外错误码由调用方决定。
 */
package com.metanet4j.sdk.protocol;
