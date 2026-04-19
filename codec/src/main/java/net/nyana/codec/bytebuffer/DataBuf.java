package net.nyana.codec.bytebuffer;

/**
 * 数据缓冲区接口，同时支持读取和写入操作.
 * 继承自 {@link DataInput} 和 {@link DataOutput}，提供完整的双向数据访问能力.
 */
public interface DataBuf extends DataInput, DataOutput {
}
