grammar Purus;

program: statement* EOF;

statement:
    varDeclaration
    | varAssignment
    | functionCall
    | whileStatement
    | ifStatement
    | functionDefinition
    | postfixExpression
    | returnStatement
    ;

varDeclaration: dataType ID '=' expression;
varAssignment: ID '=' expression;

functionCall
    : openFunction
    | closeFunction
    | readFunction
    | readLineFunction
    | writeFunction
    | exitFunction
    | untaintFunction
    | ID '(' argumentList ')' // User defined function
    ;

// Built-ins
openFunction: OPEN '(' argumentList ')';
closeFunction: CLOSE '(' argumentList ')';
readFunction: READ '(' argumentList ')';
readLineFunction: READLINE '(' argumentList ')';
writeFunction: WRITE '(' argumentList ')';
exitFunction: EXIT '(' argumentList ')';
untaintFunction: UNTAINT '(' argumentList ')';

// Defines a full function definition
functionDefinition
    : FUN ID '(' parameterList ')' ':' functionDataType // The function signature
      block // The function body
    ;

// Handles the function parameters (e.g., labas: int, labas: @int)
parameterList: (parameter (',' parameter)*)?;
parameter: ID ':' functionDataType;

functionDataType: '@'?dataType;
// Defines a code block (multiple statements)
block: INDENT statement* DEDENT;

returnStatement
    : RETURN expression?
    ;

// If statement with optional else
ifStatement
    : IF condition block (ELSEIF condition block)* (ELSE block)?
    ;

// Defines the structure of the while loop
whileStatement: WHILE condition block;

// Defines a conditional expression, starting with:
// 1. lowest precedence OR
condition: logical_and (OR_OP logical_and)*;
// 2. next precedence AND
logical_and: boolean_unit (AND_OP boolean_unit)*;
// 3. handles relational checks and parenthesized conditions
boolean_unit
    : relation                            // Matches (a > b)
    | '(' condition ')'                   // Matches ((a > b) && c < d)
    | expression                          // Matches a single expression (e.g., alwaysTrue)
    ;
// 4. highest precedence among operators: RELOP
relation: expression (RELOP expression)+;

// Supports 0, 1 or N arguments. Arguments are comma separated.
argumentList: (expression (',' expression)*)?;

// --- EXPRESSION Rules with Precedence (Lowest to Highest) ---

// 1. Addition and subtraction and string concatenation
expression: multDivExpression ((ADD | SUB) multDivExpression)*;

// 2. Multiplication and division
multDivExpression: powExpression ((MUL | DIV) powExpression)*;

// 3. Exponentiation
powExpression: unaryExpression (POW unaryExpression)*;

// 4. Conversion between data types
castExpression: dataType '(' expression ')';

// 5. Postfix increment and decrement
postfixExpression: ID (INC | DEC);

// 6. Unary operators (negation, plus)
unaryExpression
    : (ADD | SUB) unaryExpression  // Unary + or - (e.g., -5, +3, --x)
    | postfixExpression
    | ID
    | INT_V
    | STRING_V
    | functionCall
    | '(' expression ')' // Parentheses for grouping/overriding precedence
    | castExpression
    ;

// Represents a data type for an item
dataType: T_INT | T_STRING | T_VOID;

// Tokens
T_INT: 'int';
T_STRING: 'string';
T_VOID: 'void';

OPEN: 'open';
CLOSE: 'close';
READ: 'read';
READLINE: 'readLine';
WRITE: 'write';
EXIT: 'exit';
UNTAINT: 'untaint';
WHILE: 'while';

// Operators
ADD: '+';
SUB: '-';
MUL: '*';
DIV: '/';
POW: '**'; // Exponentiation operator
INC: '++'; // Increment operator
DEC: '--'; // Decrement operator

IF: 'if';
ELSEIF: 'elseif';
ELSE: 'else';

// Functions
FUN: 'fun';        // Function definition keyword
RETURN: 'return';  // Return statement keyword

// Relational Operator (for conditions)
RELOP: '<' | '>' | '<=' | '>=' | '==' | '!=';
OR_OP   : '||' ;
AND_OP  : '&&' ;

// Structure
INDENT:  '{'; // Start of an indented block
DEDENT:  '}'; // End of an indented block

// Regex goes below
ID: [a-zA-Z_][a-zA-Z_0-9]*;

INT_V: [0-9]+;
// Based on JSON Antlr4 syntax, to support escaping
STRING_V
    : '"' (ESC | SAFECODEPOINT)* '"'
    ;

fragment ESC
    : '\\' (["\\/bfnrt] | UNICODE)
    ;

fragment UNICODE
    : 'u' HEX HEX HEX HEX
    ;

fragment HEX
    : [0-9a-fA-F]
    ;

fragment SAFECODEPOINT
    : ~ ["\\\u0000-\u001F]
    ;

COMMENT: '//' ~[\r\n]* -> skip;

WHITESPACE : [ \t\r\n]+ -> skip ;