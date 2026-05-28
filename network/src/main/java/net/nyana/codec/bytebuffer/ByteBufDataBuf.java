package net.nyana.codec.bytebuffer;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufAllocator;
import io.netty.util.ByteProcessor;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.channels.GatheringByteChannel;
import java.nio.channels.ScatteringByteChannel;
import java.nio.charset.Charset;

public class ByteBufDataBuf extends ByteBuf implements DataBuf {
    private final ByteBuf delegate;

    public ByteBufDataBuf(final ByteBuf delegate) {
        this.delegate = delegate;
    }

    public ByteBuf source() {
        return delegate;
    }

    @Override
    public ByteBuf unwrap() {
        return delegate;
    }

    @Override
    public int capacity() {
        return this.delegate.capacity();
    }

    @Override
    public ByteBuf capacity(int i) {
        return this.delegate.capacity(i);
    }

    @Override
    public int maxCapacity() {
        return this.delegate.maxCapacity();
    }

    @Override
    public ByteBufAllocator alloc() {
        return this.delegate.alloc();
    }

    @Override
    @SuppressWarnings("deprecation")
    public ByteOrder order() {
        return this.delegate.order();
    }

    @Override
    @SuppressWarnings("deprecation")
    public ByteBuf order(ByteOrder byteorder) {
        return this.delegate.order(byteorder);
    }

    @Override
    public boolean isDirect() {
        return this.delegate.isDirect();
    }

    @Override
    public boolean isReadOnly() {
        return this.delegate.isReadOnly();
    }

    @Override
    public ByteBuf asReadOnly() {
        return this.delegate.asReadOnly();
    }

    @Override
    public int readerIndex() {
        return this.delegate.readerIndex();
    }

    @Override
    public ByteBuf readerIndex(int i) {
        return this.delegate.readerIndex(i);
    }

    @Override
    public int writerIndex() {
        return this.delegate.writerIndex();
    }

    @Override
    public ByteBuf writerIndex(int i) {
        return this.delegate.writerIndex(i);
    }

    @Override
    public ByteBuf setIndex(int i, int j) {
        return this.delegate.setIndex(i, j);
    }

    @Override
    public int readableBytes() {
        return this.delegate.readableBytes();
    }

    @Override
    public int writableBytes() {
        return this.delegate.writableBytes();
    }

    @Override
    public int maxWritableBytes() {
        return this.delegate.maxWritableBytes();
    }

    @Override
    public boolean isReadable() {
        return this.delegate.isReadable();
    }

    @Override
    public boolean isReadable(int i) {
        return this.delegate.isReadable(i);
    }

    @Override
    public boolean isWritable() {
        return this.delegate.isWritable();
    }

    @Override
    public boolean isWritable(int i) {
        return this.delegate.isWritable(i);
    }

    @Override
    public ByteBuf clear() {
        return this.delegate.clear();
    }

    @Override
    public ByteBuf markReaderIndex() {
        return this.delegate.markReaderIndex();
    }

    @Override
    public ByteBuf resetReaderIndex() {
        return this.delegate.resetReaderIndex();
    }

    @Override
    public ByteBuf markWriterIndex() {
        return this.delegate.markWriterIndex();
    }

    @Override
    public ByteBuf resetWriterIndex() {
        return this.delegate.resetWriterIndex();
    }

    @Override
    public ByteBuf discardReadBytes() {
        return this.delegate.discardReadBytes();
    }

    @Override
    public ByteBuf discardSomeReadBytes() {
        return this.delegate.discardSomeReadBytes();
    }

    @Override
    public ByteBuf ensureWritable(int i) {
        return this.delegate.ensureWritable(i);
    }

    @Override
    public int ensureWritable(int i, boolean flag) {
        return this.delegate.ensureWritable(i, flag);
    }

    @Override
    public boolean getBoolean(int i) {
        return this.delegate.getBoolean(i);
    }

    @Override
    public byte getByte(int i) {
        return this.delegate.getByte(i);
    }

    @Override
    public short getUnsignedByte(int i) {
        return this.delegate.getUnsignedByte(i);
    }

    @Override
    public short getShort(int i) {
        return this.delegate.getShort(i);
    }

    @Override
    public short getShortLE(int i) {
        return this.delegate.getShortLE(i);
    }

    @Override
    public int getUnsignedShort(int i) {
        return this.delegate.getUnsignedShort(i);
    }

