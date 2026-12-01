package student.mgt.dao.staff;

import student.mgt.entity.staff.StaffContact;

import java.util.List;
import java.util.Optional;

public interface StaffContactDao {

    StaffContact save(StaffContact staffContact);

    StaffContact update(StaffContact staffContact);

    Optional<StaffContact> findById(Long id);

    Optional<StaffContact> findByUserId(Long userId);

    List<StaffContact> findAll();

    List<StaffContact> findActiveContacts();

    void deleteById(Long id);

    boolean existsByUserId(Long userId);

    List<StaffContact> searchStaffContacts(String keyword);

    long count();
}
