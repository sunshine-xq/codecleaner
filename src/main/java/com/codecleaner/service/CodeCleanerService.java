package com.codecleaner.service;

import com.codecleaner.settings.CleanerSettings;
import com.intellij.lang.java.JavaLanguage;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.*;
import com.intellij.psi.search.searches.ReferencesSearch;
import com.intellij.psi.util.PsiTreeUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * Core service that performs all code cleaning operations.
 * Uses direct git blame process for age filtering (avoids EDT and HEAD-only issues).
 */
public class CodeCleanerService {

    private static final Logger LOG = Logger.getInstance(CodeCleanerService.class);

    /** Pattern for single-line commented-out code: // int x = 5; */
    private static final Pattern CODE_PATTERN = Pattern.compile(
            "^\\s*//.*(" +
                    "(?:int|long|double|float|boolean|char|byte|short|String)\\s+\\w+" +
                    "|(?:public|private|protected|static|final|abstract|synchronized)\\s+" +
                    "|return\\s+" +
                    "|(?:if|for|while|switch|try|catch)\\s*\\(" +
                    "|new\\s+\\w+" +
                    "|import\\s+" +
                    "|System\\.(out|err)\\.print" +
                    "|\\.\\w+\\s*\\(" +
                    "|\\w+\\.\\w+\\s*;" +
                    ")"
    );

    /** Pattern for commented-out code inside block comments. */
    private static final Pattern BLOCK_CODE_PATTERN = Pattern.compile(
            "(?:if|for|while|switch|try|catch)\\s*\\(" +
            "|\\breturn\\s*[;{]" +
            "|\\bnew\\s+\\w+" +
            "|\\b(?:int|long|double|float|boolean|char|byte|short|String)\\s+\\w+" +
            "|\\b\\w+\\s*\\.\\s*\\w+\\s*\\(" +
            "|\\b\\w+\\s*=\\s*[^=]"
    );

    // --- Git Blame (runs on background thread, annotates working copy) ---

    /**
     * Run git blame --line-porcelain on the working copy and collect timestamps per line.
     * Returns empty map if not a git repo or git fails (non-git projects skip age filtering).
     * MUST be called on background thread.
     */
    public Map<Integer, Long> loadBlameTimestamps(@NotNull PsiFile file, @NotNull Project project) {
        Map<Integer, Long> timestamps = new HashMap<>();
        VirtualFile vFile = file.getVirtualFile();
        if (vFile == null) return timestamps;

        try {
            String filePath = vFile.getPath();
            String workDir = project.getBasePath();

            ProcessBuilder pb = new ProcessBuilder("git", "blame", "--line-porcelain", "--", filePath);
            pb.directory(new File(workDir));
            pb.redirectErrorStream(true);
            Process process = pb.start();

            int lineNumber = 0;
            long pendingTimestamp = 0;
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("author-time ")) {
                    pendingTimestamp = Long.parseLong(line.substring("author-time ".length())) * 1000L;
                } else if (line.startsWith("\t")) {
                    timestamps.put(lineNumber, pendingTimestamp);
                    lineNumber++;
                }
            }