    @Override
    public int getUnsignedShortLE(int i) {
        return this.delegate.getUnsignedShortLE(i);
    }

    @Override
    public int getMedium(int i) {
        return this.delegate.getMedium(i);
    }

    @Override
    public int getMediumLE(int i) {
        return this.delegate.getMediumLE(i);
    }

    @Override
    public int getUnsignedMedium(int i) {
        return this.delegate.getUnsignedMedium(i);
    }

    @Override
    public int getUnsignedMediumLE(int i) {
        return this.delegate.getUnsignedMediumLE(i);
    }

    @Override
    public int getInt(int i) {
        return this.delegate.getInt(i);
    }

    @Override
    public int getIntLE(int i) {
        return this.delegate.getIntLE(i);
    }

    @Override
    public long getUnsignedInt(int i) {
        return this.delegate.getUnsignedInt(i);
    }

    @Override
    public long getUnsignedIntLE(int i) {
        return this.delegate.getUnsignedIntLE(i);
    }

    @Override
    public long getLong(int i) {
        return this.delegate.getLong(i);
    }

    @Override
    public long getLongLE(int i) {
        return this.delegate.getLongLE(i);
    }

    @Override
    public char getChar(int i) {
        return this.delegate.getChar(i);
    }

    @Override
    public float getFloat(int i) {
        return this.delegate.getFloat(i);
    }

    @Override
    public double getDouble(int i) {
        return this.delegate.getDouble(i);
    }

    @Override
    public ByteBuf getBytes(int i, ByteBuf bytebuf) {
        return this.delegate.getBytes(i, bytebuf);
    }

    @Override
    public ByteBuf getBytes(int i, ByteBuf bytebuf, int j) {
        return this.delegate.getBytes(i, bytebuf, j);
    }

    @Override
    public ByteBuf getBytes(int i, ByteBuf bytebuf, int j, int k) {
        return this.delegate.getBytes(i, bytebuf, j, k);
    }

    @Override
    public ByteBuf getBytes(int i, byte[] bytes) {
        return this.delegate.getBytes(i, bytes);
    }

    @Override
    public ByteBuf getBytes(int i, byte[] bytes, int j, int k) {
        return this.delegate.getBytes(i, bytes, j, k);
    }

    @Override
    public ByteBuf getBytes(int i, ByteBuffer bytebuffer) {
        return this.delegate.getBytes(i, bytebuffer);
    }

    @Override
    public ByteBuf getBytes(int i, OutputStream outputstream, int j) throws IOException {
        return this.delegate.getBytes(i, outputstream, j);
    }

    @Override
    public int getBytes(int i, GatheringByteChannel gatheringbytechannel, int j) throws IOException {
        return this.delegate.getBytes(i, gatheringbytechannel, j);
    }

    @Override
    public int getBytes(int i, FileChannel filechannel, long j, int k) throws IOException {
        return this.delegate.getBytes(i, filechannel, j, k);
    }

    @Override
    public CharSequence getCharSequence(int i, int j, Charset charset) {
        return this.delegate.getCharSequence(i, j, charset);
    }

    @Override
    public ByteBuf setBoolean(int i, boolean flag) {
        return this.delegate.setBoolean(i, flag);
    }

    @Override
    public ByteBuf setByte(int i, int j) {
        return this.delegate.setByte(i, j);
    }

    @Override
    public ByteBuf setShort(int i, int j) {
        return this.delegate.setShort(i, j);
    }

    @Override
    public ByteBuf setShortLE(int i, int j) {
        return this.delegate.setShortLE(i, j);
    }

    @Override
    public ByteBuf setMedium(int i, int j) {
        return this.delegate.setMedium(i, j);
    }

    @Override
    public ByteBuf setMediumLE(int i, int j) {
        return this.delegate.setMediumLE(i, j);
    }

    @Override
    public ByteBuf setInt(int i, int j) {
        return this.delegate.setInt(i, j);
    }

    @Override
    public ByteBuf setIntLE(int i, int j) {
        return this.delegate.setIntLE(i, j);
    }

    @Override
    public ByteBuf setLong(int i, long j) {
        return this.delegate.setLong(i, j);
    }

    @Override
    public ByteBuf setLongLE(int i, long j) {
        return this.delegate.setLongLE(i, j);
    }

    @Override
    public ByteBuf setChar(int i, int j) {
        return this.delegate.setChar(i, j);
    }

    @Override
    public ByteBuf setFloat(int i, float f) {
        return this.delegate.setFloat(i, f);
    }

