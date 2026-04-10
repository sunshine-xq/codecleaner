package com.codecleaner.action;

import com.codecleaner.service.CodeCleanerService;
import com.intellij.notification.NotificationGroupManager;
import com.intellij.notification.NotificationType;
import com.intellij.openapi.actionSystem.*;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiFile;
import org.jetbrains.annotations.NotNull;

/**
 * Remove unused local variables only.
 */
public class CleanUnusedVariablesAction extends AnAction {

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
        WriteCommandAction.runWriteCommandAction(project, "Clean Unused Variables", null, () -> {
            int count = service.cleanUnusedVariables(file, project);
            notify(project, count, "unused variables");
        });
    }

    @Override
    public void update(@NotNull AnActionEvent e) {
        e.getPresentation().setEnabledAndVisible(e.getProject() != null);
    }

    private void notify(Project project, int count, String what) {
        String msg = count > 0
                ? "Removed " + count + " " + what + "."
                : "No " + what + " found.";
        NotificationGroupManager.getInstance()
                .getNotificationGroup("CodeCleaner.Notification")
                .createNotification("Code Cleaner", msg, NotificationType.INFORMATION)
                .notify(project);
    }
}
