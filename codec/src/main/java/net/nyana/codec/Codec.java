package net.nyana.codec;

import net.nyana.codec.buffer.ArrayDataBuf;
import net.nyana.codec.buffer.DataBuf;
import net.nyana.codec.primitive.VarInt;
import net.nyana.codec.util.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Function;

public interface Codec<B extends DataBuf, V> extends Encoder<B, V>, Decoder<B, V> {

    /**
     * 将值编码为 byte[]. 仅适用于 {@code Codec<DataBuf, V>}.
     */
    static <V> byte[] encodeToByteArray(final Codec<DataBuf, V> codec, final V value) {
        ArrayDataBuf buf = new ArrayDataBuf();
        codec.encode(buf, value);
        return buf.toByteArray();
    }

    /**
     * 从 byte[] 解码出值. 仅适用于 {@code Codec<DataBuf, V>}.
     */
    static <V> V decodeFromByteArray(final Codec<DataBuf, V> codec, final byte[] data) {
        return codec.decode(new ArrayDataBuf(data));
    }

    /**
     * 将一个 Encoder 和一个 Decoder 组合成一个 Codec 的实现.
     *
     * @param encoder 编码器
     * @param decoder 解码器
     * @return 编解码器对象
     * @param <B> 输入源/输出源
     * @param <V> 目标类型
     */
    static <B extends DataBuf, V> Codec<B, V> of(final Encoder<B, V> encoder, final Decoder<B, V> decoder) {
        return new Codec<>() {
            @Override
            public V decode(final B input) {
                return decoder.decode(input);
            }

            @Override
            public void encode(final B output, final V value) {
                encoder.encode(output, value);
            }
        };
    }

    /**
     * 将当前 Codec 映射为一个处理新类型对象的 Codec.
     * 通过提供的双向转换函数, 在解码后和编码前自动完成类型转换.
     *
     * @param to 将原始类型 {@code V} 转换为目标类型 {@code O} 的函数, 用于解码时
     * @param from 将目标类型 {@code O} 转换为原始类型 {@code V} 的函数, 用于编码时
     * @return 映射后的新 Codec 对象
     * @param <O> 目标类型
     */
    default <O> Codec<B, O> map(
            final Function<? super V, ? extends O> to,
            final Function<? super O, ? extends V> from
    ) {
        return new Codec<B, O>() {
            @Override
            public O decode(final B input) {
                return to.apply(Codec.this.decode(input));
            }

            @Override
            public void encode(final B output, final O value) {
                Codec.this.encode(output, from.apply(value));
            }
        };
    }

