package infrastructure.drivenadapters.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

import domain.model.geometry.Box;
import domain.model.geometry.Direction;
import domain.model.hack.CircuitPuzzle;
import domain.model.hack.CommandPuzzle;
import domain.model.hack.ExploitPuzzle;
import domain.model.hack.PuzzleStatus;
import domain.model.text.GameText;
import domain.usecase.view.gateway.ScreenView;

/**
 * Draws three of the hacking mini-games inside the phone glass:
 * command sequence chips, 3x3 rotatable circuits, and 3x3
 * vulnerability probe nodes.
 */
class HackMiniGames {

    private static final Color DONE = new Color(70, 225, 130);
    private static final Color ELECTRIC = new Color(90, 235, 255);
    private static final Color WIRE_OFF = new Color(68, 108, 102);
    private static final Color TRACK = new Color(18, 52, 46);
    private static final Color CELL_HIDDEN = new Color(22, 62, 54);
    private static final Color CELL_SAFE = new Color(16, 44, 38);
    private static final Color CELL_POWERED = new Color(16, 68, 56);
    private static final Color CELL_WEAK = new Color(20, 108, 86);
    private static final Color CELL_TRAP = new Color(115, 28, 28);
    private static final Color CHIP_LATER = new Color(12, 38, 34);
    private static final Color MISTAKE = new Color(255, 95, 85);
    private static final Color TEXT = new Color(150, 255, 190);
    private static final Color SELECTED = Color.white;
    private static final Color MUTED = new Color(92, 135, 120);

    private static final int CELL = 46;
    private static final int CELL_GAP = 6;
    private static final int WIRE_WIDTH = 7;
    private static final int ROUNDING = 8;
    private static final int CHIP_WIDTH = 48;
    private static final int CHIP_HEIGHT = 56;
    private static final int CHIP_GAP = 10;
    private static final int ARROW = 10;
    private static final int ARROW_TOP = 22;
    private static final float KEY_SIZE = 16f;
    private static final float SYMBOL_SIZE = 24f;

    private final ScreenView game;

    HackMiniGames(ScreenView game) {
        this.game = game;
    }

    /** One place of a row or a grid: its number, as an option of the menu, and where it is. */
    private record Cell(int index, int col, int row, Rectangle box) {

        int centerX() {
            return box.x + box.width / 2;
        }

        int centerY() {
            return box.y + box.height / 2;
        }
    }

    /** Row of directional command chips (WASD keys). */
    void drawCommands(Graphics2D g2, CommandPuzzle puzzle, Rectangle area) {
        int count = puzzle.sequence().size();
        int startX = area.x + (area.width - count * CHIP_WIDTH - (count - 1) * CHIP_GAP) / 2;
        int y = area.y + (area.height - CHIP_HEIGHT) / 2;
        for (int i = 0; i < count; i++) {
            Rectangle box = new Rectangle(startX + i * (CHIP_WIDTH + CHIP_GAP), y, CHIP_WIDTH, CHIP_HEIGHT);
            drawChip(g2, puzzle, new Cell(i, i, 0, box));
        }
        g2.setStroke(new BasicStroke(1f));
    }

