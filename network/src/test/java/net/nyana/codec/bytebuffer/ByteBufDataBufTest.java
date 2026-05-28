package net.nyana.codec.bytebuffer;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

class ByteBufDataBufTest {

    @Test
    void wrapsByteBufAsADataBuf() {
        ByteBuf delegate = Unpooled.buffer();
        ByteBufDataBuf buf = new ByteBufDataBuf(delegate);

        assertInstanceOf(ByteBuf.class, buf);
        assertInstanceOf(DataBuf.class, buf);
        assertSame(delegate, buf.source());
        assertSame(delegate, buf.unwrap());
    }

    @Test
    void delegatesByteBufOperationsToTheWrappedBuffer() {
        ByteBuf delegate = Unpooled.buffer();
        ByteBufDataBuf buf = new ByteBufDataBuf(delegate);
        ByteBuf returned = buf.writeInt(0x12345678).writeBoolean(true).writeByte(0x7f);

        assertSame(buf, returned);
        assertEquals(6, delegate.readableBytes());
        assertEquals(0x12345678, delegate.readInt());
        assertEquals(true, delegate.readBoolean());
        assertEquals(0x7f, delegate.readByte());
    }

    @Test
    void supportsDataBufDefaultUtilityMethods() {
        UUID uuid = UUID.fromString("6e6c3d3c-2273-4b4d-a452-401ebcf8fc3f");
        ByteBufDataBuf buf = new ByteBufDataBuf(Unpooled.buffer());

        buf.writeUUID(uuid);
        buf.writeUtf8("nyana");
        buf.writeByteArray(new byte[] {1, 2, 3});
        buf.writeCollection(List.of("a", "b"), DataOutput.Writer.of((output, value) -> output.writeUtf8(value)));

        assertEquals(uuid, buf.readUUID());
        assertEquals("nyana", buf.readUtf8());
        assertArrayEquals(new byte[] {1, 2, 3}, buf.readByteArray());
        assertEquals(List.of("a", "b"), buf.readCollection(java.util.ArrayList::new, DataInput.Reader.of(DataInput::readUtf8)));
    }
}