    @Override
    public ByteBuf setDouble(int i, double d0) {
        return this.delegate.setDouble(i, d0);
    }

    @Override
    public ByteBuf setBytes(int i, ByteBuf bytebuf) {
        return this.delegate.setBytes(i, bytebuf);
    }

    @Override
    public ByteBuf setBytes(int i, ByteBuf bytebuf, int j) {
        return this.delegate.setBytes(i, bytebuf, j);
    }

    @Override
    public ByteBuf setBytes(int i, ByteBuf bytebuf, int j, int k) {
        return this.delegate.setBytes(i, bytebuf, j, k);
    }

    @Override
    public ByteBuf setBytes(int i, byte[] bytes) {
        return this.delegate.setBytes(i, bytes);
    }

    @Override
    public ByteBuf setBytes(int i, byte[] bytes, int j, int k) {
        return this.delegate.setBytes(i, bytes, j, k);
    }

    @Override
    public ByteBuf setBytes(int i, ByteBuffer bytebuffer) {
        return this.delegate.setBytes(i, bytebuffer);
    }

    @Override
    public int setBytes(int i, InputStream inputstream, int j) throws IOException {
        return this.delegate.setBytes(i, inputstream, j);
    }

    @Override
    public int setBytes(int i, ScatteringByteChannel scatteringbytechannel, int j) throws IOException {
        return this.delegate.setBytes(i, scatteringbytechannel, j);
    }

    @Override
    public int setBytes(int i, FileChannel filechannel, long j, int k) throws IOException {
        return this.delegate.setBytes(i, filechannel, j, k);
    }

    @Override
    public ByteBuf setZero(int i, int j) {
        return this.delegate.setZero(i, j);
    }

    @Override
    public int setCharSequence(int i, CharSequence charsequence, Charset charset) {
        return this.delegate.setCharSequence(i, charsequence, charset);
    }

    @Override
    public boolean readBoolean() {
        return this.delegate.readBoolean();
    }

    @Override
    public byte readByte() {
        return this.delegate.readByte();
    }

    @Override
    public short readUnsignedByte() {
        return this.delegate.readUnsignedByte();
    }

    @Override
    public short readShort() {
        return this.delegate.readShort();
    }

    @Override
    public short readShortLE() {
        return this.delegate.readShortLE();
    }

    @Override
    public int readUnsignedShort() {
        return this.delegate.readUnsignedShort();
    }

    @Override
    public int readUnsignedShortLE() {
        return this.delegate.readUnsignedShortLE();
    }

    @Override
    public int readMedium() {
        return this.delegate.readMedium();
    }

    @Override
    public int readMediumLE() {
        return this.delegate.readMediumLE();
    }

    @Override
    public int readUnsignedMedium() {
        return this.delegate.readUnsignedMedium();
    }

    @Override
    public int readUnsignedMediumLE() {
        return this.delegate.readUnsignedMediumLE();
    }

    @Override
    public int readInt() {
        return this.delegate.readInt();
    }

    @Override
    public int readIntLE() {
        return this.delegate.readIntLE();
    }

    @Override
    public long readUnsignedInt() {
        return this.delegate.readUnsignedInt();
    }

    @Override
    public long readUnsignedIntLE() {
        return this.delegate.readUnsignedIntLE();
    }

    @Override
    public long readLong() {
        return this.delegate.readLong();
    }

    @Override
    public long readLongLE() {
        return this.delegate.readLongLE();
    }

    @Override
    public char readChar() {
        return this.delegate.readChar();
    }

    @Override
    public float readFloat() {
        return this.delegate.readFloat();
    }

    @Override
    public double readDouble() {
        return this.delegate.readDouble();
    }

    @Override
    public ByteBuf readBytes(int i) {
        return this.delegate.readBytes(i);
    }

    @Override
    public ByteBuf readSlice(int i) {
        return this.delegate.readSlice(i);
    }

    @Override
    public ByteBuf readRetainedSlice(int i) {
        return this.delegate.readRetainedSlice(i);
    }

    @Override
    public ByteBuf readBytes(ByteBuf bytebuf) {
        return this.delegate.readBytes(bytebuf);
    }

    @Override
    public ByteBuf readBytes(ByteBuf bytebuf, int i) {
        return this.delegate.readBytes(bytebuf, i);
    }

    @Override
    public ByteBuf readBytes(ByteBuf bytebuf, int i, int j) {
        return this.delegate.readBytes(bytebuf, i, j);
    }

