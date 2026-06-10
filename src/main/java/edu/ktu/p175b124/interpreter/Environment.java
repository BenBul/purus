package edu.ktu.p175b124.interpreter;

import java.util.HashMap;
import java.util.Map;

public class Environment {
    
    private final Map<String, PurusValue> variables;
    private final Environment parent;
    
    public Environment() {
        this.variables = new HashMap<>();
        this.parent = null;
    }
    
    public Environment(Environment parent) {
        this.variables = new HashMap<>();
        this.parent = parent;
    }
    
    public Environment getParent() {
        return parent;
    }
    
    public void defineVariable(String name, PurusValue value) {
        variables.put(name, value);
    }
    
    public void assignVariable(String name, PurusValue value) {
        if (variables.containsKey(name)) {
            variables.put(name, value);
        } else if (parent != null && parent.hasVariable(name)) {
            parent.assignVariable(name, value);
        } else {
            throw new RuntimeException("Undefined variable: " + name);
        }
    }
    
    public PurusValue getVariable(String name) {
        if (variables.containsKey(name)) {
            return variables.get(name);
        } else if (parent != null) {
            return parent.getVariable(name);
        } else {
            throw new RuntimeException("Undefined variable: " + name);
        }
    }
    
    public boolean hasVariable(String name) {
        return variables.containsKey(name) || (parent != null && parent.hasVariable(name));
    }
    
    public boolean hasVariableInCurrentScope(String name) {
        return variables.containsKey(name);
    }
}
