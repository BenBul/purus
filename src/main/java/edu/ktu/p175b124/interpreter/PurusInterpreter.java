package edu.ktu.p175b124.interpreter;

import edu.ktu.purus.syntax.PurusBaseVisitor;
import edu.ktu.purus.syntax.PurusParser;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PurusInterpreter extends PurusBaseVisitor<PurusValue> {
    
    private Environment environment;
    private final Map<Integer, FileDescriptor> fileDescriptors;
    private int nextFileDescriptor;
    private final BufferedReader stdinReader;
    private final Map<String, FunctionDefinition> functions;
    
    // Inner class to manage file descriptors
    private static class FileDescriptor {
        final String filename;
        final RandomAccessFile file;
        final BufferedReader reader;  // For readLine() operations
        
        FileDescriptor(String filename, RandomAccessFile file) {
            this.filename = filename;
            this.file = file;
            try {
                this.reader = new BufferedReader(
                    new InputStreamReader(new FileInputStream(file.getFD()), StandardCharsets.UTF_8)
                );
            } catch (IOException e) {
                throw new RuntimeException("Failed to create reader for file: " + e.getMessage());
            }
        }
    }
    
    public PurusInterpreter() {
        this.environment = new Environment();
        this.fileDescriptors = new HashMap<>();
        this.nextFileDescriptor = 2; // 0=stdin, 1=stdout, start at 2
        this.stdinReader = new BufferedReader(new InputStreamReader(System.in));
        this.functions = new HashMap<>();
    }
    
    // Close all open files when interpreter is done
    public void cleanup() {
        for (FileDescriptor fd : fileDescriptors.values()) {
            try {
                fd.file.close();
            } catch (IOException e) {
                // Ignore errors during cleanup
            }
        }
        fileDescriptors.clear();
    }

    @Override
    public PurusValue visitProgram(PurusParser.ProgramContext ctx) {
        try {
            for (PurusParser.StatementContext stmt : ctx.statement()) {
                visit(stmt);
            }
        } catch (ReturnException e) {
            // Return outside of function
            return PurusValue.voidValue();
        }
        return PurusValue.voidValue();
    }

    @Override
    public PurusValue visitStatement(PurusParser.StatementContext ctx) {
        return visitChildren(ctx);
    }
    
    @Override
    public PurusValue visitVarDeclaration(PurusParser.VarDeclarationContext ctx) {
        String varName = ctx.ID().getText();
        PurusValue value = visit(ctx.expression());

        // TODO: ugly hack
        String valueType = ctx.dataType().getText();
        if ((valueType.equals("int") && value.getType() != PurusValue.Type.INTEGER) | (valueType.equals("string") && value.getType() != PurusValue.Type.STRING)) {
            throw new RuntimeException("Declaring value with type " + valueType + " but provided " + value.getType());
        }

        if (environment.hasVariableInCurrentScope(varName)) {
            throw new RuntimeException("Variable redeclaration is not allowed: " + varName);
        }

        environment.defineVariable(varName, value);
        return PurusValue.voidValue();
    }
    
    @Override
    public PurusValue visitVarAssignment(PurusParser.VarAssignmentContext ctx) {
        String varName = ctx.ID().getText();
        PurusValue value = visit(ctx.expression());

        var storedVar = environment.getVariable(varName);
        if (!storedVar.getType().equals(value.getType())) {
            throw new RuntimeException("Variable assignment has mismatched values: " + storedVar.getType() + " and " + value.getType());
        }
        
        environment.assignVariable(varName, value);
        return PurusValue.voidValue();
    }
    
    @Override
    public PurusValue visitExpression(PurusParser.ExpressionContext ctx) {
        if (ctx.multDivExpression().size() == 1) {
            return visit(ctx.multDivExpression(0));
        }

        PurusValue result = visit(ctx.multDivExpression(0));
        
        for (int i = 1; i < ctx.multDivExpression().size(); i++) {
            String operator = ctx.getChild(2 * i - 1).getText();
            PurusValue right = visit(ctx.multDivExpression(i));
            
            if (operator.equals("+")) {
                result = result.add(right);
            } else if (operator.equals("-")) {
                result = result.subtract(right);
            }
        }
        
        return result;
    }
    
    @Override
    public PurusValue visitMultDivExpression(PurusParser.MultDivExpressionContext ctx) {
        if (ctx.powExpression().size() == 1) {
            return visit(ctx.powExpression(0));
        }

        PurusValue result = visit(ctx.powExpression(0));
        
        for (int i = 1; i < ctx.powExpression().size(); i++) {
            String operator = ctx.getChild(2 * i - 1).getText();
            PurusValue right = visit(ctx.powExpression(i));
            
            if (operator.equals("*")) {
                result = result.multiply(right);
            } else if (operator.equals("/")) {
                result = result.divide(right);
            }
        }
        
        return result;
    }
    
    @Override
    public PurusValue visitPowExpression(PurusParser.PowExpressionContext ctx) {
        if (ctx.unaryExpression().size() == 1) {
            return visit(ctx.unaryExpression(0));
        }

        List<PurusValue> values = new ArrayList<>();
        for (PurusParser.UnaryExpressionContext unary : ctx.unaryExpression()) {
            values.add(visit(unary));
        }

        PurusValue result = values.get(values.size() - 1);
        for (int i = values.size() - 2; i >= 0; i--) {
            result = values.get(i).power(result);
        }
        
        return result;
    }
    
    @Override
    public PurusValue visitUnaryExpression(PurusParser.UnaryExpressionContext ctx) {
        if (ctx.unaryExpression() != null) {
            String operator = ctx.getChild(0).getText();
            PurusValue operand = visit(ctx.unaryExpression());
            
            if (operator.equals("-")) {
                if (operand.isInteger()) {
                    return new PurusValue(-operand.asInteger());
                } else {
                    throw new RuntimeException("Cannot negate non-integer value");
                }
            } else if (operator.equals("+")) {
                return operand;
            }
        }
        
        if (ctx.ID() != null) {
            // Variable reference
            String varName = ctx.ID().getText();
            return environment.getVariable(varName);
        } else if (ctx.INT_V() != null) {
            // Integer literal
            int value = Integer.parseInt(ctx.INT_V().getText());
            return new PurusValue(value);
        } else if (ctx.STRING_V() != null) {
            // String literal (remove quotes)
            String text = ctx.STRING_V().getText();
            String value = text.substring(1, text.length() - 1);
            // Handle escape sequences
            value = value.replace("\\n", "\n")
                        .replace("\\t", "\t")
                        .replace("\\r", "\r")
                        .replace("\\\"", "\"")
                        .replace("\\\\", "\\");
            return new PurusValue(value);
        } else if (ctx.functionCall() != null) {
            return visit(ctx.functionCall());
        } else if (ctx.expression() != null) {
            // Parenthesized expression
            return visit(ctx.expression());
        } else if (ctx.castExpression() != null) {
            return visit(ctx.castExpression());
        } else if (ctx.postfixExpression() != null) {
            return visit(ctx.postfixExpression());
        }
        
        throw new RuntimeException("Unknown unary expression type");
    }
    
    @Override
    public PurusValue visitCastExpression(PurusParser.CastExpressionContext ctx) {
        String targetType = ctx.dataType().getText();
        PurusValue value = visit(ctx.expression());
        
        switch (targetType) {
            case "int":
                return value.toInteger();
            case "string":
                return value.toStringValue();
            default:
                throw new RuntimeException("Unknown type for casting: " + targetType);
        }
    }
    
    @Override
    public PurusValue visitPostfixExpression(PurusParser.PostfixExpressionContext ctx) {
        String varName = ctx.ID().getText();
        PurusValue currentValue = environment.getVariable(varName);
        PurusValue returnValue = currentValue; // Return the value before increment/decrement
        
        if (ctx.INC() != null) {
            environment.assignVariable(varName, currentValue.increment());
        } else if (ctx.DEC() != null) {
            environment.assignVariable(varName, currentValue.decrement());
        }
        
        return returnValue;
    }
    
    @Override
    public PurusValue visitFunctionCall(PurusParser.FunctionCallContext ctx) {
        if (ctx.openFunction() != null) {
            return visitOpenFunction(ctx.openFunction());
        } else if (ctx.writeFunction() != null) {
            return visitWriteFunction(ctx.writeFunction());
        } else if (ctx.closeFunction() != null) {
            return visitCloseFunction(ctx.closeFunction());
        } else if (ctx.readFunction() != null) {
            return visitReadFunction(ctx.readFunction());
        } else if (ctx.readLineFunction() != null) {
            return visitReadLineFunction(ctx.readLineFunction());
        } else if (ctx.exitFunction() != null) {
            return visitExitFunction(ctx.exitFunction());
        } else if (ctx.untaintFunction() != null) {
            return visitUntaintFunction(ctx.untaintFunction());
        } else {
            String funcName = ctx.ID().getText();
            return callUserDefinedFunction(funcName, ctx.argumentList());
        }
    }

    public PurusValue visitOpenFunction(PurusParser.OpenFunctionContext ctx) {
        List<PurusValue> args = evaluateArgumentList(ctx.argumentList());
        if (args.isEmpty()) {
            // stdout descriptor
            return new PurusValue(1);
        }
        
        // Open a file
        if (args.size() != 1) {
            throw new RuntimeException("open() requires 0 or 1 argument: open() or open(filename)");
        }
        
        PurusValue filenameArg = args.get(0);
        
        if (filenameArg.isTainted()) {
            throw new RuntimeException("open() does not accept tainted values");
        }
        
        if (!filenameArg.isString()) {
            throw new RuntimeException("Filename argument to open() must be a string");
        }
        
        String filename = filenameArg.asString();
        try {
            File file = new File(filename);
            RandomAccessFile raf = new RandomAccessFile(file, "rw");
            
            int fd = nextFileDescriptor++;
            fileDescriptors.put(fd, new FileDescriptor(filename, raf));
            
            return new PurusValue(fd);
        } catch (FileNotFoundException e) {
            throw new RuntimeException("Failed to open file '" + filename + "': " + e.getMessage());
        }
    }

    public PurusValue visitWriteFunction(PurusParser.WriteFunctionContext ctx) {
        List<PurusValue> args = evaluateArgumentList(ctx.argumentList());
        if (args.size() < 2) {
            throw new RuntimeException("write() requires at least 2 arguments: (fd, data, ...)");
        }

        PurusValue handleVal = args.get(0);
        
        if (handleVal.isTainted()) {
            throw new RuntimeException("write() does not accept tainted file descriptor");
        }

        if (!handleVal.isInteger()) {
            throw new RuntimeException("First argument to write() must be an integer file descriptor");
        }

        int handle = handleVal.asInteger();

        StringBuilder output = new StringBuilder();
        for (int i = 1; i < args.size(); i++) {
            PurusValue arg = args.get(i);
            
            if (arg.isTainted()) {
                throw new RuntimeException("write() does not accept tainted data");
            }
            
            if (arg.isString()) {
                output.append(arg.asString());
            } else if (arg.isInteger()) {
                output.append(arg.asInteger());
            } else {
                output.append(arg);
            }
        }

        if (handle == 1) {
            System.out.print(output);
            System.out.flush();
            return PurusValue.voidValue();
        }

        // Write to file
        FileDescriptor fd = fileDescriptors.get(handle);
        if (fd == null) {
            throw new RuntimeException("Invalid file descriptor: " + handle);
        }
        
        try {
            byte[] bytes = output.toString().getBytes(StandardCharsets.UTF_8);
            fd.file.write(bytes);
            return PurusValue.voidValue();
        } catch (IOException e) {
            throw new RuntimeException("Failed to write to file '" + fd.filename + "': " + e.getMessage());
        }
    }
    
    public PurusValue visitReadFunction(PurusParser.ReadFunctionContext ctx) {
        List<PurusValue> args = evaluateArgumentList(ctx.argumentList());
        if (args.size() != 2) {
            throw new RuntimeException("read() requires exactly 2 arguments: (fd, numBytes)");
        }
        
        PurusValue handleVal = args.get(0);
        PurusValue numBytesVal = args.get(1);
        
        if (handleVal.isTainted()) {
            throw new RuntimeException("read() does not accept tainted file descriptor");
        }
        if (numBytesVal.isTainted()) {
            throw new RuntimeException("read() does not accept tainted numBytes");
        }
        
        if (!handleVal.isInteger()) {
            throw new RuntimeException("First argument to read() must be an integer file descriptor");
        }
        if (!numBytesVal.isInteger()) {
            throw new RuntimeException("Second argument to read() must be an integer (number of bytes)");
        }
        
        int handle = handleVal.asInteger();
        int numBytes = numBytesVal.asInteger();
        
        if (numBytes < 0) {
            throw new RuntimeException("Number of bytes to read must be non-negative");
        }
        
        // Handle stdin (fd=0) - read from console
        if (handle == 0) {
            try {
                StringBuilder result = new StringBuilder();
                for (int i = 0; i < numBytes; i++) {
                    int ch = System.in.read();
                    if (ch == -1) {
                        break; // End of input
                    }
                    result.append((char) ch);
                }
                return new PurusValue(result.toString());
            } catch (IOException e) {
                throw new RuntimeException("Failed to read from stdin: " + e.getMessage());
            }
        }
        
        // Read from file
        FileDescriptor fd = fileDescriptors.get(handle);
        if (fd == null) {
            throw new RuntimeException("Invalid file descriptor: " + handle);
        }
        
        try {
            byte[] buffer = new byte[numBytes];
            int bytesRead = fd.file.read(buffer);
            
            if (bytesRead == -1) {
                // End of file
                return new PurusValue("");
            }
            
            // Convert only the bytes that were actually read
            String result = new String(buffer, 0, bytesRead, StandardCharsets.UTF_8);
            return new PurusValue(result);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read from file '" + fd.filename + "': " + e.getMessage());
        }
    }
    
    public PurusValue visitReadLineFunction(PurusParser.ReadLineFunctionContext ctx) {
        List<PurusValue> args = evaluateArgumentList(ctx.argumentList());
        int handle;

        if (args.isEmpty()) {
            // Default to stdin if no arguments provided
            handle = 0;
        } else if (args.size() == 1) {
            PurusValue handleVal = args.get(0);
            
            if (handleVal.isTainted()) {
                throw new RuntimeException("readLine() does not accept tainted file descriptor");
            }
            
            if (!handleVal.isInteger()) {
                throw new RuntimeException("Argument to readLine() must be an integer file descriptor");
            }
            handle = handleVal.asInteger();
        } else {
            throw new RuntimeException("readLine() accepts 0 or 1 arguments");
        }

        // Handle stdin (fd=0) - returns TAINTED values
        if (handle == 0) {
            try {
                String line = stdinReader.readLine();
                if (line == null) {
                    // End of input
                    return new PurusValue("", true);
                }
                return new PurusValue(line, true);
            } catch (IOException e) {
                throw new RuntimeException("Failed to read line from stdin: " + e.getMessage());
            }
        }
        
        // Handle file descriptors
        FileDescriptor fd = fileDescriptors.get(handle);
        if (fd == null) {
            throw new RuntimeException("Invalid file descriptor: " + handle);
        }
        
        try {
            // Create a BufferedReader for the file if reading lines
            BufferedReader fileReader = new BufferedReader(
                new InputStreamReader(new FileInputStream(fd.file.getFD()), StandardCharsets.UTF_8)
            );
            String line = fileReader.readLine();
            
            if (line == null) {
                // End of file
                return new PurusValue("", true);
            }
            
            return new PurusValue(line, true);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read line from file '" + fd.filename + "': " + e.getMessage());
        }
    }
    
    public PurusValue visitUntaintFunction(PurusParser.UntaintFunctionContext ctx) {
        List<PurusValue> args = evaluateArgumentList(ctx.argumentList());
        if (args.size() != 1) {
            throw new RuntimeException("untaint() requires exactly 1 argument");
        }
        return args.get(0).untaint();
    }
    
    public PurusValue visitExitFunction(PurusParser.ExitFunctionContext ctx) {
        List<PurusValue> args = evaluateArgumentList(ctx.argumentList());
        
        if (!args.isEmpty()) {
            throw new RuntimeException("exit() takes no arguments");
        }
        
        System.exit(0);
        return PurusValue.voidValue();
    }

    public PurusValue visitCloseFunction(PurusParser.CloseFunctionContext ctx) {
        List<PurusValue> args = evaluateArgumentList(ctx.argumentList());
        if (args.size() != 1) {
            throw new RuntimeException("close() requires exactly 1 argument: (fd)");
        }
        
        PurusValue handleVal = args.get(0);
        
        if (handleVal.isTainted()) {
            throw new RuntimeException("close() does not accept tainted file descriptor");
        }
        
        if (!handleVal.isInteger()) {
            throw new RuntimeException("Argument to close() must be an integer file descriptor");
        }
        
        int handle = handleVal.asInteger();
        
        if (handle == 0 || handle == 1) {
            // Don't close stdin/stdout
            return PurusValue.voidValue();
        }
        
        FileDescriptor fd = fileDescriptors.remove(handle);
        if (fd == null) {
            throw new RuntimeException("Invalid file descriptor: " + handle);
        }
        
        try {
            fd.file.close();
            return PurusValue.voidValue();
        } catch (IOException e) {
            throw new RuntimeException("Failed to close file '" + fd.filename + "': " + e.getMessage());
        }
    }
    
    @Override
    public PurusValue visitIfStatement(PurusParser.IfStatementContext ctx) {
        // Evaluate every condition in order until one matches
        var conditions = ctx.condition();
        for (int index = 0; index < conditions.size(); index++) {
            var condition = ctx.condition(index);
            var isConditionFulfilled = visitCondition(condition).asBoolean();
            if (isConditionFulfilled) {
                // Create new scope for the if block
                environment = new Environment(environment);
                try {
                    return visitBlock(ctx.block(index));
                } finally {
                    environment = environment.getParent();
                }
            }
        }

        // If no conditions matched, make sure there's a trailing block (in case of ELSE)
        if (ctx.block().size() == conditions.size() + 1) {
            // Create new scope for the else block
            environment = new Environment(environment);
            try {
                return visitBlock(ctx.block(ctx.block().size() - 1));
            } finally {
                environment = environment.getParent();
            }
        }

        // There's no ELSE and IF was not hit
        return null;
    }
    
    @Override
    public PurusValue visitWhileStatement(PurusParser.WhileStatementContext ctx) {
        PurusParser.ConditionContext conditionContext = ctx.condition();
        PurusParser.BlockContext blockContext = ctx.block();

        PurusValue conditionResult = visitCondition(conditionContext);
        while (conditionResult.asBoolean()) {
            // Create a new scope for each iteration
            environment = new Environment(environment);
            try {
                visitBlock(blockContext);
            } finally {
                // Restore parent scope after iteration
                environment = environment.getParent();
            }
            conditionResult = visitCondition(conditionContext);
        }
        return null;
    }

    @Override
    public PurusValue visitCondition(PurusParser.ConditionContext ctx) {
        // IF NO OR OPERATORS
        if (ctx.OR_OP().isEmpty()) {
            // This is either a single condition or a chain of ANDs
            // whose logic is handled in visitLogical_and.
            return visitLogical_and(ctx.logical_and(0));
        }

        // IF WE HAVE OR CHAIN
        // Start with the result of the first logical_and term.
        PurusValue result = visitLogical_and(ctx.logical_and(0));
        for (int i = 0; i < ctx.OR_OP().size(); i++) {
            // If the result is already true, no need to check the rest
            if (result.asBoolean()) {
                return result;
            }

            // Get the value of the next term
            PurusValue nextTerm = visitLogical_and(ctx.logical_and(i + 1));

            // Perform the OR operation
            // If it matches, we can return
            // Otherwise, it's false so far
            if (result.asBoolean() || nextTerm.asBoolean()) {
                return new PurusValue(true);
            } else {
                result = new PurusValue(false);
            }
        }
        return result;
    }

    @Override
    public PurusValue visitLogical_and(PurusParser.Logical_andContext ctx) {
        // IF NO AND OPERATORS, check a single boolean unit
        if (ctx.AND_OP().isEmpty()) {
            return visitBoolean_unit(ctx.boolean_unit(0));
        }

        // IF WE HAVE AND CHAIN
        PurusValue result = visitBoolean_unit(ctx.boolean_unit(0));
        for (int i = 0; i < ctx.AND_OP().size(); i++) {
            // If the result is already false, stop here
            if (!result.asBoolean()) {
                return new PurusValue(false);
            }

            // Get the value of the next term
            PurusValue nextTerm = visitBoolean_unit(ctx.boolean_unit(i + 1));

            // Perform the AND operation
            if (result.asBoolean() && nextTerm.asBoolean()) {
                result = new PurusValue(true);
            } else {
                return new PurusValue(false);
            }
        }
        return result;
    }

    @Override
    public PurusValue visitBoolean_unit(PurusParser.Boolean_unitContext ctx) {
        // Check for a Relation (e.g., a > b)
        if (ctx.relation() != null) {
            return visitRelation(ctx.relation());
        }

        // Check for a Parenthesized Condition (e.g., (a > b && c < d))
        if (ctx.condition() != null) {
            return visitCondition(ctx.condition());
        }

        // Check for a Standalone Expression (e.g., if(10) or if(myVar))
        if (ctx.expression() != null) {
            return visitExpression(ctx.expression());
        }

        throw new IllegalStateException("Invalid boolean unit structure encountered.");
    }

    @Override
    public PurusValue visitRelation(PurusParser.RelationContext ctx) {
        // Get the values of the left and right expressions
        PurusValue left = visitExpression(ctx.expression(0));
        PurusValue right = visitExpression(ctx.expression(1));

        // Get the text of the relational operator
        String operator = ctx.RELOP(0).getText();

        // Perform the comparison based on the operator
        var comparisonResult = switch (operator) {
            case "==" -> left.equalTo(right);
            case "!=" -> left.notEqualTo(right);
            case ">" -> left.greaterThan(right);
            case "<" -> left.lessThan(right);
            case ">=" -> left.greaterThanOrEqual(right);
            case "<=" -> left.lessThanOrEqual(right);
            default -> throw new UnsupportedOperationException("Unknown relational operator: " + operator);
        };
        return new PurusValue(comparisonResult);
    }

    @Override
    public PurusValue visitBlock(PurusParser.BlockContext ctx) {
        for (var stmt : ctx.statement()) {
            visit(stmt);
        }
        return null;
    }

    @Override
    public PurusValue visitFunctionDefinition(PurusParser.FunctionDefinitionContext ctx) {
        String functionName = ctx.ID().getText();
        
        List<String> parameterNames = new ArrayList<>();
        List<String> parameterTypes = new ArrayList<>();
        List<Boolean> parameterTainted = new ArrayList<>();
        
        if (ctx.parameterList() != null) {
            for (PurusParser.ParameterContext param : ctx.parameterList().parameter()) {
                parameterNames.add(param.ID().getText());
                String paramTypeText = param.functionDataType().getText();
                boolean isTainted = paramTypeText.startsWith("@");
                String baseType = isTainted ? paramTypeText.substring(1) : paramTypeText;
                parameterTypes.add(baseType);
                parameterTainted.add(isTainted);
            }
        }
        
        String returnTypeText = ctx.functionDataType().getText();
        boolean returnTainted = returnTypeText.startsWith("@");
        String returnType = returnTainted ? returnTypeText.substring(1) : returnTypeText;
        
        FunctionDefinition function = new FunctionDefinition(
            functionName,
            parameterNames,
            parameterTypes,
            parameterTainted,
            returnType,
            returnTainted,
            ctx.block()
        );
        
        functions.put(functionName, function);
        
        return PurusValue.voidValue();
    }
    
    @Override
    public PurusValue visitReturnStatement(PurusParser.ReturnStatementContext ctx) {
        PurusValue returnValue;
        if (ctx.expression() != null) {
            returnValue = visit(ctx.expression());
        } else {
            returnValue = PurusValue.voidValue();
        }
        throw new ReturnException(returnValue);
    }
    
    private PurusValue callUserDefinedFunction(String functionName, PurusParser.ArgumentListContext argListCtx) {
        FunctionDefinition function = functions.get(functionName);
        if (function == null) {
            throw new RuntimeException("Undefined function: " + functionName);
        }
        
        List<PurusValue> args = evaluateArgumentList(argListCtx);
        
        if (args.size() != function.getParameterCount()) {
            throw new RuntimeException("Function " + functionName + " expects " 
                + function.getParameterCount() + " arguments but got " + args.size());
        }
        
        for (int i = 0; i < args.size(); i++) {
            boolean paramAcceptsTainted = function.getParameterTainted().get(i);
            boolean argIsTainted = args.get(i).isTainted();
            
            if (!paramAcceptsTainted && argIsTainted) {
                throw new RuntimeException("Function " + functionName + " parameter '" 
                    + function.getParameterNames().get(i) + "' does not accept tainted values");
            }
        }
        
        Environment previousEnv = this.environment;
        this.environment = new Environment(previousEnv);
        
        try {
            for (int i = 0; i < args.size(); i++) {
                environment.defineVariable(function.getParameterNames().get(i), args.get(i));
            }
            
            try {
                visitBlock(function.getBody());
                
                if (function.getReturnType().equals("void")) {
                    return PurusValue.voidValue();
                } else {
                    throw new RuntimeException("Function " + functionName + " must return a value");
                }
            } catch (ReturnException e) {
                PurusValue returnValue = e.getReturnValue();
                
                if (function.isReturnTainted() && !returnValue.isVoid()) {
                    if (returnValue.isInteger()) {
                        returnValue = new PurusValue(returnValue.asInteger(), true);
                    } else if (returnValue.isString()) {
                        returnValue = new PurusValue(returnValue.asString(), true);
                    }
                } else {
                    if (returnValue.isTainted()) throw new RuntimeException("Function " + functionName + " is required to return untainted value");
                }
                
                return returnValue;
            }
        } finally {
            this.environment = previousEnv;
        }
    }

    private List<PurusValue> evaluateArgumentList(PurusParser.ArgumentListContext ctx) {
        List<PurusValue> args = new ArrayList<>();
        if (ctx == null) return args;
        for (PurusParser.ExpressionContext ectx : ctx.expression()) {
            args.add(visit(ectx));
        }
        return args;
    }
}
