package student.mgt.serviceimpl.notification;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import student.mgt.dao.parent.ParentDao;
import student.mgt.dao.student.StudentDao;
import student.mgt.dao.staff.StaffContactDao;
import student.mgt.dao.user.UserTenantRoleDao;
import student.mgt.dto.notification.NotificationRecipientDto;
import student.mgt.entity.notification.NotificationRecipientType;
import student.mgt.entity.parent.Parent;
import student.mgt.entity.student.Student;
import student.mgt.entity.staff.StaffContact;
import student.mgt.entity.user.UserTenantRole;
import student.mgt.service.notification.NotificationRecipientService;
import student.mgt.util.TenantContextHolder;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class NotificationRecipientServiceImpl
        implements NotificationRecipientService {

    private static final Set<String> ALLOWED_STAFF_ROLES = Set.of(
            "ROLE_TEACHER",
            "ROLE_TRANSPORT_MANAGER"
    );

    private final StudentDao studentDao;
    private final ParentDao parentDao;
    private final StaffContactDao staffContactDao;
    private final UserTenantRoleDao userTenantRoleDao;

    public NotificationRecipientServiceImpl(
            ParentDao parentDao,
            StudentDao studentDao,
            StaffContactDao staffContactDao,
            UserTenantRoleDao userTenantRoleDao
    ) {
        this.parentDao = parentDao;
        this.studentDao = studentDao;
        this.staffContactDao = staffContactDao;
        this.userTenantRoleDao = userTenantRoleDao;
    }

    @Override
    public List<NotificationRecipientDto> findRecipients(
            NotificationRecipientType recipientType
    ) {
        if (recipientType == null) {
            throw new IllegalArgumentException(
                    "Recipient type is required."
            );
        }

        Long tenantId = TenantContextHolder.requireTenantId();

        if (recipientType == NotificationRecipientType.PARENT) {
            return findParentRecipients();
        }

        if (recipientType == NotificationRecipientType.STAFF) {
            return findStaffRecipients(tenantId);
        }

        throw new IllegalArgumentException(
                "Unsupported notification recipient type."
        );
    }

    @Override
    public List<NotificationRecipientDto> findParentRecipientsByStudentIds(
            List<Long> studentIds
    ) {
        if (studentIds == null || studentIds.isEmpty()) {
            throw new IllegalArgumentException(
                    "Select at least one student."
            );
        }

        List<Long> distinctIds = studentIds.stream()
                .filter(id -> id != null && id > 0)
                .distinct()
                .toList();

        if (distinctIds.isEmpty()) {
            throw new IllegalArgumentException(
                    "Select at least one valid student."
            );
        }

        List<Student> students =
                studentDao.findForNotificationsByIds(distinctIds);

        if (students.size() != distinctIds.size()) {
            throw new IllegalArgumentException(
                    "One or more selected students are invalid, inactive, or do not belong to the active school."
            );
        }

        List<NotificationRecipientDto> recipients = new ArrayList<>();

        for (Student student : students) {
            Parent parent = student.getParent();

            if (parent == null) {
                continue;
            }

            String email = normalizeEmail(parent.getEmail());
            String phone = normalizeText(parent.getPhone());

            if (email == null && phone == null) {
                continue;
            }

            String name = normalizeText(parent.getFatherName());

            if (name == null) {
                name = "Parent";
            }

            recipients.add(
                    new NotificationRecipientDto(
                            name,
                            email,
                            phone,
                            NotificationRecipientType.PARENT
                    )
            );
        }

        return recipients;
    }
    private List<NotificationRecipientDto> findParentRecipients() {

        List<NotificationRecipientDto> recipients = new ArrayList<>();

        for (Parent parent : parentDao.findAllForNotifications()) {

            String email = normalizeEmail(parent.getEmail());
            String phone = normalizeText(parent.getPhone());

            if (email == null && phone == null) {
                continue;
            }

            String name = normalizeText(parent.getFatherName());

            if (name == null) {
                name = "Parent";
            }

            recipients.add(
                    new NotificationRecipientDto(
                            name,
                            email,
                            phone,
                            NotificationRecipientType.PARENT
                    )
            );
        }

        return recipients;
    }

    private List<NotificationRecipientDto> findStaffRecipients(
            Long tenantId
    ) {
        List<NotificationRecipientDto> recipients = new ArrayList<>();

        for (StaffContact contact : staffContactDao.findActiveContacts()) {

            if (contact.getTenant() == null
                    || !tenantId.equals(contact.getTenant().getId())
                    || contact.getUser() == null
                    || !contact.getUser().isEnabled()) {
                continue;
            }

            List<UserTenantRole> memberships =
                    userTenantRoleDao.findByUserIdAndTenantId(
                            contact.getUser().getId(),
                            tenantId
                    );

            boolean eligible = memberships.stream().anyMatch(
                    membership ->
                            membership.isActive()
                                    && membership.getTenant() != null
                                    && tenantId.equals(
                                            membership.getTenant().getId()
                                    )
                                    && membership.getRole() != null
                                    && membership.getRole().isActive()
                                    && ALLOWED_STAFF_ROLES.contains(
                                            membership.getRole().getRoleName()
                                    )
            );

            if (!eligible) {
                continue;
            }

            String email = normalizeEmail(contact.getEmail());
            String phone = normalizeText(contact.getPhone());

            if (email == null && phone == null) {
                continue;
            }

            recipients.add(
                    new NotificationRecipientDto(
                            contact.getFullName(),
                            email,
                            phone,
                            NotificationRecipientType.STAFF
                    )
            );
        }

        return recipients;
    }

    private String normalizeEmail(String value) {
        String normalized = normalizeText(value);
        return normalized == null
                ? null
                : normalized.toLowerCase(Locale.ROOT);
    }

    private String normalizeText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}