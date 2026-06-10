package edu.ktu.p175b124.interpreter;

public class ReturnException extends RuntimeException {
    private final PurusValue returnValue;
    
    public ReturnException(PurusValue returnValue) {
        this.returnValue = returnValue;
    }
    
    public PurusValue getReturnValue() {
        return returnValue;
    }
}
