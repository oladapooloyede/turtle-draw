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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentSkipListMap;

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
    @Produces(MediaType.TEXT_PLAIN)
    public String renderFromFile() {
        try (InputStream in = Thread.currentThread().getContextClassLoader().getResourceAsStream("data.json")) {
            if (in == null) {
                throw new WebApplicationException("data.json not found on classpath", 500);
            }
            List<TurtleInstruction> instructions = mapper.readValue(in, new TypeReference<List<TurtleInstruction>>() {});
            instructions.sort(Comparator.comparingInt(i -> i.seq));
            return TurtleRenderer.render(instructions);
        } catch (IOException e) {
            throw new WebApplicationException("Failed to read data.json: " + e.getMessage(), 500);
        }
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
