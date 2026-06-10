package edu.ktu.p175b124.interpreter;

import edu.ktu.p175b124.Main;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.junit.jupiter.api.Assertions.*;

class ScopeTest {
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
    void testWhileLoopLocalVariableScope() {
        String source = """
            int a = 0
            int b = 1
            int i = 1
            
            while i <= 5 {
                int next_fib = a + b
                a = b
                b = next_fib
                i++
            }
            
            write(1, "Final a: ", a, "\\n")
            write(1, "Final b: ", b, "\\n")
            """;

        Main.executeProgram(source);
        
        String output = outContent.toString();
        assertTrue(output.contains("Final a: 5"), "Variable 'a' should be 5 after 5 Fibonacci iterations");
        assertTrue(output.contains("Final b: 8"), "Variable 'b' should be 8 after 5 Fibonacci iterations");
    }

    @Test
    void testWhileLoopCannotAccessLocalVariable() {
        String source = """
            int i = 1
            
            while i <= 3 {
                int localVar = i * 10
                i++
            }
            
            write(1, localVar, "\\n")
            """;

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            Main.executeProgram(source);
        });
        
        assertTrue(exception.getMessage().contains("Undefined variable: localVar"), 
                   "Should not access variable declared inside while loop from outside");
    }

    @Test
    void testIfBlockLocalVariableScope() {
        String source = """
            int x = 10
            
            if x > 5 {
                int result = x * 2
                write(1, "Inside if: ", result, "\\n")
            }
            
            write(1, result, "\\n")
            """;

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            Main.executeProgram(source);
        });
        
        assertTrue(exception.getMessage().contains("Undefined variable: result"), 
                   "Should not access variable declared inside if block from outside");
    }

    @Test
    void testElseBlockLocalVariableScope() {
        String source = """
            int x = 3
            
            if x > 5 {
                int result = x * 2
            } else {
                int result = x * 3
                write(1, "Inside else: ", result, "\\n")
            }
            
            write(1, result, "\\n")
            """;

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            Main.executeProgram(source);
        });
        
        assertTrue(exception.getMessage().contains("Undefined variable: result"), 
                   "Should not access variable declared inside else block from outside");
    }

    @Test
    void testVariableRedeclarationInSameScope() {
        String source = """
            int x = 10
            int x = 20
            """;

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            Main.executeProgram(source);
        });
        
        assertTrue(exception.getMessage().contains("Variable redeclaration is not allowed"), 
                   "Should not allow variable redeclaration in same scope");
    }

    @Test
    void testVariableShadowingAllowed() {
        String source = """
            int x = 100
            
            fun testShadow(): int {
                int x = 50
                return x
            }
            
            int result = testShadow()
            write(1, "Inner: ", result, "\\n")
            write(1, "Outer: ", x, "\\n")
            """;

        Main.executeProgram(source);
        
        String output = outContent.toString();
        assertTrue(output.contains("Inner: 50"), "Function should use shadowed variable");
        assertTrue(output.contains("Outer: 100"), "Outer variable should remain unchanged");
    }

    @Test
    void testUndefinedVariableAccess() {
        String source = """
            int x = 10
            write(1, undefinedVar, "\\n")
            """;

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            Main.executeProgram(source);
        });
        
        assertTrue(exception.getMessage().contains("Undefined variable: undefinedVar"), 
                   "Should throw error when accessing undefined variable");
    }

    @Test
    void testTypeMismatchInDeclaration() {
        String source = """
            int x = "string value"
            """;

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            Main.executeProgram(source);
        });
        
        assertTrue(exception.getMessage().contains("Declaring value with type int but provided STRING"), 
                   "Should throw error when declaring variable with wrong type");
    }

    @Test
    void testTypeMismatchInAssignment() {
        String source = """
            int x = 10
            x = "string value"
            """;

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            Main.executeProgram(source);
        });
        
        assertTrue(exception.getMessage().contains("Variable assignment has mismatched values"), 
                   "Should throw error when assigning wrong type to variable");
    }

    @Test
    void testAssignmentToUndefinedVariable() {
        String source = """
            undefinedVar = 42
            """;

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            Main.executeProgram(source);
        });
        
        assertTrue(exception.getMessage().contains("Undefined variable: undefinedVar"), 
                   "Should throw error when assigning to undefined variable");
    }

    @Test
    void testFunctionWrongArgumentCount() {
        String source = """
            fun add(a: int, b: int): int {
                return a + b
            }
            
            int result = add(5)
            """;

        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            Main.executeProgram(source);
        });
        
        assertTrue(exception.getMessage().contains("expects") && 
                   exception.getMessage().contains("arguments"), 
                   "Should throw error when calling function with wrong number of arguments");
    }

    @Test
    void testNestedScopesWithWhileAndIf() {
        String source = """
            int counter = 0
            int sum = 0
            
            while counter < 3 {
                int loopValue = counter * 10
                
                if loopValue > 5 {
                    int ifValue = loopValue + 5
                    sum = sum + ifValue
                }
                
                counter++
            }
            
            write(1, "Sum: ", sum, "\\n")
            """;

        Main.executeProgram(source);
        
        String output = outContent.toString();
        // counter=0: loopValue=0, not > 5, sum stays 0
        // counter=1: loopValue=10 > 5, ifValue=15, sum = 0+15 = 15
        // counter=2: loopValue=20 > 5, ifValue=25, sum = 15+25 = 40
        assertTrue(output.contains("Sum: 40"), "Nested scopes should work correctly: 0 + 15 + 25 = 40");
    }

    @Test
    void testWhileLoopVariableRedeclarationEachIteration() {
        String source = """
            int i = 0
            int total = 0
            
            while i < 3 {
                int squared = i * i
                total = total + squared
                i++
            }
            
            write(1, "Total: ", total, "\\n")
            """;

        Main.executeProgram(source);
        
        String output = outContent.toString();
        assertTrue(output.contains("Total: 5"), "Should calculate sum of squares: 0 + 1 + 4 = 5");
    }
}
