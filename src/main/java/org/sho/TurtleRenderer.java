package org.sho;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class TurtleRenderer {

    private static final int[] DX = {0, 1, 0, -1};
    private static final int[] DY = {-1, 0, 1, 0};

    public static String render(List<TurtleInstruction> ordered) {
        Set<Long> marked = new HashSet<>();
        int x = 0, y = 0;
        int dir = 0;
        boolean penDown = false;

        for (TurtleInstruction ti : ordered) {
            String cmd = ti.instruction == null ? "" : ti.instruction.trim();
            if (cmd.isEmpty()) continue;

            switch (cmd) {
                case "PU": penDown = false; break;
                case "PD":
                    penDown = true;
                    marked.add(key(x, y));
                    break;
                case "L": dir = (dir + 3) & 3; break;
                case "R": dir = (dir + 1) & 3; break;
                default:
                    if (cmd.startsWith("F")) {
                        int n = Integer.parseInt(cmd.substring(1));
                        for (int i = 0; i < n; i++) {
                            x += DX[dir];
                            y += DY[dir];
                            if (penDown) marked.add(key(x, y));
                        }
                    }
            }
        }

        if (marked.isEmpty()) return "(empty)";

        int minX = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE;
        int minY = Integer.MAX_VALUE, maxY = Integer.MIN_VALUE;
        for (long k : marked) {
            int kx = (int) (k >> 32);
            int ky = (int) k;
            if (kx < minX) minX = kx;
            if (kx > maxX) maxX = kx;
            if (ky < minY) minY = ky;
            if (ky > maxY) maxY = ky;
        }

        int w = maxX - minX + 1;
        int h = maxY - minY + 1;
        StringBuilder sb = new StringBuilder((w + 1) * h);
        for (int row = 0; row < h; row++) {
            for (int col = 0; col < w; col++) {
                sb.append(marked.contains(key(minX + col, minY + row)) ? '#' : ' ');
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    private static long key(int x, int y) {
        return ((long) x << 32) | (y & 0xFFFFFFFFL);
    }
}
