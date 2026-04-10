package com.codecleaner.action;

import com.codecleaner.service.CodeCleanerService;
import com.intellij.notification.NotificationGroupManager;
import com.intellij.notification.NotificationType;
import com.intellij.openapi.actionSystem.*;
import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.openapi.progress.Task;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiFile;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * Main action: runs all enabled cleanings based on user settings.
 * Triggered from Edit > Code Cleaner > Clean Code or Ctrl+Alt+K.
 */
public class CleanCodeAction extends AnAction {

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

        new Task.Backgroundable(project, "Code Cleaner", true) {
            private Map<Integer, Long> timestamps;

            @Override
            public void run(@NotNull ProgressIndicator indicator) {
                indicator.setIndeterminate(true);
                timestamps = service.loadBlameTimestamps(file, project);
            }

            @Override
            public void onSuccess() {
                String result = service.cleanAll(file, project, timestamps);
                NotificationGroupManager.getInstance()
                        .getNotificationGroup("CodeCleaner.Notification")
                        .createNotification("Code Cleaner", result, NotificationType.INFORMATION)
                        .notify(project);
            }
        }.queue();
    }

    @Override
    public void update(@NotNull AnActionEvent e) {
        e.getPresentation().setEnabledAndVisible(e.getProject() != null);
    }
}
