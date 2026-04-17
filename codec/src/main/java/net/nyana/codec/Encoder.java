package net.nyana.codec;

@FunctionalInterface
public interface Encoder<O, T> {

    void encode(O output, T value);

}
