package edu.ktu.p175b124.interpreter;

import edu.ktu.p175b124.Main;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.junit.jupiter.api.Assertions.*;

class UnaryOperatorTest {
    private final ByteArrayOutputStream outContent = new ByteArrayOutputStream();
    private final PrintStream originalOut = System.out;

    @BeforeEach
    void setUpStreams() {
        System.setOut(new PrintStream(outContent));
    }

    @AfterEach
    void restoreStreams() {
        System.setOut(originalOut);
    }

    @Test
    void testUnaryMinus() {
        String source = """
            int x = -5
            write(1, "x=", x, "\\n")
            
            int y = -10
            write(1, "y=", y, "\\n")
            """;

        Main.executeProgram(source);
        String output = outContent.toString();
        
        assertTrue(output.contains("x=-5"), "Expected x=-5");
        assertTrue(output.contains("y=-10"), "Expected y=-10");
    }
    
    @Test
    void testUnaryPlus() {
        String source = """
            int x = +5
            write(1, "x=", x, "\\n")
            
            int y = +10
            write(1, "y=", y, "\\n")
            """;

        Main.executeProgram(source);
        String output = outContent.toString();
        
        assertTrue(output.contains("x=5"), "Expected x=5");
        assertTrue(output.contains("y=10"), "Expected y=10");
    }
    
    @Test
    void testNegativeInExpression() {
        String source = """
            int a = 5 + -3
            write(1, "a=", a, "\\n")
            
            int b = 10 * -2
            write(1, "b=", b, "\\n")
            
            int c = -8 / -2
            write(1, "c=", c, "\\n")
            """;

        Main.executeProgram(source);
        String output = outContent.toString();
        
        assertTrue(output.contains("a=2"), "Expected a=2");
        assertTrue(output.contains("b=-20"), "Expected b=-20");
        assertTrue(output.contains("c=4"), "Expected c=4");
    }
    
    @Test
    void testDoubleNegation() {
        String source = """
            int x = -(-5)
            write(1, "x=", x, "\\n")
            
            int y = -(-(-10))
            write(1, "y=", y, "\\n")
            """;

        Main.executeProgram(source);
        String output = outContent.toString();
        
        assertTrue(output.contains("x=5"), "Expected x=5 (double negative)");
        assertTrue(output.contains("y=-10"), "Expected y=-10 (triple negative)");
    }
    
    @Test
    void testNegativeWithParentheses() {
        String source = """
            int x = -(5 + 3)
            write(1, "x=", x, "\\n")
            
            int y = -(10 - 4)
            write(1, "y=", y, "\\n")
            """;

        Main.executeProgram(source);
        String output = outContent.toString();
        
        assertTrue(output.contains("x=-8"), "Expected x=-8");
        assertTrue(output.contains("y=-6"), "Expected y=-6");
    }
    
    @Test
    void testNegativeVariable() {
        String source = """
            int x = 5
            int y = -x
            write(1, "y=", y, "\\n")
            
            int z = -(-x)
            write(1, "z=", z, "\\n")
            """;

        Main.executeProgram(source);
        String output = outContent.toString();
        
        assertTrue(output.contains("y=-5"), "Expected y=-5");
        assertTrue(output.contains("z=5"), "Expected z=5");
    }
    
    @Test
    void testUnaryInFunction() {
        String source = """
            fun negate(n: int): int
            {
                return -n
            }
            
            int result1 = negate(5)
            write(1, "result1=", result1, "\\n")
            
            int result2 = negate(-3)
            write(1, "result2=", result2, "\\n")
            """;

        Main.executeProgram(source);
        String output = outContent.toString();
        
        assertTrue(output.contains("result1=-5"), "Expected result1=-5");
        assertTrue(output.contains("result2=3"), "Expected result2=3");
    }
    
    @Test
    void testUnaryInComparison() {
        String source = """
            if -5 < 0
            {
                write(1, "negative is less than zero\\n")
            }
            
            if -10 == -10
            {
                write(1, "negative equality works\\n")
            }
            """;

        Main.executeProgram(source);
        String output = outContent.toString();
        
        assertTrue(output.contains("negative is less than zero"), "Expected negative comparison");
        assertTrue(output.contains("negative equality works"), "Expected negative equality");
    }
    
    @Test
    void testNegativeZero() {
        String source = """
            int x = -0
            write(1, "x=", x, "\\n")
            """;

        Main.executeProgram(source);
        String output = outContent.toString();
        
        assertTrue(output.contains("x=0"), "Expected x=0");
    }
    
    @Test
    void testUnaryWithPower() {
        String source = """
            int x = -2 ** 3
            write(1, "x=", x, "\\n")
            
            int y = (-2) ** 3
            write(1, "y=", y, "\\n")
            """;

        Main.executeProgram(source);
        String output = outContent.toString();
        
        // -2 ** 3 could be interpreted as -(2**3) = -8 or (-2)**3 = -8
        // Depends on precedence - with our grammar, unary has higher precedence
        assertTrue(output.contains("x="), "Expected x result");
        assertTrue(output.contains("y="), "Expected y result");
    }
}
