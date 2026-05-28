package net.nyana.codec.bytebuffer;

import net.nyana.codec.exception.DecoderException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DataBufUtilityMethodsTest {

    private enum TestEnum {
        FIRST,
        SECOND,
        THIRD
    }

    @Test
    void readsAndWritesCommonValueTypes() {
        DataBuf buf = new ArrayDataBuf();
        Instant instant = Instant.ofEpochMilli(1_712_345_678_901L);
        UUID uuid = UUID.fromString("6e6c3d3c-2273-4b4d-a452-401ebcf8fc3f");
        BitSet bitSet = new BitSet();
        bitSet.set(1);
        bitSet.set(65);

        buf.writeInstant(instant);
        buf.writeUUID(uuid);
        buf.writeUtf8("hello");
        buf.writeByteArray(new byte[] {1, 2, 3});
        buf.writeVarIntArray(new int[] {1, 128, 16_384});
        buf.writeCompactIntArray(new int[] {3, 4, 5});
        buf.writeLongArray(new long[] {7L, 8L});
        buf.writeFixedSizeLongArray(new long[] {9L, 10L});
        buf.writeBitSet(bitSet);
        buf.writeEnumConstant(TestEnum.SECOND);

        assertEquals(instant, buf.readInstant());
        assertEquals(uuid, buf.readUUID());
        assertEquals("hello", buf.readUtf8());
        assertArrayEquals(new byte[] {1, 2, 3}, buf.readByteArray());
        assertArrayEquals(new int[] {1, 128, 16_384}, buf.readVarIntArray());
        assertArrayEquals(new int[] {3, 4, 5}, buf.readCompactIntArray());
        assertArrayEquals(new long[] {7L, 8L}, buf.readLongArray());
        assertArrayEquals(new long[] {9L, 10L}, buf.readFixedSizeLongArray(new long[2]));
        assertEquals(bitSet, buf.readBitSet());
        assertEquals(TestEnum.SECOND, buf.readEnumConstant(TestEnum.class));
    }

    @Test
    void readsAndWritesContainersAndNullableValues() {
        DataBuf buf = new ArrayDataBuf();
        List<String> strings = List.of("stone", "dirt", "apple");
        Integer[] numbers = {4, 5, 6};
        Map<String, Integer> values = new LinkedHashMap<>();
        values.put("x", 10);
        values.put("y", 20);
        DataOutput.Writer<String> stringWriter = DataOutput.Writer.of((output, value) -> output.writeUtf8(value));

        buf.writeCollection(strings, stringWriter);
        buf.writeArray(numbers, DataOutput.Writer.of((output, value) -> output.writeVarInt(value)));
        buf.writeStringList(strings);
        buf.writeByteArrayList(List.of(new byte[] {1}, new byte[] {2, 3}));
        buf.writeMap(
                values,
                stringWriter,
                DataOutput.Writer.of((output, value) -> output.writeVarInt(value))
        );
        buf.writeOptional(Optional.of("present"), stringWriter);
        buf.writeOptional(Optional.empty(), stringWriter);
        buf.writeNullable("nullable", stringWriter);
        buf.writeNullable(null, stringWriter);

        assertEquals(strings, buf.readCollection(ArrayList::new, DataInput.Reader.of(DataInput::readUtf8)));
        assertArrayEquals(numbers, buf.readArray(DataInput.Reader.of(DataInput::readVarInt), Integer.class));
        assertEquals(strings, buf.readStringList());
        List<byte[]> byteArrays = buf.readByteArrayList();
        assertEquals(2, byteArrays.size());
        assertArrayEquals(new byte[] {1}, byteArrays.get(0));
        assertArrayEquals(new byte[] {2, 3}, byteArrays.get(1));
        assertEquals(values, buf.readMap(
                LinkedHashMap::new,
                DataInput.Reader.of(DataInput::readUtf8),
                DataInput.Reader.of(DataInput::readVarInt)
        ));
        assertEquals(Optional.of("present"), buf.readOptional(DataInput.Reader.of(DataInput::readUtf8)));
        assertEquals(Optional.empty(), buf.readOptional(DataInput.Reader.of(DataInput::readUtf8)));
        assertEquals("nullable", buf.readNullable(DataInput.Reader.of(DataInput::readUtf8)));
        assertNull(buf.readNullable(DataInput.Reader.of(DataInput::readUtf8)));
    }

    @Test
    void readWithCountConsumesTheDeclaredNumberOfEntries() {
        DataBuf buf = new ArrayDataBuf();
        buf.writeVarInt(3);
        buf.writeVarInt(10);
        buf.writeVarInt(20);
        buf.writeVarInt(30);
        AtomicInteger total = new AtomicInteger();

        buf.readWithCount(input -> total.addAndGet(input.readVarInt()));

        assertEquals(60, total.get());
        assertEquals(0, buf.readableBytes());
    }

    @Test
    void rejectsArraysLargerThanTheDeclaredLimit() {
        DataBuf byteArray = new ArrayDataBuf();
        byteArray.writeByteArray(new byte[] {1, 2, 3});

        DataBuf intArray = new ArrayDataBuf();
        intArray.writeVarIntArray(new int[] {1, 2, 3});

        DataBuf longArray = new ArrayDataBuf();
        longArray.writeLongArray(new long[] {1L, 2L, 3L});

        assertThrows(DecoderException.class, () -> byteArray.readByteArray(2));
        assertThrows(DecoderException.class, () -> intArray.readVarIntArray(2));
        assertThrows(DecoderException.class, () -> longArray.readLongArray(null, 2));
    }

    @Test
    void readerAndWriterCanBeAdaptedForOptionalValues() {
        DataBuf buf = new ArrayDataBuf();
        DataOutput.Writer<String> stringWriter = DataOutput.Writer.of((output, value) -> output.writeUtf8(value));
        DataInput.Reader<String> stringReader = DataInput.Reader.of(DataInput::readUtf8);

        stringWriter.asOptional().accept(buf, Optional.of("value"));
        stringWriter.asOptional().accept(buf, Optional.empty());

        assertEquals(Optional.of("value"), stringReader.asOptional().apply(buf));
        assertFalse(stringReader.asOptional().apply(buf).isPresent());
    }
}