    private static void drawChip(Graphics2D g2, CommandPuzzle puzzle, Cell chip) {
        Rectangle box = chip.box();
        Direction way = puzzle.sequence().get(chip.index());
        String key = keyLabel(way);
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, KEY_SIZE));
        int keyX = box.x + (box.width - g2.getFontMetrics().stringWidth(key)) / 2;
        if (chip.index() < puzzle.entered()) {
            fillCell(g2, box, DONE);
            strokeCell(g2, box, DONE, false);
            g2.setColor(Color.black);
        } else if (chip.index() == puzzle.entered()) {
            fillCell(g2, box, TRACK);
            strokeCell(g2, box, puzzle.lastWasMistake() ? MISTAKE : SELECTED, true);
            g2.setColor(Color.white);
        } else {
            fillCell(g2, box, CHIP_LATER);
            strokeCell(g2, box, MUTED, false);
            g2.setColor(MUTED);
        }
        drawArrow(g2, new Point(chip.centerX(), box.y + ARROW_TOP), way);
        g2.drawString(key, keyX, box.y + box.height - 8);
    }

    private static void fillCell(Graphics2D g2, Rectangle box, Color color) {
        g2.setColor(color);
        g2.fillRoundRect(box.x, box.y, box.width, box.height, ROUNDING, ROUNDING);
    }

    private static void strokeCell(Graphics2D g2, Rectangle box, Color color, boolean thick) {
        g2.setStroke(new BasicStroke(thick ? 3f : 1.5f));
        g2.setColor(color);
        g2.drawRoundRect(box.x, box.y, box.width, box.height, ROUNDING, ROUNDING);
    }

    // The cells of a square grid in the middle of the area, by rows; the mouse can choose each of them
    private List<Cell> grid(Rectangle area, int size) {
        int width = size * CELL + (size - 1) * CELL_GAP;
        int left = area.x + (area.width - width) / 2;
        int top = area.y + (area.height - width) / 2;
        List<Cell> cells = new ArrayList<>();
        for (int i = 0; i < size * size; i++) {
            Rectangle box = new Rectangle(left + i % size * (CELL + CELL_GAP), top + i / size * (CELL + CELL_GAP),
                    CELL, CELL);
            cells.add(new Cell(i, i % size, i / size, box));
            game.ui().addOptionArea(i, new Box(box.x, box.y, CELL, CELL));
        }
        return cells;
    }

    private boolean isSelected(Cell cell) {
        return game.ui().selectedOption == cell.index();
    }

    /** 3x3 rotatable circuit grid with live power flow from left to right. */
    void drawCircuits(Graphics2D g2, CircuitPuzzle puzzle, Rectangle area) {
        List<Cell> cells = grid(area, CircuitPuzzle.SIZE);
        int first = CircuitPuzzle.PORT_ROW * CircuitPuzzle.SIZE;
        drawEnds(g2, cells.get(first), cells.get(first + CircuitPuzzle.SIZE - 1),
                puzzle.status() == PuzzleStatus.SOLVED);
        for (Cell cell : cells) {
            boolean powered = puzzle.isPowered(cell.col(), cell.row());
            fillCell(g2, cell.box(), powered ? CELL_POWERED : CELL_SAFE);
            drawWires(g2, puzzle, cell);
            Color rim = powered ? ELECTRIC : MUTED;
            strokeCell(g2, cell.box(), isSelected(cell) ? SELECTED : rim, isSelected(cell));
        }
        g2.setStroke(new BasicStroke(1f));
    }

    // Where the power comes in, and the core it has to get to
    private static void drawEnds(Graphics2D g2, Cell in, Cell out, boolean reached) {
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, KEY_SIZE));
        String from = GameText.HACK_CIRCUITS_IN.text();
        g2.setColor(ELECTRIC);
        g2.drawString(from, UiDraw.rightAlignedX(g2, from, in.box().x - 12), in.centerY() + 6);
        g2.fillRect(in.box().x - 8, in.centerY() - 3, 8, 6);
        int right = out.box().x + CELL;
        g2.setColor(reached ? DONE : MUTED);
        g2.fillRect(right, out.centerY() - 3, 8, 6);
        g2.drawString(GameText.HACK_CIRCUITS_CORE.text(), right + 12, out.centerY() + 6);
    }

    private static void drawWires(Graphics2D g2, CircuitPuzzle puzzle, Cell cell) {
        int half = WIRE_WIDTH / 2;
        int cx = cell.centerX();
        int cy = cell.centerY();
        g2.setColor(puzzle.isPowered(cell.col(), cell.row()) ? ELECTRIC : WIRE_OFF);
        g2.fillRect(cx - half - 1, cy - half - 1, WIRE_WIDTH + 2, WIRE_WIDTH + 2);
        for (Direction way : Direction.values()) {
            if (puzzle.hasPort(cell.col(), cell.row(), way)) {
                Rectangle wire = new Rectangle(cx - half, cy - half, WIRE_WIDTH, WIRE_WIDTH);
                wire.add(new Rectangle(cx - half + way.dx() * (CELL / 2 - half), cy - half + way.dy() * (CELL / 2 - half),
                        WIRE_WIDTH, WIRE_WIDTH));
                g2.fill(wire.intersection(cell.box()));
            }
        }
    }

    /** 3x3 vulnerability scanner grid showing adjacent clues and firewalls. */
    void drawExploit(Graphics2D g2, ExploitPuzzle puzzle, Rectangle area) {
        for (Cell cell : grid(area, ExploitPuzzle.SIZE)) {
            ExploitPuzzle.NodeState state = puzzle.stateAt(cell.col(), cell.row());
            fillCell(g2, cell.box(), switch (state) {
                case HIDDEN -> CELL_HIDDEN;
                case SAFE -> CELL_SAFE;
                case WEAK -> CELL_WEAK;
                case TRAP -> CELL_TRAP;
            });
            drawSymbol(g2, cell, state, puzzle.adjacentWeak(cell.col(), cell.row()));
            Color rim = switch (state) {
                case WEAK -> DONE;
                case TRAP -> MISTAKE;
                default -> MUTED;
            };
            strokeCell(g2, cell.box(), isSelected(cell) ? SELECTED : rim, isSelected(cell));
        }
        g2.setStroke(new BasicStroke(1f));
    }

    private static void drawSymbol(Graphics2D g2, Cell cell, ExploitPuzzle.NodeState state, int weakAround) {
        String symbol = switch (state) {
            case HIDDEN -> "?";
            case SAFE -> String.valueOf(weakAround);
            case WEAK -> "!";
            case TRAP -> "X";
        };
        g2.setFont(g2.getFont().deriveFont(Font.BOLD, SYMBOL_SIZE));
        g2.setColor(switch (state) {
            case HIDDEN -> MUTED;
            case SAFE -> TEXT;
            case WEAK -> ELECTRIC;
            case TRAP -> MISTAKE;
        });
        int left = cell.box().x + (CELL - g2.getFontMetrics().stringWidth(symbol)) / 2;
        g2.drawString(symbol, left, cell.centerY() + 9);
    }

    // A triangle whose tip points that way
    private static void drawArrow(Graphics2D g2, Point center, Direction way) {
        int tipX = center.x + way.dx() * ARROW;
        int tipY = center.y + way.dy() * ARROW;
        int baseX = center.x - way.dx() * (ARROW - 2);
        int baseY = center.y - way.dy() * (ARROW - 2);
        int sideX = way.dy() * ARROW;
        int sideY = way.dx() * ARROW;
        g2.fillPolygon(new int[] { tipX, baseX + sideX, baseX - sideX },
                new int[] { tipY, baseY + sideY, baseY - sideY }, 3);
    }

    private static String keyLabel(Direction dir) {
        return switch (dir) {
            case UP -> "W";
            case DOWN -> "S";
            case LEFT -> "A";
            case RIGHT -> "D";
        };
    }
}