            process.waitFor(30, TimeUnit.SECONDS);
            process.destroy();
        } catch (Exception e) {
            LOG.debug("Failed to run git blame for " + vFile.getName(), e);
        }

        return timestamps;
    }

    // --- Clean All ---

    public @NotNull String cleanAll(@NotNull PsiFile file, @NotNull Project project,
                                    @Nullable Map<Integer, Long> blameTimestamps) {
        CleanerSettings settings = CleanerSettings.getInstance();
        List<String> results = new ArrayList<>();

        WriteCommandAction.runWriteCommandAction(project, "Code Cleaner", null, () -> {
            if (settings.isCleanCommentedCode()) {
                int count = cleanCommentedCode(file, project, settings.getCommentAgeDays(), blameTimestamps);
                if (count > 0) results.add("commented code: " + count);
            }
            if (settings.isCleanCommentBlocks()) {
                int count = cleanCommentBlocks(file, project, settings.getCommentAgeDays(), blameTimestamps);
                if (count > 0) results.add("block comments: " + count);
            }
            if (settings.isCleanUnusedImports()) {
                int count = cleanUnusedImports(file, project);
                if (count > 0) results.add("unused imports: " + count);
            }
            if (settings.isCleanUnusedVariables()) {
                int count = cleanUnusedVariables(file, project);
                if (count > 0) results.add("unused variables: " + count);
            }

            Document doc = PsiDocumentManager.getInstance(project).getDocument(file);
            if (doc != null) {
                PsiDocumentManager.getInstance(project).doPostponedOperationsAndUnblockDocument(doc);
            }

            if (settings.isCleanEmptyLines()) {
                int count = cleanEmptyLines(file, project, settings.getMaxEmptyLines());
                if (count > 0) results.add("empty lines: " + count);
            }
        });

        if (results.isEmpty()) {
            return "No changes needed. Code is already clean.";
        }
        return "Cleaned: " + String.join(", ", results);
    }

    // --- Individual Cleaners ---

    /**
     * Remove commented-out code: both single-line and block comments that look like code.
     * Consecutive single-line comments are grouped — if any line in a group matches code,
     * the entire group is removed (avoids leaving fragments like stray // or // } lines).
     */
    public int cleanCommentedCode(@NotNull PsiFile file, @NotNull Project project,
                                  int commentAgeDays, @Nullable Map<Integer, Long> blameTimestamps) {
        if (!isJavaFile(file)) return 0;

        Document document = PsiDocumentManager.getInstance(project).getDocument(file);
        if (document == null) return 0;

        List<PsiComment> toRemove = new ArrayList<>();

        // --- Handle single-line comments: group consecutive, remove entire groups ---
        List<PsiComment> allLineComments = new ArrayList<>();
        for (PsiComment comment : PsiTreeUtil.findChildrenOfType(file, PsiComment.class)) {
            if (comment.isValid() && comment.getTokenType() == JavaTokenType.END_OF_LINE_COMMENT) {
                allLineComments.add(comment);
            }
        }
        allLineComments.sort(Comparator.comparingInt(PsiElement::getTextOffset));

        List<List<PsiComment>> blocks = groupConsecutiveComments(allLineComments, document);
        for (List<PsiComment> block : blocks) {
            boolean blockHasCode = false;
            boolean blockOldEnough = false;
            boolean hasCommentedJavadoc = false;
            int codeLineCount = 0;
            for (PsiComment comment : block) {
                if (CODE_PATTERN.matcher(comment.getText()).find()) {
                    codeLineCount++;
                    blockHasCode = true;
                    if (isOldEnough(comment, blameTimestamps, document, commentAgeDays)) {
                        blockOldEnough = true;
                    }
                }
                if (isCommentedJavadocLine(comment)) {
                    hasCommentedJavadoc = true;
                }
            }
            if (!blockHasCode || !blockOldEnough) continue;

            if (hasCommentedJavadoc || codeLineCount >= 3) {
                // Large commented-out code block or block with Javadoc — remove entire block
                toRemove.addAll(block);
            } else {
                // Small block (1-2 code lines) — remove code + structural, keep text comments
                for (PsiComment comment : block) {
                    if (CODE_PATTERN.matcher(comment.getText()).find()) {
                        toRemove.add(comment);
                    } else if (isStructuralCommentLine(comment)) {
                        toRemove.add(comment);
                    }
                }
            }
        }

        // --- Handle block comments individually ---
        for (PsiComment comment : PsiTreeUtil.findChildrenOfType(file, PsiComment.class)) {
            if (!comment.isValid()) continue;
            if (comment.getTokenType() == JavaTokenType.C_STYLE_COMMENT && !isJavadoc(comment)) {
                String text = comment.getText();
                String content = text.substring(2, Math.max(2, text.length() - 2));
                if (BLOCK_CODE_PATTERN.matcher(content).find()) {
                    if (isOldEnough(comment, blameTimestamps, document, commentAgeDays)) {
                        toRemove.add(comment);
                    }
                }
            }
        }

        for (int i = toRemove.size() - 1; i >= 0; i--) {
            deleteElementAndCleanLine(toRemove.get(i));
        }
        return toRemove.size();
    }

    /**
     * Remove ALL block comments except Javadoc.
     */
    public int cleanCommentBlocks(@NotNull PsiFile file, @NotNull Project project,
                                  int commentAgeDays, @Nullable Map<Integer, Long> blameTimestamps) {
        if (!isJavaFile(file)) return 0;

        Document document = PsiDocumentManager.getInstance(project).getDocument(file);

        List<PsiComment> toRemove = new ArrayList<>();
        for (PsiComment comment : PsiTreeUtil.findChildrenOfType(file, PsiComment.class)) {
            if (!comment.isValid()) continue;
            if (comment.getTokenType() == JavaTokenType.C_STYLE_COMMENT && !isJavadoc(comment)) {
                if (isOldEnough(comment, blameTimestamps, document, commentAgeDays)) {
                    toRemove.add(comment);
                }
            }
        }

        for (int i = toRemove.size() - 1; i >= 0; i--) {
            deleteElementAndCleanLine(toRemove.get(i));
        }
        return toRemove.size();
    }

    public int cleanEmptyLines(@NotNull PsiFile file, @NotNull Project project, int maxEmptyLines) {
        Document document = PsiDocumentManager.getInstance(project).getDocument(file);
        if (document == null) return 0;

        int removed = 0;
        int lineCount = document.getLineCount();

        for (int i = lineCount - 1; i >= 0; i--) {
            int consecutiveEmpty = 0;
            int j = i;
            while (j >= 0 && isLineBlank(document, j)) {
                consecutiveEmpty++;
                j--;
            }
            if (consecutiveEmpty > maxEmptyLines) {
                int startLine = j + 1;
                int linesToDelete = consecutiveEmpty - maxEmptyLines;
                int startOffset = document.getLineStartOffset(startLine);
                int endOffset = document.getLineStartOffset(startLine + linesToDelete);
                document.deleteString(startOffset, endOffset);
                removed += linesToDelete;
                i = j + 1;
            }
        }

        PsiDocumentManager.getInstance(project).commitDocument(document);
        return removed;
    }

    public int cleanUnusedImports(@NotNull PsiFile file, @NotNull Project project) {
        if (!isJavaFile(file)) return 0;
        PsiJavaFile javaFile = (PsiJavaFile) file;

        PsiImportList importList = javaFile.getImportList();
        if (importList == null) return 0;

        int before = importList.getImportStatements().length;

        try {
            com.intellij.psi.codeStyle.JavaCodeStyleManager styleManager =
                    com.intellij.psi.codeStyle.JavaCodeStyleManager.getInstance(project);
            styleManager.removeRedundantImports(javaFile);
        } catch (Exception e) {
            LOG.warn("Failed to remove unused imports", e);
        }

        int after = importList.getImportStatements().length;
        return before - after;
    }

    public int cleanUnusedVariables(@NotNull PsiFile file, @NotNull Project project) {
        if (!isJavaFile(file)) return 0;

        List<PsiLocalVariable> toRemove = new ArrayList<>();
        for (PsiLocalVariable variable : PsiTreeUtil.findChildrenOfType(file, PsiLocalVariable.class)) {
            if (isInsideComment(variable)) continue;
            if (ReferencesSearch.search(variable).findFirst() == null) {
                toRemove.add(variable);
            }
        }

        for (int i = toRemove.size() - 1; i >= 0; i--) {
            PsiLocalVariable variable = toRemove.get(i);
            if (!variable.isValid()) continue;
            PsiElement parent = variable.getParent();
            if (parent instanceof PsiDeclarationStatement decl) {
                if (decl.getDeclaredElements().length == 1) {
                    deleteElementAndCleanLine(decl);
                } else {
                    variable.delete();
                }
            } else {
                variable.delete();
            }
        }
        return toRemove.size();
    }

    // --- Age filtering ---

    /**
     * Check if a comment is old enough to remove based on git blame timestamps.
     * - commentAgeDays <= 0: no filtering → true
     * - No blame data (non-git project): skip filtering → true
     * - Line not in blame data: new/uncommitted → false
     * - Epoch-0 timestamp: uncommitted line → false
     * - Valid timestamp: compare with threshold
     */
    private boolean isOldEnough(@NotNull PsiComment comment,
                                @Nullable Map<Integer, Long> blameTimestamps,
                                @Nullable Document document,
                                int commentAgeDays) {
        if (commentAgeDays <= 0) return true;
        if (blameTimestamps == null || blameTimestamps.isEmpty() || document == null) return true;

        int offset = comment.getTextOffset();
        int lineNumber = document.getLineNumber(offset);

        Long timestamp = blameTimestamps.get(lineNumber);
        // Line not in blame output = new/uncommitted line
        if (timestamp == null) return false;
        // author-time 0 = uncommitted line
        if (timestamp < 86400000L) return false;

        long thresholdMs = System.currentTimeMillis() - (long) commentAgeDays * 24 * 60 * 60 * 1000L;
        return timestamp < thresholdMs;
    }

    // --- Helpers ---

    /**
     * Group consecutive single-line comments into blocks.
     * Two comments are "consecutive" if only whitespace (spaces, newlines) separates them.
     */
    private List<List<PsiComment>> groupConsecutiveComments(List<PsiComment> comments, Document document) {
        List<List<PsiComment>> blocks = new ArrayList<>();
        if (comments.isEmpty()) return blocks;

        List<PsiComment> currentBlock = new ArrayList<>();
        currentBlock.add(comments.get(0));

        for (int i = 1; i < comments.size(); i++) {
            PsiComment prev = comments.get(i - 1);
            PsiComment curr = comments.get(i);

            int prevEnd = prev.getTextOffset() + prev.getTextLength();
            int currStart = curr.getTextOffset();
            String between = document.getText().substring(prevEnd, currStart);

            if (between.trim().isEmpty()) {
                currentBlock.add(curr);
            } else {
                blocks.add(new ArrayList<>(currentBlock));
                currentBlock = new ArrayList<>();
                currentBlock.add(curr);
            }
        }
        blocks.add(currentBlock);
        return blocks;
    }

    /**
     * A "structural" comment line has no letters or digits — only symbols like { } ( ) ; etc.
     * Examples: "//", "// }", "// {", "// );"
     * Non-examples: "// 保存查询主条件", "// int x = 5;", "// This is a note"
     */
    private boolean isStructuralCommentLine(PsiComment comment) {
        String content = comment.getText().substring(2).trim();
        if (content.isEmpty()) return true;
        for (char c : content.toCharArray()) {
            if (Character.isLetterOrDigit(c)) return false;
        }
        return true;
    }

    /**
     * Detect commented-out Javadoc lines.
     */
    private boolean isCommentedJavadocLine(PsiComment comment) {
        String content = comment.getText().substring(2).trim();
        return content.startsWith("/**") || content.endsWith("*/") ||
               content.equals("*") || content.startsWith("* ");
    }

    private boolean isJavaFile(@NotNull PsiFile file) {
        return file.getLanguage() == JavaLanguage.INSTANCE || file instanceof PsiJavaFile;
    }

    private boolean isJavadoc(@NotNull PsiComment comment) {
        return comment.getText().startsWith("/**");
    }

    private boolean isInsideComment(@NotNull PsiElement element) {
        PsiElement parent = element.getParent();
        while (parent != null) {
            if (parent instanceof PsiComment) return true;
            parent = parent.getParent();
        }
        return false;
    }

    private boolean isLineBlank(@NotNull Document document, int line) {
        if (line < 0 || line >= document.getLineCount()) return false;
        int start = document.getLineStartOffset(line);
        int end = document.getLineEndOffset(line);
        String text = document.getText().substring(start, end).trim();
        return text.isEmpty();
    }

    private void deleteElementAndCleanLine(@NotNull PsiElement element) {
        if (element.isValid()) {
            element.delete();
        }
    }
}
