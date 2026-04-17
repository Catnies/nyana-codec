package net.nyana.codec.buffer;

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

}
