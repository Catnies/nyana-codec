package net.nyana.codec.buffer;

import io.netty.buffer.ByteBuf;

public class ByteBufDataBuf implements DataBuf {

    private final ByteBuf buf;

    public ByteBufDataBuf(final ByteBuf buf) {
        this.buf = buf;
    }

    public ByteBuf unwrap() {
        return buf;
    }

    @Override
    public int readableBytes() {
        return buf.readableBytes();
    }

    @Override
    public byte readByte() {
        return buf.readByte();
    }

    @Override
    public void readBytes(final byte[] dst, final int offset, final int length) {
        buf.readBytes(dst, offset, length);
    }

    @Override
    public short readShort() {
        return buf.readShort();
    }

    @Override
    public int readInt() {
        return buf.readInt();
    }

    @Override
    public long readLong() {
        return buf.readLong();
    }

    @Override
    public float readFloat() {
        return buf.readFloat();
    }

    @Override
    public double readDouble() {
        return buf.readDouble();
    }

    @Override
    public void writeByte(final int data) {
        buf.writeByte(data);
    }

    @Override
    public void writeBytes(final byte[] src, final int offset, final int length) {
        buf.writeBytes(src, offset, length);
    }

    @Override
    public void writeShort(final int data) {
        buf.writeShort(data);
    }

    @Override
    public void writeInt(final int data) {
        buf.writeInt(data);
    }

    @Override
    public void writeLong(final long data) {
        buf.writeLong(data);
    }

    @Override
    public void writeFloat(final float data) {
        buf.writeFloat(data);
    }

    @Override
    public void writeDouble(final double data) {
        buf.writeDouble(data);
    }

}
