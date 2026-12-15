/**
 * This code is released under the
 * Apache License Version 2.0 http://www.apache.org/licenses/.
 *
 * (c) Daniel Lemire, http://lemire.me/en/
 */

package me.lemire.integercompression;

import org.junit.Assert;
import org.junit.Test;

import me.lemire.integercompression.differential.*;
import me.lemire.longcompression.LongVariableByte;

import static me.lemire.integercompression.TestUtils.*;

import java.nio.ByteBuffer;
import java.util.Arrays;

/**
 * Collection of adhoc tests.
 */
@SuppressWarnings({  "static-method" })
public class AdhocTest {

    @Test
    public void testVariableByteBufferPadding() {
        for (int length = 1; length <= 8; length++) {
            int words = (5 * length + 3) / 4;
            int[] input = new int[length];
            long[] longs = new long[length];
            Arrays.fill(input, -1);
            Arrays.fill(longs, -1L);

            VariableByte plain = new VariableByte() {
                @Override
                protected ByteBuffer makeBuffer(int size) {
                    Assert.assertEquals(words * Integer.BYTES, size);
                    return ByteBuffer.allocate(size);
                }
            };
            plain.compress(input, new IntWrapper(), length, new int[words], new IntWrapper());

            IntegratedVariableByte delta = new IntegratedVariableByte() {
                @Override
                protected ByteBuffer makeBuffer(int size) {
                    Assert.assertEquals(words * Integer.BYTES, size);
                    return ByteBuffer.allocate(size);
                }
            };
            for (int i = 0; i < length; i++) {
                input[i] = -i - 1; // Each delta is -1 and uses all five bytes.
            }
            delta.compress(input, new IntWrapper(), length, new int[words], new IntWrapper());
            delta.headlessCompress(input, new IntWrapper(), length, new int[words],
                    new IntWrapper(), new IntWrapper());

            LongVariableByte wide = new LongVariableByte() {
                @Override
                protected ByteBuffer makeBuffer(int size) {
                    Assert.assertEquals(words * Long.BYTES, size);
                    return ByteBuffer.allocate(size);
                }
            };
            wide.compress(longs, new IntWrapper(), length, new long[words], new IntWrapper());
        }
    }

    @Test
    public void testIssue59() {
        FastPFOR128 fastpfor = new FastPFOR128();

        int N = 9984;
        int[] data = new int[N];
        for (var i = 0; i < N; i += 150) {
            data[i] = i;
        }

        int[] compressedoutput1 = new int[N + 1024];

        IntWrapper inputoffset1 = new IntWrapper(0);
        IntWrapper outputoffset1 = new IntWrapper(0);

        fastpfor.compress(data, inputoffset1, N, compressedoutput1, outputoffset1);
        int compressedsize1 = outputoffset1.get();

        int[] recovered1 = new int[N];
        inputoffset1 = new IntWrapper(0);
        outputoffset1 = new IntWrapper(0);
        fastpfor.uncompress(compressedoutput1, outputoffset1, compressedsize1, recovered1, inputoffset1);
        Assert.assertArrayEquals(data, recovered1);

        int[] compressedoutput2 = new int[N + 1024];

        IntWrapper inputoffset2 = new IntWrapper(0);
        IntWrapper outputoffset2 = new IntWrapper(0);

        fastpfor.compress(data, inputoffset2, N, compressedoutput2, outputoffset2);
        int compressedsize2 = outputoffset2.get();

        int[] recovered2 = new int[N];
        inputoffset2 = new IntWrapper(0);
        outputoffset2 = new IntWrapper(0);
        fastpfor.uncompress(compressedoutput2, outputoffset2, compressedsize2, recovered2, inputoffset2);
        Assert.assertArrayEquals(data, recovered2);
    }  

    @Test
    public void testIssue29() {
        for(int x = 0; x < 64; x++) {
          int[] a = {2, 3, 4, 5};
          int[] b = new int[90];
          int[] c = new int[a.length];
          IntegerCODEC codec = new Composition(new BinaryPacking(), new VariableByte());

          IntWrapper aOffset = new IntWrapper(0);
          IntWrapper bOffset = new IntWrapper(x);
          codec.compress(a, aOffset, a.length, b, bOffset);
          int len = bOffset.get() - x;
          bOffset.set(x);
          IntWrapper cOffset = new IntWrapper(0);
          codec.uncompress(b, bOffset, len, c, cOffset);
          Assert.assertArrayEquals(a,c);
        }
    }
    
