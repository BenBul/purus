package edu.ktu.p175b124.interpreter;

import edu.ktu.p175b124.Main;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.junit.jupiter.api.Assertions.*;

class FunctionTest {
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
    void testRecursiveFibonacci() {
        String source = """
            fun fib(n: int): int
            {
                if n <= 1
                {
                    return n
                }
                return fib(n - 1) + fib(n - 2)
            }
            
            int result0 = fib(0)
            write(1, "fib(0)=", result0, "\\n")
            
            int result1 = fib(1)
            write(1, "fib(1)=", result1, "\\n")
            
            int result5 = fib(5)
            write(1, "fib(5)=", result5, "\\n")
            
            int result10 = fib(10)
            write(1, "fib(10)=", result10, "\\n")
            """;

        Main.executeProgram(source);
        String output = outContent.toString();
        
        assertTrue(output.contains("fib(0)=0"), "Expected fib(0)=0");
        assertTrue(output.contains("fib(1)=1"), "Expected fib(1)=1");
        assertTrue(output.contains("fib(5)=5"), "Expected fib(5)=5");
        assertTrue(output.contains("fib(10)=55"), "Expected fib(10)=55");
    }
    
    @Test
    void testSimpleFunction() {
        String source = """
            fun add(a: int, b: int): int
            {
                return a + b
            }
            
            int result = add(3, 7)
            write(1, "Result: ", result, "\\n")
            """;

        Main.executeProgram(source);
        String output = outContent.toString();
        
        assertTrue(output.contains("Result: 10"), "Expected Result: 10");
    }
    
    @Test
    void testFunctionWithoutReturn() {
        String source = """
            fun printMessage(msg: string): void
            {
                write(1, "Message: ", msg, "\\n")
            }
            
            printMessage("Hello")
            """;

        Main.executeProgram(source);
        String output = outContent.toString();
        
        assertTrue(output.contains("Message: Hello"), "Expected Message: Hello");
    }
    
    @Test
    void testRecursiveFactorial() {
        String source = """
            fun factorial(n: int): int
            {
                if n <= 1
                {
                    return 1
                }
                return n * factorial(n - 1)
            }
            
            int result = factorial(5)
            write(1, "5! = ", result, "\\n")
            """;

        Main.executeProgram(source);
        String output = outContent.toString();
        
        assertTrue(output.contains("5! = 120"), "Expected 5! = 120");
    }
    
    @Test
    void testFunctionWithLocalVariables() {
        String source = """
            fun calculate(x: int, y: int): int
            {
                int sum = x + y
                int product = x * y
                return sum + product
            }
            
            int result = calculate(3, 4)
            write(1, "Result: ", result, "\\n")
            """;

        Main.executeProgram(source);
        String output = outContent.toString();
        
        // 3 + 4 = 7, 3 * 4 = 12, 7 + 12 = 19
        assertTrue(output.contains("Result: 19"), "Expected Result: 19");
    }
    
    @Test
    void testNestedFunctionCalls() {
        String source = """
            fun double(n: int): int
            {
                return n * 2
            }
            
            fun quadruple(n: int): int
            {
                return double(double(n))
            }
            
            int result = quadruple(5)
            write(1, "Result: ", result, "\\n")
            """;

        Main.executeProgram(source);
        String output = outContent.toString();
        
        assertTrue(output.contains("Result: 20"), "Expected Result: 20");
    }
    
    @Test
    void testFunctionParameterShadowing() {
        String source = """
            int x = 10
            
            fun test(x: int): int
            {
                return x * 2
            }
            
            int result = test(5)
            write(1, "Result: ", result, "\\n")
            write(1, "Global x: ", x, "\\n")
            """;

        Main.executeProgram(source);
        String output = outContent.toString();
        
        assertTrue(output.contains("Result: 10"), "Expected Result: 10");
        assertTrue(output.contains("Global x: 10"), "Expected Global x: 10");
    }
    
    @Test
    void testUndefinedFunction() {
        String source = """
            int result = unknownFunc(5)
            """;

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            Main.executeProgram(source);
        });
        
        assertTrue(exception.getMessage().contains("Undefined function"), 
                   "Expected undefined function error");
    }
    
    @Test
    void testWrongNumberOfArguments() {
        String source = """
            fun add(a: int, b: int): int
            {
                return a + b
            }
            
            int result = add(5)
            """;

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            Main.executeProgram(source);
        });
        
        assertTrue(exception.getMessage().contains("expects") && 
                   exception.getMessage().contains("arguments"), 
                   "Expected wrong argument count error");
    }

    @Test
    void testScopeShadowing() {
        String source = """
            int outerVar = 100
            
            fun testScope(): int
            {
                int outerVar = 50
                return outerVar
            }
            
            int result = testScope()
            write(1, "Result: ", result, "\\n")
            write(1, "Outer: ", outerVar, "\\n")
            """;

        Main.executeProgram(source);
        
        String output = outContent.toString();
        assertTrue(output.contains("Result: 50"), "Function should use its own shadowed variable");
        assertTrue(output.contains("Outer: 100"), "Outer variable should remain unchanged");
    }

    @Test
    void testScopeModification() {
        String source = """
            int outerVar = 100
            
            fun testScope(): int
            {
                outerVar = 50
                return outerVar
            }
            
            int result = testScope()
            write(1, "Result: ", result, "\\n")
            write(1, "Outer: ", outerVar, "\\n")
            """;

        Main.executeProgram(source);
        
        String output = outContent.toString();
        assertTrue(output.contains("Result: 50"), "Function should modify outer variable");
        assertTrue(output.contains("Outer: 50"), "Outer variable should be modified");
    }

    @Test
    void testScopeLocalVariable() {
        String source = """
            int outerVar = 100
            
            fun testScope(): int
            {
                int localVar = 50
                return localVar + outerVar
            }
            
            int result = testScope()
            write(1, "Result: ", result, "\\n")
            write(1, "Outer: ", outerVar, "\\n")
            """;

        Main.executeProgram(source);
        
        String output = outContent.toString();
        assertTrue(output.contains("Result: 150"), "Function should use local and outer variables");
        assertTrue(output.contains("Outer: 100"), "Outer variable should remain unchanged");
    }

    @Test
    void testScopeRedeclarationInSameScopeNotAllowed() {
        String source = """
            int outerVar = 100
            int outerVar = 50
            """;

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            Main.executeProgram(source);
        });
        
        assertTrue(exception.getMessage().contains("Variable redeclaration is not allowed"), 
                   "Should not allow variable redeclaration in the same scope");
    }
}
