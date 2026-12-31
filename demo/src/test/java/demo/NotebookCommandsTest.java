package demo;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import java.io.*;
import java.nio.charset.StandardCharsets;

class NotebookCommandsTest {
    @Test
    void 셀을_다시_실행해도_직전_상태가_남고_초기화하면_비워진다() throws Exception {
        String commands =
                """
                {"action":"resume"}
                {"action":"reset"}
                {"action":"buy","price":0}
                {"action":"sell","price":150000}
                {"action":"buy","price":100000}
                {"action":"buy","price":120000}
                {"action":"reset"}
                {"action":"buy","price":110000}
                {"action":"resume"}
                """;
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        NotebookCommands.run(
                new ByteArrayInputStream(commands.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(output, true, StandardCharsets.UTF_8));

        ObjectMapper json = new ObjectMapper();
        String[] lines = output.toString(StandardCharsets.UTF_8).split("\\R");
        assertEquals(9, lines.length);
        assertTrue(json.readTree(lines[0]).has("error"));
        assertTrue(json.readTree(lines[2]).has("error"));
        JsonNode first = json.readTree(lines[4]).at("/result/history/0");
        assertEquals(50000, first.get("amountWon").asLong());
        assertEquals(2, json.readTree(lines[5]).at("/result/history").size());
        assertTrue(json.readTree(lines[7]).at("/result/history").isEmpty());
        assertTrue(json.readTree(lines[8]).has("error"));
    }
}