    @Override
    public ByteBufDataBuf readBytes(byte[] bytes) {
        this.delegate.readBytes(bytes);
        return this;
    }

    @Override
    public ByteBufDataBuf readBytes(byte[] bytes, int i, int j) {
        this.delegate.readBytes(bytes, i, j);
        return this;
    }

    @Override
    public ByteBuf readBytes(ByteBuffer bytebuffer) {
        return this.delegate.readBytes(bytebuffer);
    }

    @Override
    public ByteBuf readBytes(OutputStream outputstream, int i) throws IOException {
        return this.delegate.readBytes(outputstream, i);
    }

    @Override
    public int readBytes(GatheringByteChannel gatheringbytechannel, int i) throws IOException {
        return this.delegate.readBytes(gatheringbytechannel, i);
    }

    @Override
    public CharSequence readCharSequence(int i, Charset charset) {
        return this.delegate.readCharSequence(i, charset);
    }

    @Override
    public int readBytes(FileChannel filechannel, long i, int j) throws IOException {
        return this.delegate.readBytes(filechannel, i, j);
    }

    @Override
    public ByteBuf skipBytes(int i) {
        return this.delegate.skipBytes(i);
    }

    @Override
    public ByteBufDataBuf writeBoolean(boolean flag) {
        this.delegate.writeBoolean(flag);
        return this;
    }

    @Override
    public ByteBufDataBuf writeByte(int i) {
        this.delegate.writeByte(i);
        return this;
    }

    @Override
    public ByteBufDataBuf writeShort(int i) {
        this.delegate.writeShort(i);
        return this;
    }

    @Override
    public ByteBuf writeShortLE(int i) {
        return this.delegate.writeShortLE(i);
    }

    @Override
    public ByteBuf writeMedium(int i) {
        return this.delegate.writeMedium(i);
    }

    @Override
    public ByteBuf writeMediumLE(int i) {
        return this.delegate.writeMediumLE(i);
    }

    @Override
    public ByteBufDataBuf writeInt(int i) {
        this.delegate.writeInt(i);
        return this;
    }

    @Override
    public ByteBuf writeIntLE(int i) {
        return this.delegate.writeIntLE(i);
    }

    @Override
    public ByteBufDataBuf writeLong(long i) {
        this.delegate.writeLong(i);
        return this;
    }

    @Override
    public ByteBuf writeLongLE(long i) {
        return this.delegate.writeLongLE(i);
    }

    @Override
    public ByteBuf writeChar(int i) {
        return this.delegate.writeChar(i);
    }

    @Override
    public ByteBufDataBuf writeFloat(float f) {
        this.delegate.writeFloat(f);
        return this;
    }

    @Override
    public ByteBufDataBuf writeDouble(double d0) {
        this.delegate.writeDouble(d0);
        return this;
    }

    @Override
    public ByteBuf writeBytes(ByteBuf bytebuf) {
        return this.delegate.writeBytes(bytebuf);
    }

    @Override
    public ByteBuf writeBytes(ByteBuf bytebuf, int i) {
        return this.delegate.writeBytes(bytebuf, i);
    }

    @Override
    public ByteBuf writeBytes(ByteBuf bytebuf, int i, int j) {
        return this.delegate.writeBytes(bytebuf, i, j);
    }

    @Override
    public ByteBufDataBuf writeBytes(byte[] bytes) {
        this.delegate.writeBytes(bytes);
        return this;
    }

    @Override
    public ByteBufDataBuf writeBytes(byte[] bytes, int i, int j) {
        this.delegate.writeBytes(bytes, i, j);
        return this;
    }

    @Override
    public ByteBuf writeBytes(ByteBuffer bytebuffer) {
        return this.delegate.writeBytes(bytebuffer);
    }

    @Override
    public int writeBytes(InputStream inputstream, int i) throws IOException {
        return this.delegate.writeBytes(inputstream, i);
    }

    @Override
    public int writeBytes(ScatteringByteChannel scatteringbytechannel, int i) throws IOException {
        return this.delegate.writeBytes(scatteringbytechannel, i);
    }

    @Override
    public int writeBytes(FileChannel filechannel, long i, int j) throws IOException {
        return this.delegate.writeBytes(filechannel, i, j);
    }

    @Override
    public ByteBuf writeZero(int i) {
        return this.delegate.writeZero(i);
    }

    @Override
    public int writeCharSequence(CharSequence charsequence, Charset charset) {
        return this.delegate.writeCharSequence(charsequence, charset);
    }

