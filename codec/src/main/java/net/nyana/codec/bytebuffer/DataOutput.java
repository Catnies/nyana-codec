package net.nyana.codec.bytebuffer;

import net.nyana.codec.primitive.Utf8String;
import net.nyana.codec.primitive.VarInt;
import net.nyana.codec.primitive.VarLong;

import java.time.Instant;
import java.util.BitSet;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;

public interface DataOutput {

    DataOutput writeByte(int data);

    DataOutput writeBytes(byte[] src, int offset, int length);

    DataOutput writeShort(int data);

    DataOutput writeInt(int data);

    DataOutput writeLong(long data);

    DataOutput writeFloat(float data);

    DataOutput writeDouble(double data);

    default DataOutput writeBoolean(final boolean data) {
        return writeByte(data ? 1 : 0);
    }

    default DataOutput writeBytes(final byte[] src) {
        return writeBytes(src, 0, src.length);
    }

    default void writeVarInt(final int value) {
        VarInt.write(this, value);
    }

    default void writeCompactInt(final int value) {
        writeVarInt(value);
    }

    default void writeVarLong(final long value) {
        VarLong.write(this, value);
    }

    default void writeCompactLong(final long value) {
        writeVarLong(value);
    }

    default void writeInstant(final Instant instant) {
        writeLong(instant.toEpochMilli());
    }

    default <T> void writeCollection(final Collection<T> collection, final Writer<T> writer) {
        writeVarInt(collection.size());
        for (T value : collection) {
            writer.accept(this, value);
        }
    }

    default <T> void writeArray(final T[] array, final Writer<T> writer) {
        writeVarInt(array.length);
        for (T value : array) {
            writer.accept(this, value);
        }
    }

    default void writeStringList(final Collection<String> list) {
        writeVarInt(list.size());
        for (String value : list) {
            writeUtf8(value);
        }
    }

    default void writeByteArrayList(final Collection<byte[]> list) {
        writeVarInt(list.size());
        for (byte[] value : list) {
            writeByteArray(value);
        }
    }

    default <K, V> void writeMap(final Map<K, V> map, final Writer<K> keyWriter, final Writer<V> valueWriter) {
        writeVarInt(map.size());
        map.forEach((key, value) -> {
            keyWriter.accept(this, key);
            valueWriter.accept(this, value);
        });
    }

    default <T> void writeOptional(final Optional<T> value, final Writer<T> writer) {
        if (value.isPresent()) {
            writeBoolean(true);
            writer.accept(this, value.get());
        } else {
            writeBoolean(false);
        }
    }

    default <T> void writeNullable(final T value, final Writer<T> writer) {
        if (value != null) {
            writeBoolean(true);
            writer.accept(this, value);
        } else {
            writeBoolean(false);
        }
    }

    default void writeByteArray(final byte[] array) {
        writeVarInt(array.length);
        writeBytes(array);
    }

    default void writeVarIntArray(final int[] array) {
        writeVarInt(array.length);
        for (int value : array) {
            writeVarInt(value);
        }
    }

    default void writeCompactIntArray(final int[] array) {
        writeVarIntArray(array);
    }

    default void writeLongArray(final long[] array) {
        writeVarInt(array.length);
        writeFixedSizeLongArray(array);
    }

    default void writeFixedSizeLongArray(final long[] array) {
        for (long value : array) {
            writeLong(value);
        }
    }

    default void writeUUID(final UUID uuid) {
        writeLong(uuid.getMostSignificantBits());
        writeLong(uuid.getLeastSignificantBits());
    }

    default void writeUtf8(final String value) {
        writeUtf8(value, 32767);
    }

    default void writeUtf8(final String value, final int maxLength) {
        Utf8String.write(this, value, maxLength);
    }

    default void writeBitSet(final BitSet bitSet) {
        writeLongArray(bitSet.toLongArray());
    }

    default void writeEnumConstant(final Enum<?> instance) {
        writeVarInt(instance.ordinal());
    }

    @FunctionalInterface
    interface Writer<T> extends BiConsumer<DataOutput, T> {

        static <T> Writer<T> of(final Writer<T> writer) {
            return writer;
        }

        default Writer<Optional<T>> asOptional() {
            return (output, optional) -> output.writeOptional(optional, this);
        }
    }
}
