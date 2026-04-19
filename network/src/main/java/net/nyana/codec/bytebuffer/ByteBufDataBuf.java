package net.nyana.codec.bytebuffer;

import io.netty.buffer.ByteBuf;

public class ByteBufDataBuf implements DataBuf {

    private final ByteBuf delegate;

    public ByteBufDataBuf(final ByteBuf delegate) {
        this.delegate = delegate;
    }

    public ByteBuf unwrap() {
        return delegate;
    }

    @Override
    public int readableBytes() {
        return delegate.readableBytes();
    }

    @Override
    public byte readByte() {
        return delegate.readByte();
    }

    @Override
    public void readBytes(final byte[] dst, final int offset, final int length) {
        delegate.readBytes(dst, offset, length);
    }

    @Override
    public short readShort() {
        return delegate.readShort();
    }

    @Override
    public int readInt() {
        return delegate.readInt();
    }

    @Override
    public long readLong() {
        return delegate.readLong();
    }

    @Override
    public float readFloat() {
        return delegate.readFloat();
    }

    @Override
    public double readDouble() {
        return delegate.readDouble();
    }

    @Override
    public void writeByte(final int data) {
        delegate.writeByte(data);
    }

    @Override
    public void writeBytes(final byte[] src, final int offset, final int length) {
        delegate.writeBytes(src, offset, length);
    }

    @Override
    public void writeShort(final int data) {
        delegate.writeShort(data);
    }

    @Override
    public void writeInt(final int data) {
        delegate.writeInt(data);
    }

    @Override
    public void writeLong(final long data) {
        delegate.writeLong(data);
    }

    @Override
    public void writeFloat(final float data) {
        delegate.writeFloat(data);
    }

    @Override
    public void writeDouble(final double data) {
        delegate.writeDouble(data);
    }

}
