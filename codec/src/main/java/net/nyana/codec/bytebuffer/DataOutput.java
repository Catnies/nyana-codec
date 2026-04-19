package net.nyana.codec.bytebuffer;

import net.nyana.codec.primitive.VarInt;
import net.nyana.codec.primitive.VarLong;

/**
 * 数据输出接口，定义向缓冲区写入各种基本类型数据的方法.
 */
public interface DataOutput {

    void writeByte(int data);

    void writeBytes(byte[] src, int offset, int length);

    void writeShort(int data);

    void writeInt(int data);

    void writeLong(long data);

    void writeFloat(float data);

    void writeDouble(double data);

    default void writeBoolean(boolean data) {
        writeByte(data ? 1 : 0);
    }

    default void writeBytes(byte[] src) {
        writeBytes(src, 0, src.length);
    }

    /**
     * 将一个整数以 VarInt 编码写入缓冲区.
     *
     * @param value 要写入的整数值
     */
    default void writeVarInt(int value) {
        VarInt.write(this, value);
    }

    /**
     * 将一个长整数以 VarLong 编码写入缓冲区.
     *
     * @param value 要写入的长整数值
     */
    default void writeVarLong(long value) {
        VarLong.write(this, value);
    }

}
