package me.lemire.integercompression.benchmarktools;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Arrays;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class BenchmarkTest {
        @Test
        public void kamikazeLogsOnlyMeasuredRuns() {
                int[][] data = new int[1][16384];
                Arrays.setAll(data[0], i -> 3 * i + 1);
                StringWriter output = new StringWriter();
                PrintWriter log = new PrintWriter(output);

                Benchmark.testKamikaze(log, 7, data, 2, false);
                assertEquals("", output.toString());

                Benchmark.testKamikaze(log, 7, data, 2, true);
                String row = output.toString();
                assertTrue(row, row.matches("\"kamikaze PForDelta\",7,[0-9]+[.][0-9]{2},[0-9]+,[0-9]+\\n"));
        }
}
