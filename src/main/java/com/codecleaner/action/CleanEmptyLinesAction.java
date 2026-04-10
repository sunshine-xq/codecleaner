package com.codecleaner.action;

import com.codecleaner.service.CodeCleanerService;
import com.codecleaner.settings.CleanerSettings;
import com.intellij.notification.NotificationGroupManager;
import com.intellij.notification.NotificationType;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiFile;
import org.jetbrains.annotations.NotNull;

/**
 * Remove excessive empty lines only.
 */
public class CleanEmptyLinesAction extends AnAction {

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
        int maxLines = CleanerSettings.getInstance().getMaxEmptyLines();
        WriteCommandAction.runWriteCommandAction(project, "Clean Empty Lines", null, () -> {
            int count = service.cleanEmptyLines(file, project, maxLines);
            notify(project, count, "empty lines");
        });
    }

    @Override
    public void update(@NotNull AnActionEvent e) {
        e.getPresentation().setEnabledAndVisible(e.getProject() != null);
    }

    private void notify(Project project, int count, String what) {
        String msg = count > 0
                ? "Removed " + count + " " + what + "."
                : "No excessive " + what + " found.";
        NotificationGroupManager.getInstance()
                .getNotificationGroup("CodeCleaner.Notification")
                .createNotification("Code Cleaner", msg, NotificationType.INFORMATION)
                .notify(project);
    }
}
