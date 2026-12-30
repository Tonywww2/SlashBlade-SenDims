package com.tonywww.slashblade_sendims.astralgem;

import com.tonywww.deeprealm4th.astral.FillerContext;
import com.tonywww.deeprealm4th.astral.node.CellView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntPredicate;

/** 一个容器在一轮结算中的盘面与位置关系，同一轮内所有宝石共用。 */
public final class GemBoard {
    /** 上右下左，再左上、右上、右下、左下。 */
    private static final int[] DX = {0, 1, 0, -1, -1, 1, 1, -1}, DY = {-1, 0, 1, 0, -1, -1, 1, 1};

    final List<CellView> cells;
    /** 各格生效的宝石填充物，没有则为 null。 */
    public final GemRule[] rules;
    private final GemData[] gems;
    private final int width, height;

    private GemBoard(FillerContext context) {
        width = context.layout().width();
        height = context.layout().height();
        cells = context.cells();
        rules = new GemRule[cells.size()];
        gems = new GemData[cells.size()];
        for (CellView cell : cells) {
            if (cell.effective()) rules[cell.index()] = GemRules.find(cell.kindKey(), cell.variantKey());
        }
    }

    static GemBoard of(FillerContext context) {
        GemBoard board = (GemBoard) context.memoGet("sdbf:board");
        if (board == null) context.memoPut("sdbf:board", board = new GemBoard(context));
        return board;
    }

    GemData gem(int cell) {
        if (gems[cell] == null) gems[cell] = GemData.read(cells.get(cell).itemCopy());
        return gems[cell];
    }

    /** 朝一个方向走若干格，出界为 -1。 */
    int step(int cell, int direction, int distance) {
        int x = cell % width + DX[direction] * distance, y = cell / width + DY[direction] * distance;
        return x < 0 || y < 0 || x >= width || y >= height ? -1 : y * width + x;
    }

    GemRule rule(int cell) {
        return cell < 0 ? null : rules[cell];
    }

    boolean free(int cell) {
        return cell >= 0 && cells.get(cell).open() && !cells.get(cell).occupied();
    }

    /** 上下左右里符合条件的格数；出界的格子以 -1 传入。 */
    int around(int cell, IntPredicate test) {
        int count = 0;
        for (int d = 0; d < 4; d++) if (test.test(step(cell, d, 1))) count++;
        return count;
    }

    /** 能读到的格子。直线会多给出断开处的那一格，界面用它提示下一颗放哪里。 */
    public List<Integer> reach(GemRule.Reach reach, int cell) {
        List<Integer> found = new ArrayList<>();
        switch (reach) {
            case ADJACENT -> steps(found, cell, 0, 4);
            case DIAGONAL -> steps(found, cell, 4, 8);
            case SQUARES -> steps(found, cell, 0, 8);
            case MIRROR -> found.add(rules.length - 1 - cell);
            case GAP -> {
                for (int d = 0; d < 4; d++) if (free(step(cell, d, 1))) found.add(step(cell, d, 2));
            }
            case RAYS -> {
                for (int d = 0; d < 4; d++) {
                    int distance = 1, next;
                    do {
                        next = step(cell, d, distance++);
                        found.add(next);
                    } while (rule(next) != null && rule(next).role == GemRule.Role.PRODUCER);
                }
            }
        }
        found.removeIf(other -> other < 0 || other == cell || !cells.get(other).open());
        return found;
    }

    private void steps(List<Integer> found, int cell, int from, int to) {
        for (int d = from; d < to; d++) found.add(step(cell, d, 1));
    }

    /** 包含该格的 2×2 方阵里另外三格，corner 为 0 到 3；出界时为 null。 */
    int[] square(int cell, int corner) {
        int far = step(cell, corner + 4, 1);
        return far < 0 ? null : new int[]{step(cell, (corner + 3) % 4, 1), far, step(cell, corner, 1)};
    }

    int fullSquares(int cell) {
        int count = 0;
        for (int corner = 0; corner < 4; corner++) {
            int[] square = square(cell, corner);
            if (square != null && Arrays.stream(square).allMatch(other -> rules[other] != null)) count++;
        }
        return count;
    }

    /** 与该格相连的同种宝石有几颗，含自己。 */
    int cluster(int cell) {
        boolean[] seen = new boolean[rules.length];
        int[] queue = new int[rules.length];
        int count = 1;
        queue[0] = cell;
        seen[cell] = true;
        for (int i = 0; i < count; i++) {
            for (int d = 0; d < 4; d++) {
                int next = step(queue[i], d, 1);
                if (rule(next) == null || seen[next] || rules[next].number != rules[cell].number) continue;
                seen[next] = true;
                queue[count++] = next;
            }
        }
        return count;
    }
}
