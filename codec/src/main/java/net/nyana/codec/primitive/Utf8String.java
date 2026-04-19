package net.nyana.codec.primitive;

import net.nyana.codec.Codec;
import net.nyana.codec.bytebuffer.DataBuf;
import net.nyana.codec.bytebuffer.DataInput;
import net.nyana.codec.bytebuffer.DataOutput;
import net.nyana.codec.exception.DecoderException;
import net.nyana.codec.exception.EncoderException;

import java.nio.charset.StandardCharsets;

public final class Utf8String {
    private Utf8String() {}

    /**
     * 创建一个带有最大长度限制的字符串编解码器.
     *
     * @param maxLength 允许的最大字符长度.
     * @return 包含读写逻辑的 Codec 实例.
     */
    public static Codec<DataBuf, String> createStringCodec(int maxLength) {
        return new Codec<>() {
            @Override
            public String decode(DataBuf input) {
                return Utf8String.read(input, maxLength);
            }

            @Override
            public void encode(DataBuf output, String value) {
                Utf8String.write(output, value, maxLength);
            }
        };
    }

    /**
     * 从 ByteBuf 中读取一个带有 VarInt 长度前缀的 UTF-8 字符串.
     * 这个方法包含了多重安全检查: 验证声称的长度是否合法, 实际剩余字节是否足够, 以及最终字符串字数是否超标.
     *
     * @param input     包含字符串数据的输入缓冲区.
     * @param maxLength 允许读取的最大字符长度.
     * @return 成功解码后的字符串.
     * @throws DecoderException 如果读取到的长度为负数, 超过最大限制, 或者缓冲区里的数据不够时抛出异常.
     */
    public static String read(final DataInput input, final int maxLength) {
        int maxEncodedLength = maxLength * 3;
        int bufferLength = VarInt.read(input);

        if (bufferLength > maxEncodedLength) {
            throw new DecoderException("The received encoded string buffer length is longer than maximum allowed (" + bufferLength + " > " + maxEncodedLength + ")");
        }
        if (bufferLength < 0) {
            throw new DecoderException("The received encoded string buffer length is less than zero! Weird string!");
        }

        int availableBytes = input.readableBytes();
        if (bufferLength > availableBytes) {
            throw new DecoderException("Not enough bytes in buffer, expected " + bufferLength + ", but got " + availableBytes);
        }

        byte[] bytes = new byte[bufferLength];
        input.readBytes(bytes);
        String result = new String(bytes, StandardCharsets.UTF_8);

        if (result.length() > maxLength) {
            throw new DecoderException("The received string length is longer than maximum allowed (" + result.length() + " > " + maxLength + ")");
        }
        return result;
    }

    /**
     * 将一个字符串以 UTF-8 格式写入到 ByteBuf 中, 并在最前面写上这个字符串占用的字节长度 (VarInt).
     * 在写入之前会检查你的字符串是否超出了规定的最大长度.
     *
     * @param output    用于接收数据的输出缓冲区.
     * @param value     你需要发送/写入的字符串内容.
     * @param maxLength 允许写入的最大字符长度.
     * @throws EncoderException 如果你要写的字符串太长了, 超过了规定的限制, 就会抛出异常拒绝写入.
     */
    public static void write(final DataOutput output, final CharSequence value, final int maxLength) {
        if (value.length() > maxLength) {
            throw new EncoderException("String too big (was " + value.length() + " characters, max " + maxLength + ")");
        }

        byte[] bytes = value.toString().getBytes(StandardCharsets.UTF_8);
        int maxAllowedEncodedLength = maxLength * 3;
        if (bytes.length > maxAllowedEncodedLength) {
            throw new EncoderException("String too big (was " + bytes.length + " bytes encoded, max " + maxAllowedEncodedLength + ")");
        }

        VarInt.write(output, bytes.length);
        output.writeBytes(bytes);
    }
}
