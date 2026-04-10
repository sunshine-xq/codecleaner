package com.codecleaner.action;

import com.codecleaner.service.CodeCleanerService;
import com.codecleaner.settings.CleanerSettings;
import com.intellij.notification.NotificationGroupManager;
import com.intellij.notification.NotificationType;
import com.intellij.openapi.actionSystem.*;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.openapi.progress.Task;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiFile;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * Remove block comments only (preserves Javadoc).
 */
public class CleanCommentBlocksAction extends AnAction {

    @Override
    public @NotNull ActionUpdateThread getActionUpdateThread() {
        return ActionUpdateThread.EDT;
    }

    @Override
    public void actionPerformed(@NotNull AnActionEvent e) {
        Project project = e.getProject();
        PsiFile file = e.getData(CommonDataKeys.PSI_FILE);
        if (project == null || file == null) return;

        CodeCleanerService service = new CodeCleanerService();
        int ageDays = CleanerSettings.getInstance().getCommentAgeDays();

        new Task.Backgroundable(project, "Clean Comment Blocks", true) {
            private Map<Integer, Long> timestamps;

            @Override
            public void run(@NotNull ProgressIndicator indicator) {
                indicator.setIndeterminate(true);
                timestamps = service.loadBlameTimestamps(file, project);
            }

            @Override
            public void onSuccess() {
                WriteCommandAction.runWriteCommandAction(project, "Clean Comment Blocks", null, () -> {
                    int count = service.cleanCommentBlocks(file, project, ageDays, timestamps);
                    showNotification(project, count, "block comments");
                });
            }
        }.queue();
    }

    @Override
    public void update(@NotNull AnActionEvent e) {
        e.getPresentation().setEnabledAndVisible(e.getProject() != null);
    }

    private void showNotification(Project project, int count, String what) {
        String msg = count > 0
                ? "Removed " + count + " " + what + "."
                : "No " + what + " found.";
        NotificationGroupManager.getInstance()
                .getNotificationGroup("CodeCleaner.Notification")
                .createNotification("Code Cleaner", msg, NotificationType.INFORMATION)
                .notify(project);
    }
}
