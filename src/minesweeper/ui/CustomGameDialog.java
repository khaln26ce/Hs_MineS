package minesweeper.ui;

import javax.swing.*;
import java.awt.*;
import java.text.ParseException;

public class CustomGameDialog extends JDialog {

    public static final int MIN_SIZE = 2;
    public static final int MAX_ROWS = 50;
    public static final int MAX_COLS = 80;

    private final JSpinner rowsSpinner;
    private final JSpinner colsSpinner;
    private final JSpinner minesSpinner;
    private final SpinnerNumberModel minesModel;
    private final JLabel hintLabel = new JLabel(" ");

    private int[] result = null;

    public CustomGameDialog(Window owner, int rows, int cols, int mines) {
        super(owner, "Custom Game", ModalityType.APPLICATION_MODAL);

        rowsSpinner = new JSpinner(new SpinnerNumberModel(rows, MIN_SIZE, MAX_ROWS, 1));
        colsSpinner = new JSpinner(new SpinnerNumberModel(cols, MIN_SIZE, MAX_COLS, 1));
        minesModel = new SpinnerNumberModel(mines, 1, rows * cols - 1, 1);
        minesSpinner = new JSpinner(minesModel);

        rowsSpinner.addChangeListener(e -> updateMineLimit());
        colsSpinner.addChangeListener(e -> updateMineLimit());
        minesSpinner.addChangeListener(e -> updateHint());

        JPanel form = new JPanel(new GridLayout(3, 2, 10, 10));
        form.add(new JLabel("Rows (" + MIN_SIZE + " - " + MAX_ROWS + "):"));
        form.add(rowsSpinner);
        form.add(new JLabel("Columns (" + MIN_SIZE + " - " + MAX_COLS + "):"));
        form.add(colsSpinner);
        form.add(new JLabel("Mines:"));
        form.add(minesSpinner);

        CrystalButton cancelButton = new CrystalButton("Cancel");
        cancelButton.setPreferredSize(new Dimension(150, 56));
        cancelButton.addActionListener(e -> dispose());

        CrystalButton startButton = new CrystalButton("Start", CrystalButton.Kind.PRIMARY);
        startButton.setPreferredSize(new Dimension(150, 56));
        startButton.addActionListener(e -> onStart());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.add(cancelButton);
        buttons.add(startButton);

        JPanel content = new JPanel(new BorderLayout(0, 14));
        content.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        content.add(form, BorderLayout.NORTH);
        content.add(hintLabel, BorderLayout.CENTER);
        content.add(buttons, BorderLayout.SOUTH);
        setContentPane(content);

        getRootPane().setDefaultButton(startButton);

        updateMineLimit();
        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    /** Opens the dialog and waits. Returns {rows, cols, mines}, or null if cancelled. */
    public int[] showDialog() {
        setVisible(true);
        return result;
    }

    private void updateMineLimit() {
        int rows = (Integer) rowsSpinner.getValue();
        int cols = (Integer) colsSpinner.getValue();
        int max = rows * cols - 1;

        minesModel.setMaximum(max);
        if ((Integer) minesModel.getValue() > max) {
            minesModel.setValue(max);
        }
        updateHint();
    }

    private void updateHint() {
        int rows = (Integer) rowsSpinner.getValue();
        int cols = (Integer) colsSpinner.getValue();
        int mines = (Integer) minesSpinner.getValue();
        int density = Math.round(mines * 100f / (rows * cols));
        hintLabel.setText("Max mines: " + (rows * cols - 1) + "     Mine density: " + density + "%");
    }

    private void onStart() {
        try {
            rowsSpinner.commitEdit();
            colsSpinner.commitEdit();
            updateMineLimit();
            minesSpinner.commitEdit();
        } catch (ParseException ex) {
            JOptionPane.showMessageDialog(this,
                    "Please enter whole numbers within the allowed range.\n"
                            + "Rows: " + MIN_SIZE + " - " + MAX_ROWS
                            + ", Columns: " + MIN_SIZE + " - " + MAX_COLS
                            + ", Mines: 1 - " + minesModel.getMaximum(),
                    "Invalid input",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        result = new int[]{
                (Integer) rowsSpinner.getValue(),
                (Integer) colsSpinner.getValue(),
                (Integer) minesSpinner.getValue()
        };
        dispose();
    }
}