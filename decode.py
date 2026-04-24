import re

with open("src/main/resources/instruction.txt") as f:
    data = f.read()

entries = re.findall(r"seq:\s*(\d+),\s*instruction:\s*(PU|PD|L|R|F\d+)?", data)
entries = [(int(s), i) for s, i in entries]
entries.sort(key=lambda e: e[0])

DX = [0, 1, 0, -1]
DY = [-1, 0, 1, 0]
x = y = 0
d = 0
pen = False
marks = set()

for seq, cmd in entries:
    cmd = cmd.strip()
    if not cmd:
        continue
    if cmd == "PU":
        pen = False
    elif cmd == "PD":
        pen = True
        marks.add((x, y))
    elif cmd == "L":
        d = (d + 3) % 4
    elif cmd == "R":
        d = (d + 1) % 4
    elif cmd.startswith("F"):
        n = int(cmd[1:])
        for _ in range(n):
            x += DX[d]
            y += DY[d]
            if pen:
                marks.add((x, y))

xs = [p[0] for p in marks]
ys = [p[1] for p in marks]
minX, maxX = min(xs), max(xs)
minY, maxY = min(ys), max(ys)

H = maxY - minY + 1
W = maxX - minX + 1
grid = [["#" if (minX + c, minY + r) in marks else " " for c in range(W)] for r in range(H)]

# rotate 90° CW: new[c][H-1-r] = old[r][c] -> new row i = old col i reversed
rotated = []
for c in range(W):
    rotated.append("".join(grid[H - 1 - r][c] for r in range(H)))
for line in rotated:
    print(line)
