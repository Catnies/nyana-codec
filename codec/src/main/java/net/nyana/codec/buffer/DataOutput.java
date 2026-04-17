package net.nyana.codec.buffer;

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

}
