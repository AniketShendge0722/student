package student.mgt.serviceimpl.staff;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import student.mgt.dao.staff.StaffContactDao;
import student.mgt.dao.user.AppUserDao;
import student.mgt.dao.user.UserTenantRoleDao;
import student.mgt.dto.staff.StaffContactForm;
import student.mgt.entity.staff.StaffContact;
import student.mgt.entity.user.AppUser;
import student.mgt.entity.user.UserTenantRole;
import student.mgt.service.staff.StaffContactService;
import student.mgt.util.TenantContextHolder;


import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

@Service
@Transactional
public class StaffContactServiceImpl implements StaffContactService {

    private static final Set<String> ALLOWED_STAFF_ROLES = Set.of(
            "ROLE_TEACHER",
            "ROLE_TRANSPORT_MANAGER"
    );

    private final StaffContactDao staffContactDao;
    private final AppUserDao appUserDao;
    private final UserTenantRoleDao userTenantRoleDao;

    public StaffContactServiceImpl(
            StaffContactDao staffContactDao,
            AppUserDao appUserDao,
            UserTenantRoleDao userTenantRoleDao
    ) {
        this.staffContactDao = staffContactDao;
        this.appUserDao = appUserDao;
        this.userTenantRoleDao = userTenantRoleDao;
    }

    @Override
    @Transactional(readOnly = true)
    public List<StaffContact> findAllContacts() {
        return staffContactDao.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<StaffContact> findActiveContacts() {
        return staffContactDao.findActiveContacts();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<StaffContact> findContactById(Long id) {
        return staffContactDao.findById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StaffContact> searchContacts(String keyword) {
        return staffContactDao.searchStaffContacts(keyword);
    }

    @Override
    public void createContact(StaffContactForm form) {

        validateForm(form);

        Long tenantId = TenantContextHolder.requireTenantId();

        AppUser user = validateStaffUser(form.getUserId(), tenantId);

        if (staffContactDao.existsByUserId(user.getId())) {
            throw new IllegalArgumentException(
                    "This user already has a staff contact in the active school."
            );
        }

        StaffContact contact = new StaffContact();
        contact.setUser(user);

        applyForm(contact, form);

        staffContactDao.save(contact);
    }

    @Override
    public void updateContact(Long contactId, StaffContactForm form) {

        validateForm(form);

        Long tenantId = TenantContextHolder.requireTenantId();

        StaffContact existing = staffContactDao.findById(contactId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Staff contact not found in the active school."
                        )
                );

        if (!existing.getUser().getId().equals(form.getUserId())) {
            throw new IllegalArgumentException(
                    "The linked user account cannot be changed."
            );
        }

        validateStaffUser(form.getUserId(), tenantId);

        applyForm(existing, form);

        staffContactDao.update(existing);
    }

    @Override
    public void updateContactStatus(Long contactId, boolean active) {

        Long tenantId = TenantContextHolder.requireTenantId();

        StaffContact contact = staffContactDao.findById(contactId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Staff contact not found in the active school."
                        )
                );

        if (active) {
            validateStaffUser(contact.getUser().getId(), tenantId);
        }

        contact.setActive(active);
        staffContactDao.update(contact);
    }

     @Override
    @Transactional(readOnly = true)
    public List<AppUser> findEligibleStaffUsers() {

        Long tenantId = TenantContextHolder.requireTenantId();

        return userTenantRoleDao.findEligibleStaffUsersByTenantId(
                tenantId
        );
    }

    @Override
    @Transactional(readOnly = true)
    public long countContacts() {
        return staffContactDao.count();
    }

    private AppUser validateStaffUser(Long userId, Long tenantId) {

        AppUser user = appUserDao.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "User account not found."
                        )
                );

        if (!user.isEnabled()) {
            throw new IllegalArgumentException(
                    "Disabled user accounts cannot be staff contacts."
            );
        }

        List<UserTenantRole> memberships =
                userTenantRoleDao.findByUserIdAndTenantId(userId, tenantId);

        boolean eligibleMembership = memberships.stream()
                .anyMatch(membership ->
                        membership.isActive()
                                && membership.getTenant() != null
                                && tenantId.equals(membership.getTenant().getId())
                                && membership.getRole() != null
                                && membership.getRole().isActive()
                                && ALLOWED_STAFF_ROLES.contains(
                                        membership.getRole().getRoleName()
                                )
                );

        if (!eligibleMembership) {
            throw new IllegalArgumentException(
                    "The user must have an active Teacher or Transport Manager role in the active school."
            );
        }

        return user;
    }

    private void validateForm(StaffContactForm form) {

        if (form == null) {
            throw new IllegalArgumentException(
                    "Staff contact details are required."
            );
        }

        if (form.getUserId() == null || form.getUserId() <= 0) {
            throw new IllegalArgumentException(
                    "A valid user account must be selected."
            );
        }

        requireText(form.getFullName(), "Staff name is required.");
        requireText(form.getEmail(), "Email address is required.");
        requireText(form.getPhone(), "Phone number is required.");
    }

    private void applyForm(
            StaffContact contact,
            StaffContactForm form
    ) {
        contact.setFullName(form.getFullName().trim());
        contact.setEmail(form.getEmail().trim().toLowerCase(Locale.ROOT));
        contact.setPhone(form.getPhone().trim());

        String designation = form.getDesignation();

        contact.setDesignation(
                designation == null || designation.isBlank()
                        ? null
                        : designation.trim()
        );
    }

    private void requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
    }
}