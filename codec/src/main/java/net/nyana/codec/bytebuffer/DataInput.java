package net.nyana.codec.bytebuffer;

import net.nyana.codec.primitive.VarInt;
import net.nyana.codec.primitive.VarLong;

/**
 * 数据输入接口，定义从缓冲区读取各种基本类型数据的方法.
 */
public interface DataInput {

    int readableBytes();

    byte readByte();

    void readBytes(byte[] dst, int offset, int length);

    short readShort();

    int readInt();

    long readLong();

    float readFloat();

    double readDouble();

    default boolean readBoolean() {
        return readByte() != 0;
    }

    default void readBytes(byte[] dst) {
        readBytes(dst, 0, dst.length);
    }

    /**
     * 从缓冲区读取一个 VarInt 编码的整数.
     *
     * @return 解码后的整数值
     */
    default int readVarInt() {
        return VarInt.read(this);
    }

    /**
     * 从缓冲区读取一个 VarLong 编码的长整数.
     *
     * @return 解码后的长整数值
     */
    default long readVarLong() {
        return VarLong.read(this);
    }

}
