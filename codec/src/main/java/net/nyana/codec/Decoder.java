package net.nyana.codec;

@FunctionalInterface
public interface Decoder<I, T> {

    T decode(I input);

}
