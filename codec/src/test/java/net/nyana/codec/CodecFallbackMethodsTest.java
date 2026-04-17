package net.nyana.codec;

import net.nyana.codec.buffer.ArrayDataBuf;
import net.nyana.codec.buffer.DataBuf;
import net.nyana.codec.exception.EncoderException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CodecFallbackMethodsTest {

    @Test
    void recoverFallsBackOnCodecException() {
        Codec<DataBuf, Integer> codec = StandardCodecs.VAR_INT.expect(2).recover(error -> 99);

        assertEquals(99, codec.decode(new ArrayDataBuf(new byte[]{3})));
    }

    @Test
    void orElseUsesConstantFallback() {
        Codec<DataBuf, Integer> codec = StandardCodecs.VAR_INT.expect(2).orElse(7);

        assertEquals(7, codec.decode(new ArrayDataBuf(new byte[]{3})));
    }

    @Test
    void orElseGetUsesLazyFallback() {
        Codec<DataBuf, Integer> codec = StandardCodecs.VAR_INT.expect(2).orElseGet(() -> 8);

        assertEquals(8, codec.decode(new ArrayDataBuf(new byte[]{3})));
    }

    @Test
    void recoverDoesNotChangeEncodeBehavior() {
        Codec<DataBuf, Integer> codec = StandardCodecs.VAR_INT.expect(2).recover(error -> 99);

        assertThrows(EncoderException.class, () -> codec.encode(new ArrayDataBuf(), 3));
    }

    @Test
    void recoverDoesNotSwallowNonCodecException() {
        Codec<DataBuf, Integer> codec = Codec.<DataBuf, Integer>of(
                (buf, value) -> { },
                buf -> {
                    throw new IllegalStateException("boom");
                }
        ).recover(error -> 99);

        IllegalStateException error = assertThrows(IllegalStateException.class, () -> codec.decode(new ArrayDataBuf()));
        assertEquals("boom", error.getMessage());
    }
}
