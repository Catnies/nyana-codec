package net.nyana.codec.primitive;

import net.nyana.codec.bytebuffer.DataInput;
import net.nyana.codec.bytebuffer.DataOutput;

/**
 * <p>标准的 int 在 Java 中永远占用 4 个字节 (32 bits)。但网络传输中，绝大多数的数字都很小，这会造成极大的空间浪费。
 * VarInt 通过按需分配字节数来压缩小数字的大小 (占用 1 到 5 个字节不等)。</p>
 *
 * <ul>
 *     <li>每个字节分为两部分：1 位的<b>延续位 (Continuation Bit)</b> 和 7 位的<b>数据位 (Data Bits)</b>。</li>
 *     <li><b>延续位 (最高位)：</b>如果为 1，表示数字还没完，下一个字节也是这个数字的一部分；如果为 0，表示这是该数字的最后一个字节。</li>
 *     <li><b>数据位 (后7位)：</b>用来实际存储数字的二进制值。</li>
 * </ul>
 */
public class VarInt {
    public static final int MAX_VARINT_SIZE = 5; // 最大可能占用的字节数 (32位 int 最多被切分成 5 个 7位块)
    private static final int DATA_BITS_MASK        = 0x7F; // 数据位掩码 (0111 1111)
    private static final int CONTINUATION_BIT_MASK = 0x80; // 延续位掩码 (1000 0000)
    private static final int DATA_BITS_PER_BYTE    = 7; // 每个字节能存储的实际数据位数

    /**
     * 下标表示数字二进制前面连续的 '0' 的个数, 值表示该数字需要的 VarInt 字节数.
     * 服务器启动时预先计算好所有大小映射关系, 避免运行时的除法和循环计算.
     */
    private static final int[] VARINT_EXACT_BYTE_LENGTHS = new int[33];
    static {
        for (int i = 0; i <= 32; ++i) {
            VARINT_EXACT_BYTE_LENGTHS[i] = (int) Math.ceil((31.0 - (i - 1)) / 7.0);
        }
        VARINT_EXACT_BYTE_LENGTHS[32] = 1;
    }

    /**
     * 获取一个整数被编码成 VarInt 后会占用几个字节, 直接查表获取答案.
     *
     * @param value 要测算的整数
     * @return 编码后占用的字节数 (1 ~ 5)
     */
    public static int getByteSize(final int value) {
        return VARINT_EXACT_BYTE_LENGTHS[Integer.numberOfLeadingZeros(value)];
    }

    /**
     * 获取一个整数被编码成 VarInt 后会占用几个字节.
     * 通过传统的 for 循环和位移逐步试探大小.
     *
     * @param value 要测算的整数
     * @return 编码后占用的字节数 (1 ~ 5)
     */
    public static int getByteSizeSlow(final int value) {
        for (int i = 1; i < MAX_VARINT_SIZE; i++) {
            if ((value & (-1 << i * DATA_BITS_PER_BYTE)) == 0) {
                return i;
            }
        }
        return MAX_VARINT_SIZE;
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
     * 从 ByteBuf 中反序列化 (读取) 一个 VarInt.
     * 逐个读取字节, 剥离延续位, 将数据位拼接到最终的 int 结果中.
     *
     * @param input 包含网络数据的 ByteBuf
     * @return 读取出的原始整型数字
     * @throws RuntimeException 如果读取的字节数超过5个, 说明数据被篡改或损坏
     */
    public static int read(final DataInput input) {
        int out = 0;
        int bytes = 0;

        byte in;
        do {
            // in & DATA_BITS_MASK: 只留需要的 7 位
            // << bytes++ * DATA_BITS_PER_BYTE: 根据这是第几个包, 把数据推到对应的二进制高位去
            in = input.readByte();
            out |= (in & (byte) DATA_BITS_MASK/*取数据位*/) << bytes++ * DATA_BITS_PER_BYTE/*把取出的字节移动到目标位置*/;
            if (bytes > MAX_VARINT_SIZE) {
                throw new RuntimeException("VarInt too big");
            }
        } while (hasContinuationBit(in)); // 如果最高位是 1, 就继续读下一个字节

        return out;
    }

    /**
     * 将一个 int 序列化 (写入) 到 ByteBuf 中.
     * 采用了硬件友好的内联优化(Inlining), 为绝大多数极其常见的小数字(1-2字节)开设了零循环通道.
     *
     * @param output 目标 ByteBuf
     * @param value  要写入的 int
     */
    public static void write(final DataOutput output, int value) {
        // 单字节快速处理: 数字极小 (<= 127)
        if ((value & (0xFFFFFFFF << 7)) == 0) {
            output.writeByte(value);
        }
        // 双字节快速处理: 数字较小 (<= 16383), 将两个字节拼凑成一个 short
        else if ((value & (0xFFFFFFFF << 14)) == 0) {
            int s = (value & 0x7F | 0x80) << 8 | (value >>> 7);
            output.writeShort(s);
        }
        // 大数字处理: 数字较大 (>= 16384)
        else {
            while ((value & -128) != 0) {
                output.writeByte(value & DATA_BITS_MASK | CONTINUATION_BIT_MASK);
                value >>>= DATA_BITS_PER_BYTE;
            }
            output.writeByte(value);
        }
    }

}
