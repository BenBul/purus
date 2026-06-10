package edu.ktu.p175b124;

import edu.ktu.purus.syntax.PurusLexer;
import edu.ktu.purus.syntax.PurusParser;
import edu.ktu.p175b124.interpreter.PurusInterpreter;
import org.antlr.v4.runtime.CharStream;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.tree.ParseTree;

import java.io.IOException;
import java.nio.file.Paths;

public class Main {
    public static void main(String[] args) {
        try {
            if (args.length < 1) {
                System.out.println("Usage: java -jar purus.jar <source.pur>");
                System.exit(1);
            }

            String filePath = args[0];

            CharStream input = CharStreams.fromPath(Paths.get(filePath));

            PurusLexer lexer = new PurusLexer(input);
            CommonTokenStream tokens = new CommonTokenStream(lexer);

            PurusParser parser = new PurusParser(tokens);
            ParseTree tree = parser.program();

            if (parser.getNumberOfSyntaxErrors() > 0) {
                System.err.println("\nParsing failed with " + parser.getNumberOfSyntaxErrors() + " errors");
                System.exit(1);
            }

            PurusInterpreter interpreter = new PurusInterpreter();
            try {
                interpreter.visit(tree);
            } finally {
                interpreter.cleanup();
            }
        } catch (IOException e) {
            System.err.println("Error reading file: " + e.getMessage());
            System.exit(1);
        } catch (StackOverflowError e) {
            System.err.println("\nStack overflow error: Maximum recursion depth exceeded.");
            System.exit(1);
        } catch (RuntimeException e) {
            System.err.println("\nRuntime error: " + e.getMessage());
            System.exit(1);
        }
    }
    
    // Helper method for testing
    public static void executeProgram(String programText) {
        CharStream input = CharStreams.fromString(programText);
        
        PurusLexer lexer = new PurusLexer(input);
        CommonTokenStream tokens = new CommonTokenStream(lexer);
        
        PurusParser parser = new PurusParser(tokens);
        ParseTree tree = parser.program();
        
        if (parser.getNumberOfSyntaxErrors() > 0) {
            throw new RuntimeException("Parsing failed with " + parser.getNumberOfSyntaxErrors() + " errors");
        }
        
        PurusInterpreter interpreter = new PurusInterpreter();
        try {
            interpreter.visit(tree);
        } catch (StackOverflowError e) {
            throw new RuntimeException("Stack overflow error: Maximum recursion depth exceeded.");
        } finally {
            interpreter.cleanup();
        }
    }
}