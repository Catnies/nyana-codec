package net.nyana.codec.bytebuffer;

import java.util.Arrays;

/**
 * 基于 byte[] 的 DataBuf 实现.
 * 内部维护 readerIndex 和 writerIndex, 写入时自动扩容.
 * 所有多字节类型使用大端序.
 */
public class ArrayDataBuf implements DataBuf {

    private static final int DEFAULT_CAPACITY = 256;

    private byte[] buffer;
    private int readerIndex;
    private int writerIndex;

    /**
     * 创建一个指定初始容量的空缓冲区.
     *
     * @param initialCapacity 初始容量
     */
    public ArrayDataBuf(final int initialCapacity) {
        this.buffer = new byte[initialCapacity];
    }

    /**
     * 创建一个默认容量 (256) 的空缓冲区.
     */
    public ArrayDataBuf() {
        this(DEFAULT_CAPACITY);
    }

    /**
     * 从已有的 byte[] 创建缓冲区, 用于解码.
     * writerIndex 设为数组长度, readerIndex 设为 0.
     *
     * @param data 源数据
     */
    public ArrayDataBuf(final byte[] data) {
        this.buffer = data;
        this.writerIndex = data.length;
    }

    // Capacity 管理
    private void ensureWritable(final int bytes) {
        if (writerIndex + bytes > buffer.length) {
            int newCapacity = buffer.length;
            if (newCapacity == 0) {
                newCapacity = DEFAULT_CAPACITY;
            }
            while (newCapacity < writerIndex + bytes) {
                newCapacity <<= 1; // capacity * 2
                if (newCapacity < 0) { // overflow
                    newCapacity = Integer.MAX_VALUE;
                    break;
                }
            }
            buffer = Arrays.copyOf(buffer, newCapacity);
        }
    }

    private void checkReadableBytes(final int bytes) {
        if (readerIndex + bytes > writerIndex) {
            throw new IndexOutOfBoundsException(
                    "readerIndex(" + readerIndex + ") + length(" + bytes + ") exceeds writerIndex(" + writerIndex + ")"
            );
        }
    }

    // 回收已读字节的空间, 将未读数据平移到数组头部, 重置索引.
    public void discardReadBytes() {
        if (readerIndex == 0) {
            return;
        }
        if (readerIndex == writerIndex) {
            // 数据已读完, 直接重置指针
            readerIndex = 0;
            writerIndex = 0;
            return;
        }

        // 尚未读完, 将存活数据平移到数组头部
        int unread = writerIndex - readerIndex;
        System.arraycopy(buffer, readerIndex, buffer, 0, unread);
        readerIndex = 0;
        writerIndex = unread;
    }

    // DataInput 实现
    @Override
    public int readableBytes() {
        return writerIndex - readerIndex;
    }

    @Override
    public byte readByte() {
        checkReadableBytes(1);
        return buffer[readerIndex++];
    }

    @Override
    public ArrayDataBuf readBytes(final byte[] dst, final int offset, final int length) {
        checkReadableBytes(length);
        System.arraycopy(buffer, readerIndex, dst, offset, length);
        readerIndex += length;
        return this;
    }

    @Override
    public short readShort() {
        checkReadableBytes(2);
        short value = (short) ((buffer[readerIndex] & 0xFF) << 8
                | (buffer[readerIndex + 1] & 0xFF));
        readerIndex += 2;
        return value;
    }

    @Override
    public int readInt() {
        checkReadableBytes(4);
        int value = (buffer[readerIndex] & 0xFF) << 24
                | (buffer[readerIndex + 1] & 0xFF) << 16
                | (buffer[readerIndex + 2] & 0xFF) << 8
                | (buffer[readerIndex + 3] & 0xFF);
        readerIndex += 4;
        return value;
    }

    @Override
    public long readLong() {
        checkReadableBytes(8);
        long value = (long) (buffer[readerIndex] & 0xFF) << 56
                | (long) (buffer[readerIndex + 1] & 0xFF) << 48
                | (long) (buffer[readerIndex + 2] & 0xFF) << 40
                | (long) (buffer[readerIndex + 3] & 0xFF) << 32
                | (long) (buffer[readerIndex + 4] & 0xFF) << 24
                | (long) (buffer[readerIndex + 5] & 0xFF) << 16
                | (long) (buffer[readerIndex + 6] & 0xFF) << 8
                | (long) (buffer[readerIndex + 7] & 0xFF);
        readerIndex += 8;
        return value;
    }

    @Override
    public float readFloat() {
        return Float.intBitsToFloat(readInt());
    }

    @Override
    public double readDouble() {
        return Double.longBitsToDouble(readLong());
    }

    // DataOutput 实现
    @Override
    public ArrayDataBuf writeByte(final int data) {
        ensureWritable(1);
        buffer[writerIndex++] = (byte) data;
        return this;
    }

    @Override
    public ArrayDataBuf writeBytes(final byte[] src, final int offset, final int length) {
        ensureWritable(length);
        System.arraycopy(src, offset, buffer, writerIndex, length);
        writerIndex += length;
        return this;
    }

    @Override
    public ArrayDataBuf writeShort(final int data) {
        ensureWritable(2);
        buffer[writerIndex]     = (byte) (data >>> 8);
        buffer[writerIndex + 1] = (byte) data;
        writerIndex += 2;
        return this;
    }

    @Override
    public ArrayDataBuf writeInt(final int data) {
        ensureWritable(4);
        buffer[writerIndex]     = (byte) (data >>> 24);
        buffer[writerIndex + 1] = (byte) (data >>> 16);
        buffer[writerIndex + 2] = (byte) (data >>> 8);
        buffer[writerIndex + 3] = (byte) data;
        writerIndex += 4;
        return this;
    }

    @Override
    public ArrayDataBuf writeLong(final long data) {
        ensureWritable(8);
        buffer[writerIndex]     = (byte) (data >>> 56);
        buffer[writerIndex + 1] = (byte) (data >>> 48);
        buffer[writerIndex + 2] = (byte) (data >>> 40);
        buffer[writerIndex + 3] = (byte) (data >>> 32);
        buffer[writerIndex + 4] = (byte) (data >>> 24);
        buffer[writerIndex + 5] = (byte) (data >>> 16);
        buffer[writerIndex + 6] = (byte) (data >>> 8);
        buffer[writerIndex + 7] = (byte) data;
        writerIndex += 8;
        return this;
    }

    @Override
    public ArrayDataBuf writeFloat(final float data) {
        return writeInt(Float.floatToRawIntBits(data));
    }

    @Override
    public ArrayDataBuf writeDouble(final double data) {
        return writeLong(Double.doubleToRawLongBits(data));
    }

    // Accessors

    /**
     * 返回 readerIndex 到 writerIndex 之间数据的副本.
     *
     * @return 有效数据的 byte[] 副本
     */
    public byte[] toByteArray() {
        return Arrays.copyOfRange(buffer, readerIndex, writerIndex);
    }

    /**
     * 返回内部数组的直接引用.
     * 有效数据范围为 [readerIndex, writerIndex).
     *
     * @return 内部 byte[] 引用
     */
    public byte[] array() {
        return buffer;
    }

    public int readerIndex() {
        return readerIndex;
    }

    public int writerIndex() {
        return writerIndex;
    }

}
