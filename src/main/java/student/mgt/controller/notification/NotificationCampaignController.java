package student.mgt.controller.notification;

import jakarta.validation.Valid;

import java.security.Principal;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Value;
import student.mgt.dto.notification.NotificationSendCommand;
import student.mgt.dto.notification.NotificationSendResult;
import student.mgt.entity.notification.NotificationChannel;
import student.mgt.serviceimpl.notification.BrevoEmailSender;
import student.mgt.util.TenantContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import student.mgt.dao.student.StudentDao;
import student.mgt.dao.notification.NotificationDao;
import student.mgt.dao.notification.NotificationDeliveryDao;
import student.mgt.dto.notification.NotificationCampaignForm;
import student.mgt.entity.notification.Notification;
import student.mgt.entity.student.Student;
import student.mgt.service.notification.NotificationCampaignService;

@Controller
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
@RequestMapping("/notifications")
public class NotificationCampaignController {

    private final StudentDao studentDao;
    private final NotificationCampaignService campaignService;
    private final NotificationDao notificationDao;
    private final NotificationDeliveryDao deliveryDao;
    private final BrevoEmailSender emailSender;
    private final boolean testEmailEnabled;
    private static final String TEST_EMAIL_RECIPIENT = "aniketshendge50@gmail.com";

    public NotificationCampaignController(
            NotificationCampaignService campaignService,
            StudentDao studentDao,
            NotificationDao notificationDao,
            NotificationDeliveryDao deliveryDao,
            BrevoEmailSender emailSender,
            @Value("${app.notifications.test-send.enabled:false}") boolean testEmailEnabled) {

        this.campaignService = campaignService;
        this.studentDao = studentDao;
        this.notificationDao = notificationDao;
        this.deliveryDao = deliveryDao;
        this.emailSender = emailSender;
        this.testEmailEnabled = testEmailEnabled;
    }

    @GetMapping
    public String showNotifications(Model model) {

        model.addAttribute("testEmailEnabled", testEmailEnabled);

        model.addAttribute(
                "campaignForm",
                new NotificationCampaignForm()
        );

        loadStudents(model);

        loadNotifications(model);

        return "notifications/notifications";
    }

    @PostMapping("/create")
    public String createCampaign(
            @Valid @ModelAttribute("campaignForm")
            NotificationCampaignForm form,
            BindingResult bindingResult,
            Model model,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            model.addAttribute("testEmailEnabled", testEmailEnabled);
            loadStudents(model);
            loadNotifications(model);
            return "notifications/notifications";
        }

        try {
            if (principal == null) {
                throw new IllegalArgumentException(
                        "Authenticated user is required."
                );
            }

            campaignService.createCampaign(
                    form,
                    principal.getName()
            );

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Notification campaign created. Deliveries have been queued."
            );

            return "redirect:/notifications";

        } catch (RuntimeException ex) {

            model.addAttribute("errorMessage", ex.getMessage());
            loadStudents(model);
            loadNotifications(model);

            return "notifications/notifications";
        }
    }

    @PostMapping("/test-email")
    public String sendTestEmail(RedirectAttributes redirectAttributes) {

        if (!testEmailEnabled) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Test email is disabled in application configuration."
            );
            return "redirect:/notifications";
        }

        try {
            Long tenantId = TenantContextHolder.requireTenantId();

            NotificationSendCommand command = new NotificationSendCommand(
                    tenantId,
                    1L,
                    NotificationChannel.EMAIL,
                    "SchoolTrack Test",
                    TEST_EMAIL_RECIPIENT,
                    null,
                    "SchoolTrack - Email Configuration Test",
                    "This is a test email from SchoolTrack. If you received it, the Brevo SMTP connection is working.",
                    java.util.Map.of()
            );

            NotificationSendResult result = emailSender.send(command);

            if (result.status() == student.mgt.entity.notification.DeliveryStatus.SENT) {
                redirectAttributes.addFlashAttribute(
                        "successMessage",
                        "Brevo accepted the test email for " + TEST_EMAIL_RECIPIENT
                                + ". Please check the inbox and spam folder."
                );
            } else {
                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        "Test email result: " + result.status()
                                + ". " + (result.errorMessage() == null
                                ? "Please review the SMTP configuration."
                                : result.errorMessage())
                );
            }

        } catch (RuntimeException ex) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Test email could not be initiated. Check the active school and email configuration."
            );
        }

        return "redirect:/notifications";
    }
    @GetMapping("/{id}")
    public String showCampaignDetails(
            @PathVariable Long id,
            Model model,
            RedirectAttributes redirectAttributes) {

        Notification notification = notificationDao.findById(id)
                .orElse(null);

        if (notification == null) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Notification campaign not found."
            );
            return "redirect:/notifications";
        }

        model.addAttribute("notification", notification);
        model.addAttribute(
                "deliveries",
                deliveryDao.findByNotificationId(id)
        );

        return "notifications/details";
    }

    private void loadStudents(Model model) {
        model.addAttribute(
                "students",
                studentDao.findActiveForNotifications()
        );
    }
    private void loadNotifications(Model model) {

        model.addAttribute(
                "notifications",
                notificationDao.findRecent(50)
        );
    }
}