    /**
     * 
     */
    @Test
    public void testIssue29b() {
        for(int x = 0; x < 64; x++) {
            SkippableIntegerCODEC codec = new SkippableComposition(new BinaryPacking(), new VariableByte());
            int[] a = {2, 3, 4, 5};
            int[] b = new int[x + codec.maxHeadlessCompressedLength(new IntWrapper(0), a.length)];
            int[] c = new int[a.length];
            IntWrapper aOffset = new IntWrapper(0);
            IntWrapper bOffset = new IntWrapper(x);
            codec.headlessCompress(a, aOffset, a.length, b, bOffset);
            int len = bOffset.get() - x;
            bOffset.set(x);
            IntWrapper cOffset = new IntWrapper(0);
            codec.headlessUncompress(b, bOffset, len, c, cOffset, a.length);
            Assert.assertArrayEquals(a,c);
        }
    }
    

    /**
     * 
     */
    @Test
    public void testIssue41() {
        for (int x = 0; x < 64; x++) {
            SkippableIntegratedIntegerCODEC codec = new SkippableIntegratedComposition(new IntegratedBinaryPacking(),
                    new IntegratedVariableByte());
            int[] a = { 2, 3, 4, 5 };
            int[] b = new int[x + codec.maxHeadlessCompressedLength(new IntWrapper(0), a.length)];
            int[] c = new int[a.length];
            IntWrapper aOffset = new IntWrapper(0);
            IntWrapper bOffset = new IntWrapper(x);
            IntWrapper initValue = new IntWrapper(0);

            codec.headlessCompress(a, aOffset, a.length, b, bOffset, initValue);
            int len = bOffset.get() - x;
            bOffset.set(x);
            IntWrapper cOffset = new IntWrapper(0);
            initValue = new IntWrapper(0);
            codec.headlessUncompress(b, bOffset, len, c, cOffset, a.length, initValue);
            Assert.assertArrayEquals(a, c);
        }
    }
 
    @Test
    public void biggerCompressedArray0() {
        // No problem: for comparison.
        IntegerCODEC c = new Composition(new FastPFOR128(), new VariableByte());
        assertSymmetry(c, 0, 16384);
        c = new Composition(new FastPFOR(), new VariableByte());
        assertSymmetry(c, 0, 16384);
    }

    @Test
    public void biggerCompressedArray1() {
        // Compressed array is bigger than original, because of VariableByte.
        IntegerCODEC c = new VariableByte();
        assertSymmetry(c, -1);
    }

    @Test
    public void biggerCompressedArray2() {
        // Compressed array is bigger than original, because of Composition.
        IntegerCODEC c = new Composition(new FastPFOR128(), new VariableByte());
        assertSymmetry(c, 65535, 65535);
        c = new Composition(new FastPFOR(), new VariableByte());
        assertSymmetry(c, 65535, 65535);
    }

    @Test
    public void reusedCodecWritesSameBytesAsFreshOne() {
        int[] fewExceptions = blockWithExceptions(5);
        int[] manyExceptions = blockWithExceptions(40);
        IntegerCODEC[][] freshAndReused = {
                { new FastPFOR(), new FastPFOR() },
                { new FastPFOR128(), new FastPFOR128() } };
        for (IntegerCODEC[] codecs : freshAndReused) {
            IntegerCODEC fresh = codecs[0];
            IntegerCODEC reused = codecs[1];
            int[] expected = compress(fresh, fewExceptions);
            compress(reused, manyExceptions);
            Assert.assertArrayEquals(reused.toString(), expected, compress(reused, fewExceptions));
        }
    }

    private static int[] blockWithExceptions(int exceptions) {
        int[] data = new int[256];
        Arrays.fill(data, 1);
        for (int i = 0; i < exceptions; i++) {
            // 10-bit values: with b = 1, each is an exception 9 bits wide
            data[i * 6] = (1 << 9) | (i * 37 & 0b111111111);
        }
        return data;
    }

    private static int[] compress(IntegerCODEC codec, int[] data) {
        int[] out = new int[data.length * 2 + 1024];
        IntWrapper outpos = new IntWrapper(0);
        codec.compress(data, new IntWrapper(0), data.length, out, outpos);
        return Arrays.copyOf(out, outpos.get());
    }
}
