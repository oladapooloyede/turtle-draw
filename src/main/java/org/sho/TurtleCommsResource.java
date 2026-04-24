package org.sho;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import org.jboss.logging.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Path("/turtle")
public class TurtleCommsResource {

    private static final Logger LOG = Logger.getLogger(TurtleCommsResource.class);

    @Inject
    ObjectMapper mapper;

    private final ConcurrentSkipListMap<Integer, TurtleInstruction> received = new ConcurrentSkipListMap<>();

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Map<String, Object> receive(TurtleInstruction instruction) {
        LOG.infof("Processing instruction: seq: %d, instruction:  %s, checksum:  %s",
                instruction.seq, instruction.instruction, instruction.checksum);
        received.put(instruction.seq, instruction);
        return Map.of("status", "ok", "received", received.size());
    }

    @GET
    @Path("/render")
    @Produces(MediaType.TEXT_PLAIN)
    public String render() {
        List<TurtleInstruction> ordered = new ArrayList<>(received.values());
        return TurtleRenderer.render(ordered);
    }

    @GET
    @Path("/render-from-file")
    @Produces(MediaType.TEXT_HTML)
    public String renderFromFile() {
        try (InputStream in = Thread.currentThread().getContextClassLoader().getResourceAsStream("data.json")) {
            if (in == null) {
                throw new WebApplicationException("data.json not found on classpath", 500);
            }
            List<TurtleInstruction> instructions = mapper.readValue(in, new TypeReference<List<TurtleInstruction>>() {});
            instructions.sort(Comparator.comparingInt(i -> i.seq));
            String grid = TurtleRenderer.render(instructions);
            String escaped = grid.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
            return "<!DOCTYPE html>\n"
                    + "<html><head><meta charset=\"utf-8\"><title>Turtle Render</title>\n"
                    + "<style>body{margin:0;background:#fff;color:#000;font-family:ui-monospace,Menlo,Consolas,monospace;}"
                    + "pre{font-size:14px;line-height:8px;letter-spacing:0;margin:0;padding:12px;white-space:pre;}</style>\n"
                    + "</head><body><pre>" + escaped + "</pre></body></html>";
        } catch (IOException e) {
            throw new WebApplicationException("Failed to read data.json: " + e.getMessage(), 500);
        }
    }

    @GET
    @Path("/render-from-text")
    @Produces(MediaType.TEXT_HTML)
    public String renderFromText() {
        try (InputStream in = Thread.currentThread().getContextClassLoader().getResourceAsStream("instruction.txt")) {
            if (in == null) {
                throw new WebApplicationException("instruction.txt not found on classpath", 500);
            }
            String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            List<TurtleInstruction> instructions = parseInstructions(text);
            instructions.sort(Comparator.comparingInt(i -> i.seq));
            String grid = TurtleRenderer.render(instructions);
            String rotated = rotateCW(grid);
            String escaped = rotated.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
            return "<!DOCTYPE html>\n"
                    + "<html><head><meta charset=\"utf-8\"><title>Turtle Flag</title>\n"
                    + "<style>body{margin:0;background:#fff;color:#000;font-family:ui-monospace,Menlo,Consolas,monospace;}"
                    + "pre{font-size:16px;line-height:1.1;margin:0;padding:16px;white-space:pre;}</style>\n"
                    + "</head><body><pre>" + escaped + "</pre></body></html>";
        } catch (IOException e) {
            throw new WebApplicationException("Failed to read instruction.txt: " + e.getMessage(), 500);
        }
    }

    private static final Pattern INSTRUCTION_PATTERN =
            Pattern.compile("seq:\\s*(\\d+),\\s*instruction:\\s*(PU|PD|L|R|F\\d+)?");

    private static List<TurtleInstruction> parseInstructions(String text) {
        List<TurtleInstruction> list = new ArrayList<>();
        Matcher m = INSTRUCTION_PATTERN.matcher(text);
        while (m.find()) {
            TurtleInstruction ti = new TurtleInstruction();
            ti.seq = Integer.parseInt(m.group(1));
            ti.instruction = m.group(2) == null ? "" : m.group(2);
            list.add(ti);
        }
        return list;
    }

    private static String rotateCW(String grid) {
        String[] rows = grid.split("\n", -1);
        while (rows.length > 0 && rows[rows.length - 1].isEmpty()) {
            rows = java.util.Arrays.copyOf(rows, rows.length - 1);
        }
        int h = rows.length;
        int w = 0;
        for (String r : rows) if (r.length() > w) w = r.length();
        StringBuilder sb = new StringBuilder((w + 1) * h);
        for (int c = 0; c < w; c++) {
            for (int r = h - 1; r >= 0; r--) {
                String row = rows[r];
                sb.append(c < row.length() ? row.charAt(c) : ' ');
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    @GET
    @Path("/count")
    @Produces(MediaType.APPLICATION_JSON)
    public Map<String, Object> count() {
        Integer first = received.isEmpty() ? null : received.firstKey();
        Integer last = received.isEmpty() ? null : received.lastKey();
        return Map.of("count", received.size(), "firstSeq", first, "lastSeq", last);
    }

    @DELETE
    public Map<String, Object> reset() {
        received.clear();
        return Map.of("status", "cleared");
    }
}
