package net.nyana.codec;

import net.nyana.codec.bytebuffer.ArrayDataBuf;
import net.nyana.codec.bytebuffer.DataBuf;
import net.nyana.codec.exception.DecoderException;
import net.nyana.codec.exception.EncoderException;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CodecTest {

    private <T> void assertCodec(Codec<DataBuf, T> codec, T value) {
        DataBuf buf = new ArrayDataBuf();
        codec.encode(value, buf);
        T decoded = codec.decode(buf);
        assertEquals(value, decoded);
    }

    // 测试基础组合 (composite)
    record Item(String id, int amount) {}

    @Test
    void testComposite() {
        Codec<DataBuf, Item> itemCodec = Codec.composite(
                BufCodecs.STRING_UTF8, Item::id,
                BufCodecs.VAR_INT, Item::amount,
                Item::new
        );

        Item item = new Item("minecraft:stone", 64);
        assertCodec(itemCodec, item);
    }

    // 测试映射 (map)
    @Test
    void testMap() {
        // 将数字通过 Codec 转换为字符串表示
        Codec<DataBuf, String> intAsStringCodec = BufCodecs.VAR_INT.map(
                String::valueOf,
                Integer::parseInt
        );

        assertCodec(intAsStringCodec, "123456");
        assertCodec(intAsStringCodec, "-999");
    }

    // 测试链式组合 (apply)
    record Coordinate(int x, int y) {}

    @Test
    void testApply() {
        Codec<DataBuf, Coordinate> coordCodec = BufCodecs.VAR_INT
                .apply(BufCodecs.VAR_INT, Coordinate::x, Coordinate::y, Coordinate::new);

        assertCodec(coordCodec, new Coordinate(15, -30));
    }

    // 测试单元 Codec (unit)
    @Test
    void testUnit() {
        Codec<DataBuf, String> unitCodec = Codec.unit("FixedValue");
        DataBuf buf = new ArrayDataBuf();

        // 编码不会写入任何数据
        unitCodec.encode("Anything", buf);
        assertEquals(0, buf.readableBytes()); // 使用 readableBytes() 代替 writerIndex() 因为接口可能没有暴露该方法

        // 解码永远返回固定的常量值
        assertEquals("FixedValue", unitCodec.decode(buf));
    }

    // 测试多态分派 (dispatch)
    interface Packet {}
    record PingPacket(long time) implements Packet {}
    record MessagePacket(String message) implements Packet {}

    @Test
    void testDispatch() {
        Codec<DataBuf, PingPacket> pingCodec = BufCodecs.LONG.map(PingPacket::new, PingPacket::time);
        Codec<DataBuf, MessagePacket> msgCodec = BufCodecs.STRING_UTF8.map(MessagePacket::new, MessagePacket::message);

        Codec<DataBuf, Packet> packetCodec = BufCodecs.VAR_INT.dispatch(
                packet -> {
                    if (packet instanceof PingPacket) return 0;
                    if (packet instanceof MessagePacket) return 1;
                    throw new IllegalArgumentException("Unknown packet type");
                },
                type -> {
                    if (type == 0) return pingCodec;
                    if (type == 1) return msgCodec;
                    throw new IllegalArgumentException("Unknown packet id: " + type);
                }
        );

        assertCodec(packetCodec, new PingPacket(System.currentTimeMillis()));
        assertCodec(packetCodec, new MessagePacket("Hello Server!"));
    }

    // 测试副作用插入 (peek)
    @Test
    void testPeek() {
        AtomicInteger peekedValue = new AtomicInteger(-1);
        Codec<DataBuf, Integer> peekCodec = BufCodecs.VAR_INT.peek(peekedValue::set);

        DataBuf buf = new ArrayDataBuf();
        peekCodec.encode(42, buf);
        assertEquals(42, peekedValue.get(), "Encode should trigger peek action");

        peekedValue.set(-1); // reset

        int decoded = peekCodec.decode(buf);
        assertEquals(42, decoded);
        assertEquals(42, peekedValue.get(), "Decode should trigger peek action");
    }

    // 测试固定值预期校验 (expect)
    @Test
    void testExpect() {
        Codec<DataBuf, Integer> magicNumberCodec = BufCodecs.VAR_INT.expect(0xCAFEBABE);

        DataBuf buf = new ArrayDataBuf();
        
        // 正常情况: 编码预期值
        magicNumberCodec.encode(0xCAFEBABE, buf);
        assertEquals(0xCAFEBABE, magicNumberCodec.decode(buf));

        // 异常情况: 尝试编码不等于预期值的数据
        assertThrows(EncoderException.class, () -> magicNumberCodec.encode(0xDEADBEEF, new ArrayDataBuf()));

        // 异常情况: 尝试解码不等于预期值的数据
        DataBuf badBuf = new ArrayDataBuf();
        BufCodecs.VAR_INT.encode(0xDEADBEEF, badBuf);
        assertThrows(DecoderException.class, () -> magicNumberCodec.decode(badBuf));
    }

    // 延迟初始化与递归结构 (lazy)
    record TreeNode(int id, List<TreeNode> children) {}

    static Codec<DataBuf, TreeNode> getTreeCodec() {
        return Codec.lazy(() -> Codec.composite(
                BufCodecs.VAR_INT, TreeNode::id,
                BufCodecs.list(getTreeCodec()), TreeNode::children,
                TreeNode::new
        ));
    }

    @Test
    void testLazy() {
        TreeNode root = new TreeNode(1, List.of(
                new TreeNode(2, List.of()),
                new TreeNode(3, List.of(
                        new TreeNode(4, List.of())
                ))
        ));

        assertCodec(getTreeCodec(), root);
    }

    // 集合转换组合 (list / optional)
    record Inventory(Optional<Item> mainHand, List<Item> items) {}

    @Test
    void testListAndOptional() {
        Codec<DataBuf, Item> itemCodec = Codec.composite(
                BufCodecs.STRING_UTF8, Item::id,
                BufCodecs.VAR_INT, Item::amount,
                Item::new
        );

        Codec<DataBuf, Inventory> invCodec = Codec.composite(
                BufCodecs.optional(itemCodec), Inventory::mainHand,
                BufCodecs.list(itemCodec), Inventory::items,
                Inventory::new
        );

        Inventory inv1 = new Inventory(
                Optional.of(new Item("minecraft:sword", 1)),
                List.of(new Item("minecraft:dirt", 64), new Item("minecraft:apple", 12))
        );
        assertCodec(invCodec, inv1);

        Inventory inv2 = new Inventory(Optional.empty(), List.of());
        assertCodec(invCodec, inv2);
    }

}
