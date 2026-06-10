package edu.ktu.p175b124.interpreter;

import edu.ktu.purus.syntax.PurusParser;

import java.util.List;

public class FunctionDefinition {
    private final String name;
    private final List<String> parameterNames;
    private final List<String> parameterTypes;
    private final List<Boolean> parameterTainted;
    private final String returnType;
    private final boolean returnTainted;
    private final PurusParser.BlockContext body;
    
    public FunctionDefinition(String name, List<String> parameterNames, 
                              List<String> parameterTypes, List<Boolean> parameterTainted,
                              String returnType, boolean returnTainted,
                              PurusParser.BlockContext body) {
        this.name = name;
        this.parameterNames = parameterNames;
        this.parameterTypes = parameterTypes;
        this.parameterTainted = parameterTainted;
        this.returnType = returnType;
        this.returnTainted = returnTainted;
        this.body = body;
    }
    
    public String getName() {
        return name;
    }
    
    public List<String> getParameterNames() {
        return parameterNames;
    }
    
    public List<String> getParameterTypes() {
        return parameterTypes;
    }
    
    public String getReturnType() {
        return returnType;
    }
    
    public List<Boolean> getParameterTainted() {
        return parameterTainted;
    }
    
    public boolean isReturnTainted() {
        return returnTainted;
    }
    
    public PurusParser.BlockContext getBody() {
        return body;
    }
    
    public int getParameterCount() {
        return parameterNames.size();
    }
}
