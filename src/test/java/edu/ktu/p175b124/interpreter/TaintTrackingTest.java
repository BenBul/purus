package edu.ktu.p175b124.interpreter;

import edu.ktu.p175b124.Main;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;

import static org.junit.jupiter.api.Assertions.*;

class TaintTrackingTest {
    private final ByteArrayOutputStream outContent = new ByteArrayOutputStream();
    private final PrintStream originalOut = System.out;
    private final InputStream originalIn = System.in;

    @BeforeEach
    void setUpStreams() {
        System.setOut(new PrintStream(outContent));
    }

    @AfterEach
    void restoreStreams() {
        System.setOut(originalOut);
        System.setIn(originalIn);
    }

    @Test
    void testTaintSpreadsThroughAddition() {
        String input = "42\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        String source = """
            string taintedInput = readLine()
            int tainted = int(taintedInput)
            int clean = 10
            int result = clean + tainted
            int untainted = untaint(result)
            write(1, untainted)
            """;

        Main.executeProgram(source);
        String output = outContent.toString();
        
        assertEquals("52", output);
    }

    @Test
    void testTaintSpreadsThroughMultiplication() {
        String input = "5\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        String source = """
            string taintedInput = readLine()
            int tainted = int(taintedInput)
            int clean = 3
            int result = clean * tainted
            int untainted = untaint(result)
            write(1, untainted)
            """;

        Main.executeProgram(source);
        String output = outContent.toString();
        
        assertEquals("15", output);
    }

    @Test
    void testTaintSpreadsThroughSubtraction() {
        String input = "30\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        String source = """
            string taintedInput = readLine()
            int tainted = int(taintedInput)
            int clean = 50
            int result = clean - tainted
            int untainted = untaint(result)
            write(1, untainted)
            """;

        Main.executeProgram(source);
        String output = outContent.toString();
        
        assertEquals("20", output);
    }

    @Test
    void testWriteRejectsTaintedData() {
        String input = "42\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        String source = """
            string tainted = readLine()
            write(1, tainted)
            """;

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            Main.executeProgram(source);
        });
        
        assertTrue(exception.getMessage().contains("write() does not accept tainted data"));
    }

    @Test
    void testWriteRejectsTaintedInteger() {
        String input = "42\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        String source = """
            string taintedStr = readLine()
            int tainted = int(taintedStr)
            int result = tainted + 5
            write(1, string(result))
            """;

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            Main.executeProgram(source);
        });
        
        assertTrue(exception.getMessage().contains("write() does not accept tainted data"));
    }

    @Test
    void testUntaintFunction() {
        String input = "100\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        String source = """
            string tainted = readLine()
            string clean = untaint(tainted)
            write(1, clean)
            """;

        Main.executeProgram(source);
        String output = outContent.toString();
        
        assertEquals("100", output);
    }

    @Test
    void testFunctionWithoutAnnotationRejectsTainted() {
        String input = "10\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        String source = """
            fun double(value: int): int {
                return value * 2
            }
            
            string taintedStr = readLine()
            int tainted = int(taintedStr)
            int result = double(tainted)
            """;

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            Main.executeProgram(source);
        });
        
        assertTrue(exception.getMessage().contains("does not accept tainted values"));
    }

    @Test
    void testFunctionWithAnnotationAcceptsTainted() {
        String input = "10\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        String source = """
            fun double(value: @int): int {
                return untaint(value * 2)
            }
            
            string taintedStr = readLine()
            int tainted = int(taintedStr)
            int result = double(tainted)
            int clean = result
            write(1, clean)
            """;

        Main.executeProgram(source);
        String output = outContent.toString();
        
        assertEquals("20", output);
    }

    @Test
    void testFunctionWithAnnotationAcceptsUntainted() {
        String source = """
            fun double(value: @int): int {
                return value * 2
            }
            
            int clean = 10
            int result = double(clean)
            write(1, result)
            """;

        Main.executeProgram(source);
        String output = outContent.toString();
        
        assertEquals("20", output);
    }

    @Test
    void testFunctionReturnsTaintedValue() {
        String source = """
            fun makeTainted(value: int): @int {
                return value * 2
            }
            
            int clean = 10
            int tainted = makeTainted(clean)
            int untainted = untaint(tainted)
            write(1, untainted)
            """;

        Main.executeProgram(source);
        String output = outContent.toString();
        
        assertEquals("20", output);
    }

    @Test
    void testFunctionReturnsTaintedValueCannotWrite() {
        String source = """
            fun makeTainted(value: int): @int {
                return value * 2
            }
            
            int clean = 10
            int tainted = makeTainted(clean)
            write(1, tainted)
            """;

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            Main.executeProgram(source);
        });
        
        assertTrue(exception.getMessage().contains("write() does not accept tainted"));
    }

    @Test
    void testOpenRejectsTaintedFilename() {
        String input = "test.txt\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        String source = """
            string taintedFilename = readLine()
            int fd = open(taintedFilename)
            """;

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            Main.executeProgram(source);
        });
        
        assertTrue(exception.getMessage().contains("open() does not accept tainted values"));
    }

    @Test
    void testCloseRejectsTaintedFileDescriptor() {
        String input = "2\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        String source = """
            string taintedStr = readLine()
            int taintedFd = int(taintedStr)
            close(taintedFd)
            """;

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            Main.executeProgram(source);
        });
        
        assertTrue(exception.getMessage().contains("close() does not accept tainted"));
    }

    @Test
    void testReadLineReturnsTaintedValue() {
        String input = "hello\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        String source = """
            string tainted = readLine()
            string clean = untaint(tainted)
            write(1, clean)
            """;

        Main.executeProgram(source);
        String output = outContent.toString();
        
        assertEquals("hello", output);
    }

    @Test
    void testTaintSpreadsThroughStringConcatenation() {
        String input = "world\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        String source = """
            string tainted = readLine()
            string clean = "hello "
            string result = clean + tainted
            string untainted = untaint(result)
            write(1, untainted)
            """;

        Main.executeProgram(source);
        String output = outContent.toString();
        
        assertTrue(output.contains("hello world"));
    }

    @Test
    void testMultipleOperationsPreserveTaint() {
        String input = "5\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        String source = """
            string taintedStr = readLine()
            int tainted = int(taintedStr)
            int step1 = tainted + 10
            int step2 = step1 * 2
            int step3 = step2 - 5
            int clean = untaint(step3)
            write(1, clean)
            """;

        Main.executeProgram(source);
        String output = outContent.toString();
        
        assertEquals("25", output);
    }

    @Test
    void testFunctionWithMultipleTaintedParameters() {
        String input = "3\n5\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        String source = """
            fun add(a: @int, b: @int): int {
                return untaint(a + b)
            }
            
            string str1 = readLine()
            string str2 = readLine()
            int tainted1 = int(str1)
            int tainted2 = int(str2)
            int result = add(tainted1, tainted2)
            int clean = result
            write(1, clean)
            """;

        Main.executeProgram(source);
        String output = outContent.toString();
        
        assertEquals("8", output);
    }

    @Test
    void testTaintedValueInPowerOperation() {
        String input = "3\n";
        System.setIn(new ByteArrayInputStream(input.getBytes()));

        String source = """
            string taintedStr = readLine()
            int tainted = int(taintedStr)
            int base = 2
            int result = base ** tainted
            int clean = untaint(result)
            write(1, clean)
            """;

        Main.executeProgram(source);
        String output = outContent.toString();
        
        assertEquals("8", output);
    }
}
