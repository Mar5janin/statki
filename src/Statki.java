import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;

public class Statki extends JFrame {

    private static final int SIZE = 10;
    private final int[] SHIP_SIZES = {4, 3, 2, 2};

    private JButton[][] buttons = new JButton[SIZE][SIZE];
    private boolean[][] player1Ships = new boolean[SIZE][SIZE];
    private boolean[][] player2Ships = new boolean[SIZE][SIZE];

    private int[][] player1Shots = new int[SIZE][SIZE];
    private int[][] player2Shots = new int[SIZE][SIZE];

    private List<List<Point>> player1ShipList = new ArrayList<>();
    private List<List<Point>> player2ShipList = new ArrayList<>();

    private boolean player1Turn = true;
    private boolean setupPhase = true;

    private int currentShipIndex = 0;
    private int currentShipSize = 0;
    private List<Point> currentShipCoords = new ArrayList<>();
    private boolean placingShip = false;
    private String shipDirection = null;

    private JLabel infoLabel;

    public Statki() {
        setTitle("Statki - 2 Graczy");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        JPanel grid = new JPanel(new GridLayout(SIZE, SIZE));
        for (int row = 0; row < SIZE; row++) {
            for (int col = 0; col < SIZE; col++) {
                JButton button = new JButton();
                button.setPreferredSize(new Dimension(45, 45));
                button.putClientProperty("row", row);
                button.putClientProperty("col", col);
                button.addActionListener(this::handleClick);
                buttons[row][col] = button;
                grid.add(button);
            }
        }

        infoLabel = new JLabel("Gracz 1: ustaw statek o długości 4", SwingConstants.CENTER);
        infoLabel.setFont(new Font("Arial", Font.BOLD, 16));

        add(infoLabel, BorderLayout.NORTH);
        add(grid, BorderLayout.CENTER);

        currentShipSize = SHIP_SIZES[currentShipIndex];

        pack();
        setLocationRelativeTo(null);
        setVisible(true);
    }

    private void handleClick(ActionEvent e) {
        JButton btn = (JButton) e.getSource();
        int row = (int) btn.getClientProperty("row");
        int col = (int) btn.getClientProperty("col");

        if (setupPhase) {
            boolean[][] playerShips = player1Turn ? player1Ships : player2Ships;
            List<List<Point>> shipList = player1Turn ? player1ShipList : player2ShipList;

            if (!placingShip) {
                if (canPlaceSingleCell(playerShips, row, col)) {
                    placingShip = true;
                    currentShipCoords.clear();
                    currentShipCoords.add(new Point(row, col));
                    btn.setBackground(Color.GRAY);
                }
                return;
            }

            if (shipDirection == null && currentShipCoords.size() == 1) {
                Point first = currentShipCoords.get(0);
                if (!isAdjacent(first, new Point(row, col))) return;

                if (row == first.x) shipDirection = "H";
                else if (col == first.y) shipDirection = "V";
                else return;

                if (canPlaceSingleCell(playerShips, row, col)) {
                    currentShipCoords.add(new Point(row, col));
                    btn.setBackground(Color.GRAY);
                }
                return;
            }

            if (shipDirection != null && currentShipCoords.size() < currentShipSize) {
                if (canExtendInDirection(playerShips, row, col)) {
                    currentShipCoords.add(new Point(row, col));
                    btn.setBackground(Color.GRAY);
                }
            }

            if (currentShipCoords.size() == currentShipSize) {
                for (Point p : currentShipCoords) {
                    playerShips[p.x][p.y] = true;
                }
                shipList.add(new ArrayList<>(currentShipCoords));
                placingShip = false;
                shipDirection = null;
                currentShipCoords.clear();

                currentShipIndex++;
                if (currentShipIndex < SHIP_SIZES.length) {
                    currentShipSize = SHIP_SIZES[currentShipIndex];
                    infoLabel.setText((player1Turn ? "Gracz 1" : "Gracz 2")
                            + ": ustaw statek o długości " + currentShipSize);
                } else {
                    if (player1Turn) {
                        JOptionPane.showMessageDialog(this, "Gracz 1 ustawił wszystkie statki.\nTeraz Gracz 2 ustawia swoje.");
                        player1Turn = false;
                        currentShipIndex = 0;
                        currentShipSize = SHIP_SIZES[currentShipIndex];
                        resetBoardColors();
                        infoLabel.setText("Gracz 2: ustaw statek o długości " + currentShipSize);
                    } else {
                        setupPhase = false;
                        player1Turn = true;
                        JOptionPane.showMessageDialog(this, "Rozpoczynamy grę!\nGracz 1 zaczyna.");
                        infoLabel.setText("Tura: Gracz 1 - Strzelaj!");
                        resetBoardColors();
                        updateVisibleBoard();
                    }
                }
            }

            return;
        }

        if (player1Turn) {
            if (player1Shots[row][col] != 0) return;
            if (player2Ships[row][col]) {
                player1Shots[row][col] = 2;
                player2Ships[row][col] = false;
                btn.setBackground(Color.RED);

                if (checkIfShipSunk(player2ShipList, row, col, player1Shots)) {
                    JOptionPane.showMessageDialog(this, "Gracz 1 zatopił statek!");
                }

                checkWinCondition(player2Ships, 1);
            } else {
                player1Shots[row][col] = 1;
                btn.setBackground(Color.WHITE);
                switchTurn();
            }
        } else {
            if (player2Shots[row][col] != 0) return;
            if (player1Ships[row][col]) {
                player2Shots[row][col] = 2;
                player1Ships[row][col] = false;
                btn.setBackground(Color.RED);

                if (checkIfShipSunk(player1ShipList, row, col, player2Shots)) {
                    JOptionPane.showMessageDialog(this, "Gracz 2 zatopił statek!");
                }

                checkWinCondition(player1Ships, 2);
            } else {
                player2Shots[row][col] = 1;
                btn.setBackground(Color.WHITE);
                switchTurn();
            }
        }
    }


