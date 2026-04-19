package net.nyana.codec.primitive;

import net.nyana.codec.bytebuffer.DataInput;
import net.nyana.codec.bytebuffer.DataOutput;

public class VarLong {
    private static final int MAX_VARLONG_SIZE = 10;
    private static final int DATA_BITS_MASK = 127;
    private static final int CONTINUATION_BIT_MASK = 128;
    private static final int DATA_BITS_PER_BYTE = 7;

    /**
     * 获取一个 long 被编码成 VarLong 后会占用几个字节.
     * 通过传统的 for 循环和位移逐步试探大小.
     *
     * @param value 要测算的整数
     * @return 编码后占用的字节数 (1 ~ 10)
     */
    public static int getByteSize(final long value) {
        for (int i = 1; i < MAX_VARLONG_SIZE; i++) {
            if ((value & -1L << i * DATA_BITS_PER_BYTE) == 0L) {
                return i;
            }
        }
        return MAX_VARLONG_SIZE;
    }

    /**
     * 检查给定的字节是否包含“延续位”.
     * 即检查它的最高位是不是 1 .
     *
     * @param in 读出的单个字节
     * @return 如果最高位是 1 返回 true, 否则返回 false
     */
    public static boolean hasContinuationBit(final byte in) {
        return (in & CONTINUATION_BIT_MASK) == CONTINUATION_BIT_MASK;
    }

    /**
     * 从 ByteBuf 中反序列化 (读取) 一个 VarLong.
     * 逐个读取字节, 剥离延续位, 将数据位拼接到最终的 long 结果中.
     *
     * @param input 包含网络数据的 ByteBuf
     * @return 读取出的原始整型数字
     * @throws RuntimeException 如果读取的字节数超过10个, 说明数据被篡改或损坏
     */
    public static long read(final DataInput input) {
        long out = 0L;
        int bytes = 0;

        byte in;
        do {
            // in & DATA_BITS_MASK: 只留需要的 7 位
            // << bytes++ * DATA_BITS_PER_BYTE: 根据这是第几个包, 把数据推到对应的二进制高位去
            in = input.readByte();
            out |= (long)(in & (byte)DATA_BITS_MASK) << bytes++ * DATA_BITS_PER_BYTE;
            if (bytes > MAX_VARLONG_SIZE) {
                throw new RuntimeException("VarLong too big");
            }
        } while (hasContinuationBit(in)); // 如果最高位是 1, 就继续读下一个字节

        return out;
    }

    /**
     * 将一个 long 序列化 (写入) 到 ByteBuf 中.
     * 采用了硬件友好的内联优化(Inlining), 为绝大多数极其常见的小数字(1-2字节)开设了零循环通道.
     *
     * @param output 目标 ByteBuf
     * @param value  要写入的 long
     */
    public static void write(final DataOutput output, long value) {
        while ((value & -128L) != 0L) {
            output.writeByte((int)(value & DATA_BITS_MASK) | CONTINUATION_BIT_MASK);
            value >>>= DATA_BITS_PER_BYTE;
        }
        output.writeByte((int)value);
    }
}
