package com.codecleaner.settings;

import com.intellij.openapi.options.Configurable;
import org.jetbrains.annotations.Nls;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;

/**
 * Registers the settings panel under Settings > Tools > Code Cleaner.
 */
public class CleanerConfigurable implements Configurable {

    private CleanerSettingsComponent component;

    @Nls(capitalization = Nls.Capitalization.Title)
    @Override
    public String getDisplayName() {
        return "Code Cleaner";
    }

    @Override
    public @Nullable JComponent createComponent() {
        component = new CleanerSettingsComponent();
        return component.getPanel();
    }

    @Override
    public boolean isModified() {
        CleanerSettings settings = CleanerSettings.getInstance();
        return component.isCleanCommentedCode() != settings.isCleanCommentedCode()
                || component.isCleanEmptyLines() != settings.isCleanEmptyLines()
                || component.isCleanUnusedImports() != settings.isCleanUnusedImports()
                || component.isCleanUnusedVariables() != settings.isCleanUnusedVariables()
                || component.isCleanCommentBlocks() != settings.isCleanCommentBlocks()
                || component.getMaxEmptyLines() != settings.getMaxEmptyLines()
                || component.getCommentAgeDays() != settings.getCommentAgeDays();
    }

    @Override
    public void apply() {
        CleanerSettings settings = CleanerSettings.getInstance();
        settings.setCleanCommentedCode(component.isCleanCommentedCode());
        settings.setCleanEmptyLines(component.isCleanEmptyLines());
        settings.setCleanUnusedImports(component.isCleanUnusedImports());
        settings.setCleanUnusedVariables(component.isCleanUnusedVariables());
        settings.setCleanCommentBlocks(component.isCleanCommentBlocks());
        settings.setMaxEmptyLines(component.getMaxEmptyLines());
        settings.setCommentAgeDays(component.getCommentAgeDays());
    }

    @Override
    public void reset() {
        CleanerSettings settings = CleanerSettings.getInstance();
        component.setCleanCommentedCode(settings.isCleanCommentedCode());
        component.setCleanEmptyLines(settings.isCleanEmptyLines());
        component.setCleanUnusedImports(settings.isCleanUnusedImports());
        component.setCleanUnusedVariables(settings.isCleanUnusedVariables());
        component.setCleanCommentBlocks(settings.isCleanCommentBlocks());
        component.setMaxEmptyLines(settings.getMaxEmptyLines());
        component.setCommentAgeDays(settings.getCommentAgeDays());
    }

    @Override
    public void disposeUIResources() {
        component = null;
    }
}
