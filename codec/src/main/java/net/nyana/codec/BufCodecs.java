package net.nyana.codec;

import net.nyana.codec.bytebuffer.DataBuf;
import net.nyana.codec.exception.DecoderException;
import net.nyana.codec.primitive.Utf8String;
import net.nyana.codec.primitive.VarInt;
import net.nyana.codec.primitive.VarLong;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class BufCodecs {
    private BufCodecs() {}

    public static final Codec<DataBuf, Boolean> BOOLEAN = new Codec<>() {
        @Override
        public Boolean decode(final DataBuf input) {
            return input.readBoolean();
        }

        @Override
        public void encode(final DataBuf output, final Boolean value) {
            output.writeBoolean(value);
        }
    };

    public static final Codec<DataBuf, Byte> BYTE = new Codec<>() {
        @Override
        public Byte decode(final DataBuf input) {
            return input.readByte();
        }

        @Override
        public void encode(final DataBuf output, final Byte value) {
            output.writeByte(value);
        }
    };

    public static final Codec<DataBuf, Short> SHORT = new Codec<>() {
        @Override
        public Short decode(final DataBuf input) {
            return input.readShort();
        }

        @Override
        public void encode(final DataBuf output, final Short value) {
            output.writeShort(value);
        }
    };

    public static final Codec<DataBuf, Integer> INT = new Codec<>() {
        @Override
        public Integer decode(final DataBuf input) {
            return input.readInt();
        }

        @Override
        public void encode(final DataBuf output, final Integer value) {
            output.writeInt(value);
        }
    };

    public static final Codec<DataBuf, Integer> VAR_INT = new Codec<>() {
        @Override
        public Integer decode(final DataBuf input) {
            try {
                return VarInt.read(input);
            } catch (IndexOutOfBoundsException e) {
                throw new DecoderException("Not enough bytes for VarInt", e);
            }
        }

        @Override
        public void encode(final DataBuf output, final Integer value) {
            VarInt.write(output, value);
        }
    };

    public static final Codec<DataBuf, Long> LONG = new Codec<>() {
        @Override
        public Long decode(final DataBuf input) {
            return input.readLong();
        }

        @Override
        public void encode(final DataBuf output, final Long value) {
            output.writeLong(value);
        }
    };

    public static final Codec<DataBuf, Long> VAR_LONG = new Codec<>() {
        @Override
        public Long decode(final DataBuf input) {
            try {
                return VarLong.read(input);
            } catch (IndexOutOfBoundsException e) {
                throw new DecoderException("Not enough bytes for VarLong", e);
            }
        }

        @Override
        public void encode(final DataBuf output, final Long value) {
            VarLong.write(output, value);
        }
    };

    public static final Codec<DataBuf, Float> FLOAT = new Codec<>() {
        @Override
        public Float decode(final DataBuf input) {
            return input.readFloat();
        }

        @Override
        public void encode(final DataBuf output, final Float value) {
            output.writeFloat(value);
        }
    };

    public static final Codec<DataBuf, Double> DOUBLE = new Codec<>() {
        @Override
        public Double decode(final DataBuf input) {
            return input.readDouble();
        }

        @Override
        public void encode(final DataBuf output, final Double value) {
            output.writeDouble(value);
        }
    };

    public static final Codec<DataBuf, String> STRING_UTF8 = new Codec<>() {
        @Override
        public void encode(final DataBuf output, final String value) {
            Utf8String.write(output, value, 32767);
        }

        @Override
        public String decode(final DataBuf input) {
            return Utf8String.read(input, 32767);
        }
    };

    public static final Codec<DataBuf, byte[]> BYTE_ARRAY = new Codec<>() {
        @Override
        public byte[] decode(final DataBuf input) {
            int size = VarInt.read(input);
            int readableBytes = input.readableBytes();
            if (size > readableBytes) {
                throw new DecoderException("ByteArray with size " + size + " is bigger than allowed " + readableBytes);
            }
            byte[] bytes = new byte[size];
            input.readBytes(bytes);
            return bytes;
        }

        @Override
        public void encode(final DataBuf output, final byte[] value) {
            VarInt.write(output, value.length);
            output.writeBytes(value);
        }
    };

    public static final Codec<DataBuf, long[]> LONG_ARRAY = new Codec<>() {
        @Override
        public long[] decode(final DataBuf input) {
            int size = VarInt.read(input);
            int readable = input.readableBytes() / 8;
            if (size > readable) {
                throw new DecoderException("LongArray with size " + size + " is bigger than allowed " + readable);
            }
            long[] output = new long[size];
            for (int i = 0; i < output.length; i++) {
                output[i] = input.readLong();
            }
            return output;
        }

        @Override
        public void encode(final DataBuf output, final long[] value) {
            VarInt.write(output, value.length);
            for (long l : value) {
                output.writeLong(l);
            }
        }
    };

    public static final Codec<DataBuf, UUID> UUID = new Codec<>() {
        @Override
        public UUID decode(final DataBuf input) {
            return new UUID(input.readLong(), input.readLong());
        }

        @Override
        public void encode(final DataBuf output, final UUID value) {
            output.writeLong(value.getMostSignificantBits());
            output.writeLong(value.getLeastSignificantBits());
        }
    };

    /**
     * 将给定的 Codec 转换为处理 {@code List<V>} 类型的 Codec.
     * 使用 VarInt 编码列表大小，适用于 DataBuf 类型的缓冲区.
     *
     * @param elementCodec 列表元素的 Codec
     * @return 处理列表类型的 Codec
     * @param <V> 列表元素类型
     */
    public static <V> Codec<DataBuf, List<V>> list(final Codec<DataBuf, V> elementCodec) {
        return elementCodec.list(
                DataBuf::readVarInt,
                (buf, size) -> {
                    buf.writeVarInt(size);
                    return null;
                }
        );
    }

    /**
     * 将给定的 Codec 转换为处理 {@code Optional<V>} 类型的 Codec.
     * 使用布尔值标记值是否存在，适用于 DataBuf 类型的缓冲区.
     *
     * @param elementCodec 可选值的 Codec
     * @return 处理 Optional 类型的 Codec
     * @param <V> 可选值类型
     */
    public static <V> Codec<DataBuf, Optional<V>> optional(final Codec<DataBuf, V> elementCodec) {
        return elementCodec.optional(
                DataBuf::readBoolean,
                (buf, present) -> {
                    buf.writeBoolean(present);
                    return null;
                }
        );
    }

}
