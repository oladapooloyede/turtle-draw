package org.sho;

public class TurtleInstruction {
    public int seq;
    public String instruction;
    public String checksum;

    public TurtleInstruction() {}

    public int getSeq() { return seq; }
    public void setSeq(int seq) { this.seq = seq; }

    public String getInstruction() { return instruction; }
    public void setInstruction(String instruction) { this.instruction = instruction; }

    public String getChecksum() { return checksum; }
    public void setChecksum(String checksum) { this.checksum = checksum; }
}