    /**
     * 将当前 Codec 转换为处理列表 {@code List<V>} 类型的 Codec.
     * 编码时会先使用 {@link VarInt} 写入列表的大小, 然后依次写入列表元素;
     * 解码时会先读取大小, 然后依次读取元素并组装为列表.
     *
     * @return 处理列表类型的 Codec 对象
     */
    default Codec<B, List<V>> list() {
        return new Codec<>() {
            @Override
            public List<V> decode(final B input) {
                int size = VarInt.read(input);
                List<V> list = new ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    list.add(Codec.this.decode(input));
                }
                return list;
            }

            @Override
            public void encode(final B output, final List<V> value) {
                VarInt.write(output, value.size());
                for (int i = 0; i < value.size(); i++) {
                    Codec.this.encode(output, value.get(i));
                }
            }
        };
    }

    /**
     * 将当前 Codec 转换为处理 {@code Optional<V>} 类型的 Codec.
     * 编码时会先写入一个布尔值表示值是否存在, 如果存在则继续写入具体的值;
     * 解码时会先读取布尔值, 若为 {@code true} 则继续读取值并包裹为 Optional, 否则返回 {@code Optional.empty()}.
     *
     * @return 处理 Optional 类型的 Codec 对象
     */
    default Codec<B, Optional<V>> optional() {
        return new Codec<>() {
            @Override
            public Optional<V> decode(final B input) {
                return input.readBoolean() ? Optional.of(Codec.this.decode(input)) : Optional.empty();
            }

            @Override
            public void encode(final B output, final Optional<V> value) {
                output.writeBoolean(value.isPresent());
                value.ifPresent(v -> Codec.this.encode(output, v));
            }
        };
    }

    /**
     * 多态分派 Codec. 在当前 Codec 上调用, 当前 Codec 负责编解码类型键,
     * 再根据类型键选择对应的子 Codec 进行编解码.
     *
     * @param typeExtractor 从值中提取类型键
     * @param codecForType 根据类型键获取对应的 Codec
     * @return 多态分派的 Codec
     */
    default <O> Codec<B, O> dispatch(
            final Function<O, V> typeExtractor,
            final Function<V, Codec<B, ? extends O>> codecForType
    ) {
        return new Codec<>() {
            @Override
            public O decode(final B input) {
                V type = Codec.this.decode(input);
                Codec<B, ? extends O> codec = codecForType.apply(type);
                return codec.decode(input);
            }

            @Override
            @SuppressWarnings("unchecked")
            public void encode(final B output, final O value) {
                V type = typeExtractor.apply(value);
                Codec.this.encode(output, type);
                ((Codec<B, O>) codecForType.apply(type)).encode(output, value);
            }
        };
    }

    /**
     * 将多个Codec进行组合, 返回一个新对象的Codec.
     *
     * @param codec1 第一个字段的 Codec.
     * @param getter1 从新对象获取第一个序列化值的函数.
     * @param codec2 第二个字段的 Codec.
     * @param getter2 从新对象获取第二个序列化值的函数.
     * @param constructor 将上方字段组合成新对象的函数.
     * @return 新对象的Codec.
     * @param <B> 输入源/输出源
     * @param <C> 新对象
     * @param <T1> 第一个字段
     * @param <T2> 第二个字段
     */
    static <B extends DataBuf, C, T1, T2> Codec<B, C> composite(
            final Codec<? super B, T1> codec1,
            final Function<C, T1> getter1,
            final Codec<? super B, T2> codec2,
            final Function<C, T2> getter2,
            final BiFunction<T1, T2, C> constructor
    ) {
        return new Codec<>() {
            @Override
            public C decode(final B input) {
                T1 v1 = codec1.decode(input);
                T2 v2 = codec2.decode(input);
                return constructor.apply(v1, v2);
            }

            @Override
            public void encode(final B output, final C value) {
                codec1.encode(output, getter1.apply(value));
                codec2.encode(output, getter2.apply(value));
            }
        };
    }

    static <B extends DataBuf, C, T1, T2, T3> Codec<B, C> composite(
            final Codec<? super B, T1> codec1,
            final Function<C, T1> getter1,
            final Codec<? super B, T2> codec2,
            final Function<C, T2> getter2,
            final Codec<? super B, T3> codec3,
            final Function<C, T3> getter3,
            final Function3<T1, T2, T3, C> constructor
    ) {
        return new Codec<>() {
            @Override
            public C decode(final B input) {
                T1 v1 = codec1.decode(input);
                T2 v2 = codec2.decode(input);
                T3 v3 = codec3.decode(input);
                return constructor.apply(v1, v2, v3);
            }

            @Override
            public void encode(final B output, final C value) {
                codec1.encode(output, getter1.apply(value));
                codec2.encode(output, getter2.apply(value));
                codec3.encode(output, getter3.apply(value));
            }
        };
    }

    static <B extends DataBuf, C, T1, T2, T3, T4> Codec<B, C> composite(
            final Codec<? super B, T1> codec1,
            final Function<C, T1> getter1,
            final Codec<? super B, T2> codec2,
            final Function<C, T2> getter2,
            final Codec<? super B, T3> codec3,
            final Function<C, T3> getter3,
            final Codec<? super B, T4> codec4,
            final Function<C, T4> getter4,
            final Function4<T1, T2, T3, T4, C> constructor
    ) {
        return new Codec<>() {
            @Override
            public C decode(final B input) {
                T1 v1 = codec1.decode(input);
                T2 v2 = codec2.decode(input);
                T3 v3 = codec3.decode(input);
                T4 v4 = codec4.decode(input);
                return constructor.apply(v1, v2, v3, v4);
            }

            @Override
            public void encode(final B output, final C value) {
                codec1.encode(output, getter1.apply(value));
                codec2.encode(output, getter2.apply(value));
                codec3.encode(output, getter3.apply(value));
                codec4.encode(output, getter4.apply(value));
            }
        };
    }

    static <B extends DataBuf, C, T1, T2, T3, T4, T5> Codec<B, C> composite(
            final Codec<? super B, T1> codec1,
            final Function<C, T1> getter1,
            final Codec<? super B, T2> codec2,
            final Function<C, T2> getter2,
            final Codec<? super B, T3> codec3,
            final Function<C, T3> getter3,
            final Codec<? super B, T4> codec4,
            final Function<C, T4> getter4,
            final Codec<? super B, T5> codec5,
            final Function<C, T5> getter5,
            final Function5<T1, T2, T3, T4, T5, C> constructor
    ) {
        return new Codec<B, C>() {
            @Override
            public C decode(final B input) {
                T1 v1 = codec1.decode(input);
                T2 v2 = codec2.decode(input);
                T3 v3 = codec3.decode(input);
                T4 v4 = codec4.decode(input);
                T5 v5 = codec5.decode(input);
                return constructor.apply(v1, v2, v3, v4, v5);
            }

            @Override
            public void encode(final B output, final C value) {
                codec1.encode(output, getter1.apply(value));
                codec2.encode(output, getter2.apply(value));
                codec3.encode(output, getter3.apply(value));
                codec4.encode(output, getter4.apply(value));
                codec5.encode(output, getter5.apply(value));
            }
        };
    }

    static <B extends DataBuf, C, T1, T2, T3, T4, T5, T6> Codec<B, C> composite(
            final Codec<? super B, T1> codec1,
            final Function<C, T1> getter1,
            final Codec<? super B, T2> codec2,
            final Function<C, T2> getter2,
            final Codec<? super B, T3> codec3,
            final Function<C, T3> getter3,
            final Codec<? super B, T4> codec4,
            final Function<C, T4> getter4,
            final Codec<? super B, T5> codec5,
            final Function<C, T5> getter5,
            final Codec<? super B, T6> codec6,
            final Function<C, T6> getter6,
            final Function6<T1, T2, T3, T4, T5, T6, C> constructor
    ) {
        return new Codec<B, C>() {
            @Override
            public C decode(final B input) {
                T1 v1 = codec1.decode(input);
                T2 v2 = codec2.decode(input);
                T3 v3 = codec3.decode(input);
                T4 v4 = codec4.decode(input);
                T5 v5 = codec5.decode(input);
                T6 v6 = codec6.decode(input);
                return constructor.apply(v1, v2, v3, v4, v5, v6);
            }

            @Override
            public void encode(final B output, final C value) {
                codec1.encode(output, getter1.apply(value));
                codec2.encode(output, getter2.apply(value));
                codec3.encode(output, getter3.apply(value));
                codec4.encode(output, getter4.apply(value));
                codec5.encode(output, getter5.apply(value));
                codec6.encode(output, getter6.apply(value));
            }
        };
    }

    static <B extends DataBuf, C, T1, T2, T3, T4, T5, T6, T7> Codec<B, C> composite(
            final Codec<? super B, T1> codec1,
            final Function<C, T1> getter1,
            final Codec<? super B, T2> codec2,
            final Function<C, T2> getter2,
            final Codec<? super B, T3> codec3,
            final Function<C, T3> getter3,
            final Codec<? super B, T4> codec4,
            final Function<C, T4> getter4,
            final Codec<? super B, T5> codec5,
            final Function<C, T5> getter5,
            final Codec<? super B, T6> codec6,
            final Function<C, T6> getter6,
            final Codec<? super B, T7> codec7,
            final Function<C, T7> getter7,
            final Function7<T1, T2, T3, T4, T5, T6, T7, C> constructor
    ) {
        return new Codec<B, C>() {
            @Override
            public C decode(final B input) {
                T1 v1 = codec1.decode(input);
                T2 v2 = codec2.decode(input);
                T3 v3 = codec3.decode(input);
                T4 v4 = codec4.decode(input);
                T5 v5 = codec5.decode(input);
                T6 v6 = codec6.decode(input);
                T7 v7 = codec7.decode(input);
                return constructor.apply(v1, v2, v3, v4, v5, v6, v7);
            }

            @Override
            public void encode(final B output, final C value) {
                codec1.encode(output, getter1.apply(value));
                codec2.encode(output, getter2.apply(value));
                codec3.encode(output, getter3.apply(value));
                codec4.encode(output, getter4.apply(value));
                codec5.encode(output, getter5.apply(value));
                codec6.encode(output, getter6.apply(value));
                codec7.encode(output, getter7.apply(value));
            }
        };
    }

    static <B extends DataBuf, C, T1, T2, T3, T4, T5, T6, T7, T8> Codec<B, C> composite(
            final Codec<? super B, T1> codec1,
            final Function<C, T1> getter1,
            final Codec<? super B, T2> codec2,
            final Function<C, T2> getter2,
            final Codec<? super B, T3> codec3,
            final Function<C, T3> getter3,
            final Codec<? super B, T4> codec4,
            final Function<C, T4> getter4,
            final Codec<? super B, T5> codec5,
            final Function<C, T5> getter5,
            final Codec<? super B, T6> codec6,
            final Function<C, T6> getter6,
            final Codec<? super B, T7> codec7,
            final Function<C, T7> getter7,
            final Codec<? super B, T8> codec8,
            final Function<C, T8> getter8,
            final Function8<T1, T2, T3, T4, T5, T6, T7, T8, C> constructor
    ) {
        return new Codec<B, C>() {
            @Override
            public C decode(final B input) {
                T1 v1 = codec1.decode(input);
                T2 v2 = codec2.decode(input);
                T3 v3 = codec3.decode(input);
                T4 v4 = codec4.decode(input);
                T5 v5 = codec5.decode(input);
                T6 v6 = codec6.decode(input);
                T7 v7 = codec7.decode(input);
                T8 v8 = codec8.decode(input);
                return constructor.apply(v1, v2, v3, v4, v5, v6, v7, v8);
            }

            @Override
            public void encode(final B output, final C value) {
                codec1.encode(output, getter1.apply(value));
                codec2.encode(output, getter2.apply(value));
                codec3.encode(output, getter3.apply(value));
                codec4.encode(output, getter4.apply(value));
                codec5.encode(output, getter5.apply(value));
                codec6.encode(output, getter6.apply(value));
                codec7.encode(output, getter7.apply(value));
                codec8.encode(output, getter8.apply(value));
            }
        };
    }

    static <B extends DataBuf, C, T1, T2, T3, T4, T5, T6, T7, T8, T9> Codec<B, C> composite(
            final Codec<? super B, T1> codec1,
            final Function<C, T1> getter1,
            final Codec<? super B, T2> codec2,
            final Function<C, T2> getter2,
            final Codec<? super B, T3> codec3,
            final Function<C, T3> getter3,
            final Codec<? super B, T4> codec4,
            final Function<C, T4> getter4,
            final Codec<? super B, T5> codec5,
            final Function<C, T5> getter5,
            final Codec<? super B, T6> codec6,
            final Function<C, T6> getter6,
            final Codec<? super B, T7> codec7,
            final Function<C, T7> getter7,
            final Codec<? super B, T8> codec8,
            final Function<C, T8> getter8,
            final Codec<? super B, T9> codec9,
            final Function<C, T9> getter9,
            final Function9<T1, T2, T3, T4, T5, T6, T7, T8, T9, C> constructor
    ) {
        return new Codec<B, C>() {
            @Override
            public C decode(final B input) {
                T1 v1 = codec1.decode(input);
                T2 v2 = codec2.decode(input);
                T3 v3 = codec3.decode(input);
                T4 v4 = codec4.decode(input);
                T5 v5 = codec5.decode(input);
                T6 v6 = codec6.decode(input);
                T7 v7 = codec7.decode(input);
                T8 v8 = codec8.decode(input);
                T9 v9 = codec9.decode(input);
                return constructor.apply(v1, v2, v3, v4, v5, v6, v7, v8, v9);
            }

            @Override
            public void encode(final B output, final C value) {
                codec1.encode(output, getter1.apply(value));
                codec2.encode(output, getter2.apply(value));
                codec3.encode(output, getter3.apply(value));
                codec4.encode(output, getter4.apply(value));
                codec5.encode(output, getter5.apply(value));
                codec6.encode(output, getter6.apply(value));
                codec7.encode(output, getter7.apply(value));
                codec8.encode(output, getter8.apply(value));
                codec9.encode(output, getter9.apply(value));
            }
        };
    }

    static <B extends DataBuf, C, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10> Codec<B, C> composite(
            final Codec<? super B, T1> codec1,
            final Function<C, T1> getter1,
            final Codec<? super B, T2> codec2,
            final Function<C, T2> getter2,
            final Codec<? super B, T3> codec3,
            final Function<C, T3> getter3,
            final Codec<? super B, T4> codec4,
            final Function<C, T4> getter4,
            final Codec<? super B, T5> codec5,
            final Function<C, T5> getter5,
            final Codec<? super B, T6> codec6,
            final Function<C, T6> getter6,
            final Codec<? super B, T7> codec7,
            final Function<C, T7> getter7,
            final Codec<? super B, T8> codec8,
            final Function<C, T8> getter8,
            final Codec<? super B, T9> codec9,
            final Function<C, T9> getter9,
            final Codec<? super B, T10> codec10,
            final Function<C, T10> getter10,
            final Function10<T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, C> constructor
    ) {
        return new Codec<B, C>() {
            @Override
            public C decode(final B input) {
                T1 v1 = codec1.decode(input);
                T2 v2 = codec2.decode(input);
                T3 v3 = codec3.decode(input);
                T4 v4 = codec4.decode(input);
                T5 v5 = codec5.decode(input);
                T6 v6 = codec6.decode(input);
                T7 v7 = codec7.decode(input);
                T8 v8 = codec8.decode(input);
                T9 v9 = codec9.decode(input);
                T10 v10 = codec10.decode(input);
                return constructor.apply(v1, v2, v3, v4, v5, v6, v7, v8, v9, v10);
            }

            @Override
            public void encode(final B output, final C value) {
                codec1.encode(output, getter1.apply(value));
                codec2.encode(output, getter2.apply(value));
                codec3.encode(output, getter3.apply(value));
                codec4.encode(output, getter4.apply(value));
                codec5.encode(output, getter5.apply(value));
                codec6.encode(output, getter6.apply(value));
                codec7.encode(output, getter7.apply(value));
                codec8.encode(output, getter8.apply(value));
                codec9.encode(output, getter9.apply(value));
                codec10.encode(output, getter10.apply(value));
            }
        };
    }

    static <B extends DataBuf, C, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11> Codec<B, C> composite(
            final Codec<? super B, T1> codec1,
            final Function<C, T1> getter1,
            final Codec<? super B, T2> codec2,
            final Function<C, T2> getter2,
            final Codec<? super B, T3> codec3,
            final Function<C, T3> getter3,
            final Codec<? super B, T4> codec4,
            final Function<C, T4> getter4,
            final Codec<? super B, T5> codec5,
            final Function<C, T5> getter5,
            final Codec<? super B, T6> codec6,
            final Function<C, T6> getter6,
            final Codec<? super B, T7> codec7,
            final Function<C, T7> getter7,
            final Codec<? super B, T8> codec8,
            final Function<C, T8> getter8,
            final Codec<? super B, T9> codec9,
            final Function<C, T9> getter9,
            final Codec<? super B, T10> codec10,
            final Function<C, T10> getter10,
            final Codec<? super B, T11> codec11,
            final Function<C, T11> getter11,
            final Function11<T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, C> constructor
    ) {
        return new Codec<B, C>() {
            @Override
            public C decode(final B input) {
                T1 v1 = codec1.decode(input);
                T2 v2 = codec2.decode(input);
                T3 v3 = codec3.decode(input);
                T4 v4 = codec4.decode(input);
                T5 v5 = codec5.decode(input);
                T6 v6 = codec6.decode(input);
                T7 v7 = codec7.decode(input);
                T8 v8 = codec8.decode(input);
                T9 v9 = codec9.decode(input);
                T10 v10 = codec10.decode(input);
                T11 v11 = codec11.decode(input);
                return constructor.apply(v1, v2, v3, v4, v5, v6, v7, v8, v9, v10, v11);
            }

            @Override
            public void encode(final B output, final C value) {
                codec1.encode(output, getter1.apply(value));
                codec2.encode(output, getter2.apply(value));
                codec3.encode(output, getter3.apply(value));
                codec4.encode(output, getter4.apply(value));
                codec5.encode(output, getter5.apply(value));
                codec6.encode(output, getter6.apply(value));
                codec7.encode(output, getter7.apply(value));
                codec8.encode(output, getter8.apply(value));
                codec9.encode(output, getter9.apply(value));
                codec10.encode(output, getter10.apply(value));
                codec11.encode(output, getter11.apply(value));
            }
        };
    }

    static <B extends DataBuf, C, T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12> Codec<B, C> composite(
            final Codec<? super B, T1> codec1,
            final Function<C, T1> getter1,
            final Codec<? super B, T2> codec2,
            final Function<C, T2> getter2,
            final Codec<? super B, T3> codec3,
            final Function<C, T3> getter3,
            final Codec<? super B, T4> codec4,
            final Function<C, T4> getter4,
            final Codec<? super B, T5> codec5,
            final Function<C, T5> getter5,
            final Codec<? super B, T6> codec6,
            final Function<C, T6> getter6,
            final Codec<? super B, T7> codec7,
            final Function<C, T7> getter7,
            final Codec<? super B, T8> codec8,
            final Function<C, T8> getter8,
            final Codec<? super B, T9> codec9,
            final Function<C, T9> getter9,
            final Codec<? super B, T10> codec10,
            final Function<C, T10> getter10,
            final Codec<? super B, T11> codec11,
            final Function<C, T11> getter11,
            final Codec<? super B, T12> codec12,
            final Function<C, T12> getter12,
            final Function12<T1, T2, T3, T4, T5, T6, T7, T8, T9, T10, T11, T12, C> constructor
    ) {
        return new Codec<>() {
            @Override
            public C decode(final B input) {
                T1 v1 = codec1.decode(input);
                T2 v2 = codec2.decode(input);
                T3 v3 = codec3.decode(input);
                T4 v4 = codec4.decode(input);
                T5 v5 = codec5.decode(input);
                T6 v6 = codec6.decode(input);
                T7 v7 = codec7.decode(input);
                T8 v8 = codec8.decode(input);
                T9 v9 = codec9.decode(input);
                T10 v10 = codec10.decode(input);
                T11 v11 = codec11.decode(input);
                T12 v12 = codec12.decode(input);
                return constructor.apply(v1, v2, v3, v4, v5, v6, v7, v8, v9, v10, v11, v12);
            }

            @Override
            public void encode(final B output, final C value) {
                codec1.encode(output, getter1.apply(value));
                codec2.encode(output, getter2.apply(value));
                codec3.encode(output, getter3.apply(value));
                codec4.encode(output, getter4.apply(value));
                codec5.encode(output, getter5.apply(value));
                codec6.encode(output, getter6.apply(value));
                codec7.encode(output, getter7.apply(value));
                codec8.encode(output, getter8.apply(value));
                codec9.encode(output, getter9.apply(value));
                codec10.encode(output, getter10.apply(value));
                codec11.encode(output, getter11.apply(value));
                codec12.encode(output, getter12.apply(value));
            }
        };
    }
}
