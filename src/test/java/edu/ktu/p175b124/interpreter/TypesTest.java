package edu.ktu.p175b124.interpreter;

import edu.ktu.p175b124.Main;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class TypesTest {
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
    public void testTypesAndStrings() throws Exception {
        String output = runTest("samples/tests/types/strings.pur");
        String expected = """
        Hello, World!
        int val=42
        math=50
        string val=50
        """;
        assertEquals(expected, output);
    }

    @Test
    public void testVariableAssignment() throws Exception {
        String output = runTest("samples/tests/types/assignment.pur");
        String expected = """
        init=10
        add=15
        mul=30
        """;
        assertEquals(expected, output);
    }
}
