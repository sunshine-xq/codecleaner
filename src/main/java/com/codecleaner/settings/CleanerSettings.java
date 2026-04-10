package com.codecleaner.settings;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.components.State;
import com.intellij.openapi.components.Storage;
import org.jetbrains.annotations.NotNull;

/**
 * Plugin persistent settings.
 * Stored in: idea.config.path/options/code-cleaner.xml
 */
@State(
        name = "com.codecleaner.settings.CleanerSettings",
        storages = @Storage("code-cleaner.xml")
)
public class CleanerSettings implements PersistentStateComponent<CleanerSettings.State> {

    public static class State {
        public boolean cleanCommentedCode = true;
        public boolean cleanEmptyLines = true;
        public boolean cleanUnusedImports = true;
        public boolean cleanUnusedVariables = true;
        public boolean cleanCommentBlocks = false;
        public int maxEmptyLines = 1;
        /** Comment age threshold in days. 0 = no age filtering (clean all). */
        public int commentAgeDays = 0;
    }

    private State state = new State();

    public static @NotNull CleanerSettings getInstance() {
        return ApplicationManager.getApplication().getService(CleanerSettings.class);
    }

    @Override
    public @NotNull State getState() {
        return state;
    }

    @Override
    public void loadState(@NotNull State state) {
        this.state = state;
    }

    // --- Getters ---
    public boolean isCleanCommentedCode() { return state.cleanCommentedCode; }
    public boolean isCleanEmptyLines() { return state.cleanEmptyLines; }
    public boolean isCleanUnusedImports() { return state.cleanUnusedImports; }
    public boolean isCleanUnusedVariables() { return state.cleanUnusedVariables; }
    public boolean isCleanCommentBlocks() { return state.cleanCommentBlocks; }
    public int getMaxEmptyLines() { return state.maxEmptyLines; }
    public int getCommentAgeDays() { return state.commentAgeDays; }

    // --- Setters ---
    public void setCleanCommentedCode(boolean v) { state.cleanCommentedCode = v; }
    public void setCleanEmptyLines(boolean v) { state.cleanEmptyLines = v; }
    public void setCleanUnusedImports(boolean v) { state.cleanUnusedImports = v; }
    public void setCleanUnusedVariables(boolean v) { state.cleanUnusedVariables = v; }
    public void setCleanCommentBlocks(boolean v) { state.cleanCommentBlocks = v; }
    public void setMaxEmptyLines(int v) { state.maxEmptyLines = v; }
    public void setCommentAgeDays(int v) { state.commentAgeDays = v; }
}
