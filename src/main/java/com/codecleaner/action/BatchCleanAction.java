package com.codecleaner.action;

import com.codecleaner.service.CodeCleanerService;
import com.codecleaner.settings.CleanerSettings;
import com.intellij.notification.NotificationGroupManager;
import com.intellij.notification.NotificationType;
import com.intellij.openapi.actionSystem.*;
import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.openapi.progress.Task;
import com.intellij.openapi.project.DumbAware;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.psi.PsiDocumentManager;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiManager;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Batch clean all Java files under a selected directory.
 */
public class BatchCleanAction extends AnAction implements DumbAware {

    private static final Logger LOG = Logger.getInstance(BatchCleanAction.class);

    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.EDT;
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        if (project == null) return;

        VirtualFile[] selectedFiles = e.getData(CommonDataKeys.VIRTUAL_FILE_ARRAY);
        if (selectedFiles == null || selectedFiles.length == 0) return;

        PsiManager psiManager = PsiManager.getInstance(project);
        CodeCleanerService service = new CodeCleanerService();
        CleanerSettings settings = CleanerSettings.getInstance();

        new Task.Backgroundable(project, "Batch Clean", true) {
            private final List<PsiFile> javaFiles = new ArrayList<>();
            private final List<Map<Integer, Long>> blameData = new ArrayList<>();

            @Override
            public void run(@NotNull ProgressIndicator indicator) {
                // Collect Java files under read action (PSI access requires read permission)
                final List<PsiFile> collected = new ArrayList<>();
                ReadAction.run(() -> {
                    for (VirtualFile vf : selectedFiles) {
                        if (indicator.isCanceled()) return;
                        collectJavaFiles(vf, psiManager, collected, indicator);
                    }
                });
                javaFiles.addAll(collected);

                // Load blame timestamps (git process, no read action needed)
                for (PsiFile psiFile : javaFiles) {
                    if (indicator.isCanceled()) return;
                    blameData.add(service.loadBlameTimestamps(psiFile, project));
                }
            }

            @Override
            public void onSuccess() {
                int totalCleaned = 0;

                for (int i = 0; i < javaFiles.size(); i++) {
                    PsiFile psiFile = javaFiles.get(i);
                    Map<Integer, Long> timestamps = blameData.get(i);
                    try {
                        String before = psiFile.getText();
                        WriteCommandAction.runWriteCommandAction(project, "Batch Clean", null, () -> {
                            if (settings.isCleanCommentedCode()) {
                                service.cleanCommentedCode(psiFile, project, settings.getCommentAgeDays(), timestamps);
                            }
                            if (settings.isCleanCommentBlocks()) {
                                service.cleanCommentBlocks(psiFile, project, settings.getCommentAgeDays(), timestamps);
                            }
                            if (settings.isCleanUnusedImports()) {
                                service.cleanUnusedImports(psiFile, project);
                            }
                            if (settings.isCleanUnusedVariables()) {
                                service.cleanUnusedVariables(psiFile, project);
                            }

                            Document doc = PsiDocumentManager.getInstance(project).getDocument(psiFile);
                            if (doc != null) {
                                PsiDocumentManager.getInstance(project).doPostponedOperationsAndUnblockDocument(doc);
                            }

                            if (settings.isCleanEmptyLines()) {
                                service.cleanEmptyLines(psiFile, project, settings.getMaxEmptyLines());
                            }
                        });
                        if (!before.equals(psiFile.getText())) {
                            totalCleaned++;
                        }
                    } catch (Exception ex) {
                        LOG.warn("Failed to process file: " + psiFile.getName(), ex);
                    }
                }

                String msg = totalCleaned > 0
                        ? "Scanned " + javaFiles.size() + " files, cleaned " + totalCleaned + " items."
                        : "Scanned " + javaFiles.size() + " files. No changes needed.";

                NotificationGroupManager.getInstance()
                        .getNotificationGroup("CodeCleaner.Notification")
                        .createNotification("Code Cleaner", msg, NotificationType.INFORMATION)
                        .notify(project);
            }

            private void collectJavaFiles(VirtualFile vf, PsiManager psiManager,
                                          List<PsiFile> result, ProgressIndicator indicator) {
                if (indicator.isCanceled()) return;
                if (vf.isDirectory()) {
                    for (VirtualFile child : vf.getChildren()) {
                        collectJavaFiles(child, psiManager, result, indicator);
                    }
                } else if ("java".equalsIgnoreCase(vf.getExtension())) {
                    PsiFile psiFile = psiManager.findFile(vf);
                    if (psiFile != null) {
                        result.add(psiFile);
                    }
                }
            }
        }.queue();
    }

    @Override
    public void update(@NotNull AnActionEvent e) {
        e.getPresentation().setEnabledAndVisible(e.getProject() != null);
    }
}
