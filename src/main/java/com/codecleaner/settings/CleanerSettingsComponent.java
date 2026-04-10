package com.codecleaner.settings;

import com.intellij.ui.components.JBCheckBox;
import com.intellij.util.ui.FormBuilder;
import org.jetbrains.annotations.NotNull;

import javax.swing.*;
import java.awt.*;

/**
 * Settings UI panel with checkboxes for each cleaning option.
 */
public class CleanerSettingsComponent {

    /** Preset age options for the comment age dropdown. */
    private static final int[] AGE_OPTIONS = {0, 1, 3, 5, 7, 14, 30, 90};
    private static final String[] AGE_LABELS = {
            "No limit", "Over 1 day", "Over 3 days", "Over 5 days",
            "Over 7 days", "Over 14 days", "Over 30 days", "Over 90 days"
    };

    private final JPanel mainPanel;
    private final JBCheckBox cleanCommentedCodeCheckbox = new JBCheckBox("Clean commented-out code (single-line)");
    private final JBCheckBox cleanEmptyLinesCheckbox = new JBCheckBox("Clean excessive empty lines");
    private final JBCheckBox cleanUnusedImportsCheckbox = new JBCheckBox("Clean unused imports");
    private final JBCheckBox cleanUnusedVariablesCheckbox = new JBCheckBox("Clean unused local variables");
    private final JBCheckBox cleanCommentBlocksCheckbox = new JBCheckBox("Clean block comments (/* ... */) (disabled by default)");
    private final JSpinner maxEmptyLinesSpinner = new JSpinner(new SpinnerNumberModel(1, 0, 10, 1));
    private final JComboBox<String> commentAgeCombo = new JComboBox<>(AGE_LABELS);

    public CleanerSettingsComponent() {
        maxEmptyLinesSpinner.setPreferredSize(new Dimension(60, maxEmptyLinesSpinner.getPreferredSize().height));
        commentAgeCombo.setPreferredSize(new Dimension(280, commentAgeCombo.getPreferredSize().height));

        mainPanel = FormBuilder.createFormBuilder()
                .addComponent(cleanCommentedCodeCheckbox)
                .addComponent(cleanEmptyLinesCheckbox)
                .addComponent(cleanUnusedImportsCheckbox)
                .addComponent(cleanUnusedVariablesCheckbox)
                .addComponent(cleanCommentBlocksCheckbox)
                .addSeparator()
                .addLabeledComponent("Max consecutive empty lines:", maxEmptyLinesSpinner)
                .addSeparator()
                .addLabeledComponent("Only remove commented code older than:", commentAgeCombo)
                .addTooltip("Only applies to Git projects. Select \"No limit\" to skip age check.")
                .addComponentFillVertically(new JPanel(), 0)
                .getPanel();
    }

    public @NotNull JPanel getPanel() {
        return mainPanel;
    }

    // --- Getters ---
    public boolean isCleanCommentedCode() { return cleanCommentedCodeCheckbox.isSelected(); }
    public boolean isCleanEmptyLines() { return cleanEmptyLinesCheckbox.isSelected(); }
    public boolean isCleanUnusedImports() { return cleanUnusedImportsCheckbox.isSelected(); }
    public boolean isCleanUnusedVariables() { return cleanUnusedVariablesCheckbox.isSelected(); }
    public boolean isCleanCommentBlocks() { return cleanCommentBlocksCheckbox.isSelected(); }
    public int getMaxEmptyLines() { return (Integer) maxEmptyLinesSpinner.getValue(); }
    public int getCommentAgeDays() {
        int idx = commentAgeCombo.getSelectedIndex();
        return (idx >= 0 && idx < AGE_OPTIONS.length) ? AGE_OPTIONS[idx] : 0;
    }

    // --- Setters (for loading state) ---
    public void setCleanCommentedCode(boolean v) { cleanCommentedCodeCheckbox.setSelected(v); }
    public void setCleanEmptyLines(boolean v) { cleanEmptyLinesCheckbox.setSelected(v); }
    public void setCleanUnusedImports(boolean v) { cleanUnusedImportsCheckbox.setSelected(v); }
    public void setCleanUnusedVariables(boolean v) { cleanUnusedVariablesCheckbox.setSelected(v); }
    public void setCleanCommentBlocks(boolean v) { cleanCommentBlocksCheckbox.setSelected(v); }
    public void setMaxEmptyLines(int v) { maxEmptyLinesSpinner.setValue(v); }
    public void setCommentAgeDays(int days) {
        int idx = 0;
        for (int i = 0; i < AGE_OPTIONS.length; i++) {
            if (AGE_OPTIONS[i] == days) { idx = i; break; }
        }
        commentAgeCombo.setSelectedIndex(idx);
    }
}
