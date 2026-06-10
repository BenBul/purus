package edu.ktu.p175b124.interpreter;

public class PurusValue {
    
    public enum Type {
        INTEGER,
        STRING,
        VOID,
    }
    
    private final Type type;
    private final Object value;
    private final boolean tainted;

    public PurusValue(int value) {
        this.type = Type.INTEGER;
        this.value = value;
        this.tainted = false;
    }
    
    public PurusValue(int value, boolean tainted) {
        this.type = Type.INTEGER;
        this.value = value;
        this.tainted = tainted;
    }
    
    public PurusValue(String value) {
        this.type = Type.STRING;
        this.value = value;
        this.tainted = false;
    }
    
    public PurusValue(String value, boolean tainted) {
        this.type = Type.STRING;
        this.value = value;
        this.tainted = tainted;
    }
    
    private PurusValue(Type type, Object value, boolean tainted) {
        this.type = type;
        this.value = value;
        this.tainted = tainted;
    }

    public PurusValue(boolean bool) {
        this.type = Type.INTEGER;
        if (bool) {
            this.value = 1;
        } else {
            this.value = 0;
        }
        this.tainted = false;
    }

    public static PurusValue voidValue() {
        return new PurusValue(Type.VOID, null, false);
    }

    public Type getType() {
        return type;
    }
    
    public boolean isTainted() {
        return tainted;
    }

    public boolean asBoolean() {
        if (type != Type.INTEGER) {
            throw new RuntimeException("Value is not an integer: " + type);
        }
        return ((int) value) == 1;
    }

    public int asInteger() {
        if (type != Type.INTEGER) {
            throw new RuntimeException("Value is not an integer: " + type);
        }
        return (int) value;
    }
    
    public String asString() {
        if (type != Type.STRING) {
            throw new RuntimeException("Value is not a string: " + type);
        }
        return (String) value;
    }

    public boolean isInteger() {
        return type == Type.INTEGER;
    }
    
    public boolean isString() {
        return type == Type.STRING;
    }
    
    public boolean isVoid() {
        return type == Type.VOID;
    }

    public PurusValue add(PurusValue other) {
        if (this.isInteger() && other.isInteger()) {
            return new PurusValue(this.asInteger() + other.asInteger(), 
                                this.tainted || other.tainted);
        } else if (this.isString() || other.isString()) {
            // String concatenation
            String result = this + other.toString();
            return new PurusValue(result, this.tainted || other.tainted);
        }
        throw new RuntimeException("Cannot add " + this.type + " and " + other.type);
    }
    
    public PurusValue subtract(PurusValue other) {
        if (this.isInteger() && other.isInteger()) {
            return new PurusValue(this.asInteger() - other.asInteger(),
                                this.tainted || other.tainted);
        }
        throw new RuntimeException("Cannot subtract " + other.type + " from " + this.type);
    }
    
    public PurusValue multiply(PurusValue other) {
        if (this.isInteger() && other.isInteger()) {
            return new PurusValue(this.asInteger() * other.asInteger(),
                                this.tainted || other.tainted);
        }
        throw new RuntimeException("Cannot multiply " + this.type + " and " + other.type);
    }
    
    public PurusValue divide(PurusValue other) {
        if (this.isInteger() && other.isInteger()) {
            int divisor = other.asInteger();
            if (divisor == 0) {
                throw new RuntimeException("Division by zero");
            }
            return new PurusValue(this.asInteger() / divisor,
                                this.tainted || other.tainted);
        }
        throw new RuntimeException("Cannot divide " + this.type + " by " + other.type);
    }
    
    public PurusValue power(PurusValue other) {
        if (this.isInteger() && other.isInteger()) {
            int result = (int) Math.pow(this.asInteger(), other.asInteger());
            return new PurusValue(result, this.tainted || other.tainted);
        }
        throw new RuntimeException("Cannot raise " + this.type + " to power of " + other.type);
    }

    public PurusValue increment() {
        if (this.isInteger()) {
            return new PurusValue(this.asInteger() + 1, this.tainted);
        }
        throw new RuntimeException("Cannot increment " + this.type);
    }
    
    public PurusValue decrement() {
        if (this.isInteger()) {
            return new PurusValue(this.asInteger() - 1, this.tainted);
        }
        throw new RuntimeException("Cannot decrement " + this.type);
    }

    public PurusValue toInteger() {
        if (this.isInteger()) {
            return this;
        } else if (this.isString()) {
            try {
                return new PurusValue(Integer.parseInt(this.asString()), this.tainted);
            } catch (NumberFormatException e) {
                throw new RuntimeException("Cannot convert string '" + this.asString() + "' to integer");
            }
        }
        throw new RuntimeException("Cannot convert " + this.type + " to integer");
    }
    
    public PurusValue toStringValue() {
        if (this.isString()) {
            return this;
        } else if (this.isInteger()) {
            return new PurusValue(String.valueOf(this.asInteger()), this.tainted);
        }
        throw new RuntimeException("Cannot convert " + this.type + " to string");
    }

    public PurusValue untaint() {
        return new PurusValue(this.type, this.value, false);
    }

    public boolean lessThan(PurusValue other) {
        if (this.isInteger() && other.isInteger()) {
            return this.asInteger() < other.asInteger();
        }
        throw new RuntimeException("Cannot compare " + this.type + " and " + other.type);
    }
    
    public boolean lessThanOrEqual(PurusValue other) {
        if (this.isInteger() && other.isInteger()) {
            return this.asInteger() <= other.asInteger();
        }
        throw new RuntimeException("Cannot compare " + this.type + " and " + other.type);
    }
    
    public boolean greaterThan(PurusValue other) {
        if (this.isInteger() && other.isInteger()) {
            return this.asInteger() > other.asInteger();
        }
        throw new RuntimeException("Cannot compare " + this.type + " and " + other.type);
    }
    
    public boolean greaterThanOrEqual(PurusValue other) {
        if (this.isInteger() && other.isInteger()) {
            return this.asInteger() >= other.asInteger();
        }
        throw new RuntimeException("Cannot compare " + this.type + " and " + other.type);
    }
    
    public boolean equalTo(PurusValue other) {
        if (this.type != other.type) {
            return false;
        }
        if (this.isInteger()) {
            return this.asInteger() == other.asInteger();
        } else if (this.isString()) {
            return this.asString().equals(other.asString());
        }
        return false;
    }
    
    public boolean notEqualTo(PurusValue other) {
        return !equalTo(other);
    }
    
    @Override
    public String toString() {
        if (type == Type.VOID) {
            return "void";
        }
        return value.toString();
    }
}
