package edu.ktu.p175b124.interpreter;

import edu.ktu.p175b124.Main;
import org.junit.jupiter.api.*;
import java.io.*;
import java.nio.file.*;

import static org.junit.jupiter.api.Assertions.*;

class FileIOTest {
    
    private static final String TEST_DIR = "test_files";
    
    @BeforeEach
    void setUp() throws IOException {
        // Create test directory
        Files.createDirectories(Paths.get(TEST_DIR));
    }
    
    @AfterEach
    void tearDown() throws IOException {
        // Clean up test files
        try {
            Files.walk(Paths.get(TEST_DIR))
                .sorted((a, b) -> -a.compareTo(b)) // Reverse order for deletion
                .forEach(path -> {
                    try {
                        Files.deleteIfExists(path);
                    } catch (IOException e) {
                        // Ignore
                    }
                });
        } catch (IOException e) {
            // Ignore
        }
    }
    
    @Test
    void testWriteToFile() throws Exception {
        String program = """
            int fd = open("test_files/write_test.txt")
            write(fd, "Hello, File!")
            close(fd)
            """;
        
        Main.executeProgram(program);
        
        String content = Files.readString(Paths.get(TEST_DIR, "write_test.txt"));
        assertEquals("Hello, File!", content);
    }
    
    @Test
    void testReadFromFile() throws Exception {
        // Create a test file
        Path testFile = Paths.get(TEST_DIR, "read_test.txt");
        Files.writeString(testFile, "Test Content");
        
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        System.setOut(new PrintStream(outputStream));
        
        try {
            String program = """
                int fd = open("test_files/read_test.txt")
                string data = readLine(fd)
                data = untaint(data)
                close(fd)
                int console = open()
                write(console, data)
                """;
            
            Main.executeProgram(program);
            
            String output = outputStream.toString();
            assertEquals("Test Content", output);
        } finally {
            System.setOut(originalOut);
        }
    }
    
    @Test
    void testWriteAndReadNumbers() throws Exception {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        System.setOut(new PrintStream(outputStream));
        
        try {
            String program = """
                int fd1 = open("test_files/numbers.txt")
                write(fd1, "42")
                close(fd1)
                
                int fd2 = open("test_files/numbers.txt")
                string numStr = readLine(fd2)
                numStr = untaint(numStr)
                close(fd2)
                
                int num = int(numStr)
                int result = num * 2
                
                int console = open()
                write(console, result)
                """;
            
            Main.executeProgram(program);
            
            String output = outputStream.toString();
            assertEquals("84", output);
        } finally {
            System.setOut(originalOut);
        }
    }
    
    @Test
    void testMultipleFiles() throws Exception {
        String program = """
            int fd1 = open("test_files/file1.txt")
            int fd2 = open("test_files/file2.txt")
            write(fd1, "File 1 content")
            write(fd2, "File 2 content")
            close(fd1)
            close(fd2)
            """;
        
        Main.executeProgram(program);
        
        String content1 = Files.readString(Paths.get(TEST_DIR, "file1.txt"));
        String content2 = Files.readString(Paths.get(TEST_DIR, "file2.txt"));
        
        assertEquals("File 1 content", content1);
        assertEquals("File 2 content", content2);
    }
    
    @Test
    void testReadBeyondEndOfFile() throws Exception {
        Path testFile = Paths.get(TEST_DIR, "small.txt");
        Files.writeString(testFile, "ABC");
        
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        System.setOut(new PrintStream(outputStream));
        
        try {
            String program = """
                int fd = open("test_files/small.txt")
                string data = readLine(fd)
                data = untaint(data)
                close(fd)
                
                int console = open()
                write(console, data)
                """;
            
            Main.executeProgram(program);
            
            String output = outputStream.toString();
            assertEquals("ABC", output);
        } finally {
            System.setOut(originalOut);
        }
    }
    
    @Test
    void testInvalidFileDescriptor() {
        String program = """
            int console = open()
            write(999, "test")
            """;
        
        assertThrows(Exception.class, () -> Main.executeProgram(program));
    }
    
    @Test
    void testWriteMultipleValues() throws Exception {
        String program = """
            int fd = open("test_files/multi_write.txt")
            write(fd, "Number: ", 42, " String: ", "test")
            close(fd)
            """;
        
        Main.executeProgram(program);
        
        String content = Files.readString(Paths.get(TEST_DIR, "multi_write.txt"));
        assertEquals("Number: 42 String: test", content);
    }
}
