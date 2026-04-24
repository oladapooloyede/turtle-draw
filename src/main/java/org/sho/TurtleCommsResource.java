package org.sho;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.jboss.logging.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentSkipListMap;

@Path("/turtle")
public class TurtleCommsResource {

    private static final Logger LOG = Logger.getLogger(TurtleCommsResource.class);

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
