package edu.ktu.p175b124.interpreter;

import edu.ktu.p175b124.Main;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class ArithmeticTest {
    private String runTest(String filePath) throws Exception {
        PrintStream originalOut = System.out;
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        System.setOut(new PrintStream(bos));

        try {
            Main.main(new String[]{filePath});
        } finally {
            System.setOut(originalOut);
        }

        // Normalize line endings for cross-platform compatibility
        return bos.toString().replace("\r\n", "\n");
    }

    @Test
    public void testBasicArithmetic() throws Exception {
        String output = runTest("samples/tests/arithmetic/math_basic.pur");
        String expected = """
        sum=15
        diff=5
        prod=50
        quot=2
        """;
        assertEquals(expected, output);
    }

    @Test
    public void testComplexMath() throws Exception {
        String output = runTest("samples/tests/arithmetic/math_complex.pur");
        String expected = """
        2^3=8
        complex=25
        """;
        assertEquals(expected, output);
    }

    @Test
    public void testPostfixOperations() throws Exception {
        String output = runTest("samples/tests/arithmetic/postfix.pur");
        String expected = """
        start=1
        captured=1
        current=2
        decremented=1
        """;
        assertEquals(expected, output);
    }
}
