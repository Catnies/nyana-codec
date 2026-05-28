package net.nyana.codec.bytebuffer;

import net.nyana.codec.exception.DecoderException;
import net.nyana.codec.primitive.Utf8String;
import net.nyana.codec.primitive.VarInt;
import net.nyana.codec.primitive.VarLong;

import java.lang.reflect.Array;
import java.time.Instant;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntFunction;

public interface DataInput {

    int readableBytes();

    byte readByte();

    DataInput readBytes(byte[] dst, int offset, int length);

    short readShort();

    int readInt();

    long readLong();

    float readFloat();

    double readDouble();

    default boolean readBoolean() {
        return readByte() != 0;
    }

    default DataInput readBytes(final byte[] dst) {
        return readBytes(dst, 0, dst.length);
    }

    default int readVarInt() {
        return VarInt.read(this);
    }

    default int readCompactInt() {
        return readVarInt();
    }

    default long readVarLong() {
        return VarLong.read(this);
    }

    default long readCompactLong() {
        return readVarLong();
    }

    default Instant readInstant() {
        return Instant.ofEpochMilli(readLong());
    }

    default <T, C extends Collection<T>> C readCollection(final IntFunction<C> collectionFactory, final Reader<T> reader) {
        int size = readVarInt();
        C collection = collectionFactory.apply(size);
        for (int i = 0; i < size; i++) {
            collection.add(reader.apply(this));
        }
        return collection;
    }

    @SuppressWarnings("unchecked")
    default <T> T[] readArray(final Reader<T> reader, final Class<T> type) {
        int size = readVarInt();
        T[] array = (T[]) Array.newInstance(type, size);
        for (int i = 0; i < size; i++) {
            array[i] = reader.apply(this);
        }
        return array;
    }

    default List<String> readStringList() {
        int size = readVarInt();
        List<String> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            list.add(readUtf8());
        }
        return list;
    }

    default List<byte[]> readByteArrayList() {
        int size = readVarInt();
        List<byte[]> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            list.add(readByteArray());
        }
        return list;
    }

    default List<byte[]> readByteArrayList(final int maxSize) {
        int size = readVarInt();
        List<byte[]> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            list.add(readByteArray(maxSize));
        }
        return list;
    }

    default <K, V, M extends Map<K, V>> M readMap(
            final IntFunction<M> mapFactory,
            final Reader<K> keyReader,
            final Reader<V> valueReader
    ) {
        int size = readVarInt();
        M map = mapFactory.apply(size);
        for (int i = 0; i < size; i++) {
            map.put(keyReader.apply(this), valueReader.apply(this));
        }
        return map;
    }

    default <K, V> Map<K, V> readMap(final Reader<K> keyReader, final Reader<V> valueReader) {
        return readMap(HashMap::new, keyReader, valueReader);
    }

    default void readWithCount(final Consumer<DataInput> consumer) {
        int count = readVarInt();
        for (int i = 0; i < count; i++) {
            consumer.accept(this);
        }
    }

    default <T> Optional<T> readOptional(final Reader<T> reader) {
        return readBoolean() ? Optional.of(reader.apply(this)) : Optional.empty();
    }

    default <T> T readNullable(final Reader<T> reader) {
        return readBoolean() ? reader.apply(this) : null;
    }

    default byte[] readByteArray() {
        return readByteArray(readableBytes());
    }

    default byte[] readByteArray(final int maxSize) {
        int size = readVarInt();
        if (size > maxSize) {
            throw new DecoderException("ByteArray with size " + size + " is bigger than allowed " + maxSize);
        }
        byte[] array = new byte[size];
        readBytes(array);
        return array;
    }

    default int[] readVarIntArray() {
        return readVarIntArray(readableBytes());
    }

    default int[] readVarIntArray(final int maxSize) {
        int size = readVarInt();
        if (size > maxSize) {
            throw new DecoderException("VarIntArray with size " + size + " is bigger than allowed " + maxSize);
        }
        int[] array = new int[size];
        for (int i = 0; i < array.length; i++) {
            array[i] = readVarInt();
        }
        return array;
    }

    default int[] readCompactIntArray() {
        return readVarIntArray();
    }

    default int[] readCompactIntArray(final int maxSize) {
        return readVarIntArray(maxSize);
    }

    default long[] readFixedSizeLongArray(final long[] output) {
        for (int i = 0; i < output.length; i++) {
            output[i] = readLong();
        }
        return output;
    }

    default long[] readLongArray() {
        return readLongArray(null);
    }

    default long[] readLongArray(final long[] toArray) {
        return readLongArray(toArray, readableBytes() / Long.BYTES);
    }

    default long[] readLongArray(long[] toArray, final int maxSize) {
        int size = readVarInt();
        if (toArray == null || toArray.length != size) {
            if (size > maxSize) {
                throw new DecoderException("LongArray with size " + size + " is bigger than allowed " + maxSize);
            }
            toArray = new long[size];
        }
        return readFixedSizeLongArray(toArray);
    }

    default UUID readUUID() {
        return new UUID(readLong(), readLong());
    }

    default String readUtf8() {
        return readUtf8(32767);
    }

    default String readUtf8(final int maxLength) {
        return Utf8String.read(this, maxLength);
    }

    default BitSet readBitSet() {
        return BitSet.valueOf(readLongArray());
    }

    default <T extends Enum<T>> T readEnumConstant(final Class<T> enumClass) {
        T[] constants = enumClass.getEnumConstants();
        int ordinal = readVarInt();
        if (ordinal < 0 || ordinal >= constants.length) {
            throw new DecoderException("Enum ordinal " + ordinal + " is out of range for " + enumClass.getName());
        }
        return constants[ordinal];
    }

    @FunctionalInterface
    interface Reader<T> extends Function<DataInput, T> {

        static <T> Reader<T> of(final Reader<T> reader) {
            return reader;
        }

        default Reader<Optional<T>> asOptional() {
            return input -> input.readOptional(this);
        }
    }
}
