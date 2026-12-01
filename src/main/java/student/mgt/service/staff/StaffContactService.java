package student.mgt.service.staff;

import student.mgt.dto.staff.StaffContactForm;
import student.mgt.entity.staff.StaffContact;
import student.mgt.entity.user.AppUser;

import java.util.List;
import java.util.Optional;

public interface StaffContactService {

    List<StaffContact> findAllContacts();

    List<StaffContact> findActiveContacts();

    Optional<StaffContact> findContactById(Long id);

    List<StaffContact> searchContacts(String keyword);

    void createContact(StaffContactForm form);
    List<AppUser> findEligibleStaffUsers();

    void updateContact(Long contactId, StaffContactForm form);

    void updateContactStatus(Long contactId, boolean active);

    long countContacts();
}