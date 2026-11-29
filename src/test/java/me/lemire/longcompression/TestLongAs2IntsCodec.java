/**
 * This code is released under the
 * Apache License Version 2.0 http://www.apache.org/licenses/.
 *
 * (c) Daniel Lemire, http://lemire.me/en/
 */

package me.lemire.longcompression;

import java.util.Arrays;

import me.lemire.integercompression.BinaryPacking;
import me.lemire.integercompression.Composition;
import me.lemire.integercompression.IntWrapper;
import me.lemire.integercompression.IntegerCODEC;
import me.lemire.integercompression.VariableByte;

import org.junit.Assert;
import org.junit.Test;

/**
 * Edge-cases having caused issue specifically with LongVariableByte.
 * 
 * @author Benoit Lacelle
 */
public class TestLongAs2IntsCodec extends ATestLongCODEC {
	final LongAs2IntsCodec codec = new LongAs2IntsCodec();

	@Override
	public LongCODEC getCodec() {
		return codec;
	}

    @Test
    public void testCodec_intermediateHighPowerOfTwo() {
        Assert.assertEquals(3, LongTestUtils.compress((LongCODEC) codec, new long[] { 1L << 42 }).length);
    }

    @Test
    public void testHighlyCompressedRoundTrip() {
        IntegerCODEC packing = new Composition(new BinaryPacking(), new VariableByte());
        LongCODEC packedCodec = new LongAs2IntsCodec(packing, packing);
        long[] original = new long[1024];
        long[] compressed = new long[original.length];
        IntWrapper compressedEnd = new IntWrapper(2);
        packedCodec.compress(original, new IntWrapper(), original.length, compressed, compressedEnd);

        long[] decoded = new long[original.length + 2];
        Arrays.fill(decoded, -1);
        IntWrapper compressedStart = new IntWrapper(2);
        IntWrapper decodedEnd = new IntWrapper(2);
        packedCodec.uncompress(compressed, compressedStart, compressedEnd.get() - 2, decoded, decodedEnd);

        Assert.assertEquals(compressedEnd.get(), compressedStart.get());
        Assert.assertEquals(decoded.length, decodedEnd.get());
        Assert.assertEquals(-1, decoded[0]);
        Assert.assertEquals(-1, decoded[1]);
        Assert.assertArrayEquals(original, Arrays.copyOfRange(decoded, 2, decoded.length));
    }

}