    @Override
    public int indexOf(int i, int j, byte b) {
        return this.delegate.indexOf(i, j, b);
    }

    @Override
    public int bytesBefore(byte b) {
        return this.delegate.bytesBefore(b);
    }

    @Override
    public int bytesBefore(int i, byte b) {
        return this.delegate.bytesBefore(i, b);
    }

    @Override
    public int bytesBefore(int i, int j, byte b) {
        return this.delegate.bytesBefore(i, j, b);
    }

    @Override
    public int forEachByte(ByteProcessor byteprocessor) {
        return this.delegate.forEachByte(byteprocessor);
    }

    @Override
    public int forEachByte(int i, int j, ByteProcessor byteprocessor) {
        return this.delegate.forEachByte(i, j, byteprocessor);
    }

    @Override
    public int forEachByteDesc(ByteProcessor byteprocessor) {
        return this.delegate.forEachByteDesc(byteprocessor);
    }

    @Override
    public int forEachByteDesc(int i, int j, ByteProcessor byteprocessor) {
        return this.delegate.forEachByteDesc(i, j, byteprocessor);
    }

    @Override
    public ByteBuf copy() {
        return this.delegate.copy();
    }

    @Override
    public ByteBuf copy(int i, int j) {
        return this.delegate.copy(i, j);
    }

    @Override
    public ByteBuf slice() {
        return this.delegate.slice();
    }

    @Override
    public ByteBuf retainedSlice() {
        return this.delegate.retainedSlice();
    }

    @Override
    public ByteBuf slice(int i, int j) {
        return this.delegate.slice(i, j);
    }

    @Override
    public ByteBuf retainedSlice(int i, int j) {
        return this.delegate.retainedSlice(i, j);
    }

    @Override
    public ByteBuf duplicate() {
        return this.delegate.duplicate();
    }

    @Override
    public ByteBuf retainedDuplicate() {
        return this.delegate.retainedDuplicate();
    }

    @Override
    public int nioBufferCount() {
        return this.delegate.nioBufferCount();
    }

    @Override
    public ByteBuffer nioBuffer() {
        return this.delegate.nioBuffer();
    }

    @Override
    public ByteBuffer nioBuffer(int i, int j) {
        return this.delegate.nioBuffer(i, j);
    }

    @Override
    public ByteBuffer internalNioBuffer(int i, int j) {
        return this.delegate.internalNioBuffer(i, j);
    }

    @Override
    public ByteBuffer[] nioBuffers() {
        return this.delegate.nioBuffers();
    }

    @Override
    public ByteBuffer[] nioBuffers(int i, int j) {
        return this.delegate.nioBuffers(i, j);
    }

    @Override
    public boolean hasArray() {
        return this.delegate.hasArray();
    }

    @Override
    public byte[] array() {
        return this.delegate.array();
    }

    @Override
    public int arrayOffset() {
        return this.delegate.arrayOffset();
    }

    @Override
    public boolean hasMemoryAddress() {
        return this.delegate.hasMemoryAddress();
    }

    @Override
    public long memoryAddress() {
        return this.delegate.memoryAddress();
    }

    @Override
    public String toString(Charset charset) {
        return this.delegate.toString(charset);
    }

    @Override
    public @NotNull String toString(int i, int j, Charset charset) {
        return this.delegate.toString(i, j, charset);
    }

    @Override
    public int hashCode() {
        return this.delegate.hashCode();
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) return true;
        if (!(object instanceof ByteBufDataBuf byteBufDataBuf)) return false;
        return this.delegate.equals(byteBufDataBuf.delegate);
    }

    @Override
    public int compareTo(ByteBuf bytebuf) {
        return this.delegate.compareTo(bytebuf);
    }

    @Override
    public String toString() {
        return this.delegate.toString();
    }

    @Override
    public ByteBuf retain(int i) {
        return this.delegate.retain(i);
    }

    @Override
    public ByteBuf retain() {
        return this.delegate.retain();
    }

    @Override
    public ByteBuf touch() {
        return this.delegate.touch();
    }

    @Override
    public ByteBuf touch(Object object) {
        return this.delegate.touch(object);
    }

    @Override
    public int refCnt() {
        return this.delegate.refCnt();
    }

    @Override
    public boolean release() {
        return this.delegate.release();
    }

    @Override
    public boolean release(int i) {
        return this.delegate.release(i);
    }
}