    private boolean canExtendInDirection(boolean[][] ships, int row, int col) {
        if (!canPlaceSingleCell(ships, row, col)) return false;
        if (shipDirection.equals("H")) {
            for (Point p : currentShipCoords) if (p.x != row) return false;
        } else {
            for (Point p : currentShipCoords) if (p.y != col) return false;
        }
        for (Point p : currentShipCoords) {
            if (Math.abs(p.x - row) + Math.abs(p.y - col) == 1) return true;
        }
        return false;
    }

    private boolean canPlaceSingleCell(boolean[][] ships, int row, int col) {
        if (row < 0 || col < 0 || row >= SIZE || col >= SIZE) return false;
        for (int r = row - 1; r <= row + 1; r++) {
            for (int c = col - 1; c <= col + 1; c++) {
                if (r >= 0 && r < SIZE && c >= 0 && c < SIZE) {
                    if (ships[r][c]) return false;
                }
            }
        }
        return true;
    }

    private boolean isAdjacent(Point a, Point b) {
        return (Math.abs(a.x - b.x) == 1 && a.y == b.y)
                || (Math.abs(a.y - b.y) == 1 && a.x == b.x);
    }

    private boolean checkIfShipSunk(List<List<Point>> shipList, int row, int col, int[][] shots) {
        for (List<Point> ship : shipList) {
            boolean contains = false;
            for (Point p : ship) {
                if (p.x == row && p.y == col) {
                    contains = true;
                    break;
                }
            }
            if (contains) {
                boolean sunk = true;
                for (Point p : ship) {
                    if (shots[p.x][p.y] != 2) sunk = false;
                }
                if (sunk) {
                    markAroundShipAsMissed(shots, ship);
                    return true;
                }
            }
        }
        return false;
    }

    private void markAroundShipAsMissed(int[][] shots, List<Point> ship) {
        for (Point p : ship) {
            for (int r = p.x - 1; r <= p.x + 1; r++) {
                for (int c = p.y - 1; c <= p.y + 1; c++) {
                    if (r >= 0 && r < SIZE && c >= 0 && c < SIZE && shots[r][c] == 0) {
                        shots[r][c] = 1;
                    }
                }
            }
        }
        updateVisibleBoard();
    }

    private void switchTurn() {
        player1Turn = !player1Turn;
        resetBoardColors();
        updateVisibleBoard();
        String nextPlayer = player1Turn ? "Gracz 1" : "Gracz 2";
        JOptionPane.showMessageDialog(this, "Tura: " + nextPlayer);
        infoLabel.setText("Tura: " + nextPlayer + " - Strzelaj!");
    }

    private void resetBoardColors() {
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                buttons[r][c].setBackground(null);
                buttons[r][c].setEnabled(true);
            }
        }
    }

    private void updateVisibleBoard() {
        int[][] shots = player1Turn ? player1Shots : player2Shots;
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                JButton btn = buttons[r][c];
                if (shots[r][c] == 2) btn.setBackground(Color.RED);
                else if (shots[r][c] == 1) btn.setBackground(Color.WHITE);
                else btn.setBackground(null);
            }
        }
    }

    private void checkWinCondition(boolean[][] ships, int currentPlayer) {
        for (boolean[] row : ships) {
            for (boolean cell : row) {
                if (cell) return;
            }
        }
        JOptionPane.showMessageDialog(this, "Wygrał Gracz " + currentPlayer + "!");
        System.exit(0);
    }

}
