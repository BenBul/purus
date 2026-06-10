package edu.ktu.p175b124.interpreter;

import edu.ktu.p175b124.Main;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

public class IfStatementTest {

    private String runTest(String filePath) throws Exception {
        PrintStream originalOut = System.out;
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        System.setOut(new PrintStream(bos));

        try {
            Main.main(new String[]{filePath});
        } finally {
            System.setOut(originalOut);
        }

        return bos.toString();
    }

    @Test
    public void testIfStatements() throws Exception {
        String output = runTest("samples/tests/if.pur");

        String expected = "IF alwaysTrue\n" +
                "COND1 OK\n" +
                "\n" +
                "IF\n" +
                "COND1 OK\n" +
                "\n" +
                "IF FALSE OR TRUE\n" +
                "COND1 OK\n" +
                "\n" +
                "IF-ELSE\n" +
                "ELSE\n" +
                "\n" +
                "IF-ELSEIF-ELSE\n" +
                "COND1 OK\n" +
                "\n" +
                "IF-ELSEIF-ELSEIF-ELSE\n" +
                "COND4 OK\n";
        assertEquals(expected.replace("\r\n", "\n"), output.replace("\r\n", "\n"));
    }
}