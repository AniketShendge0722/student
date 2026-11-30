
package student.mgt.serviceimpl.school;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import student.mgt.dao.school.SchoolClassDao;
import student.mgt.entity.school.SchoolClass;
import student.mgt.service.school.SchoolClassService;
import student.mgt.util.TenantContextHolder;

import java.util.List;

@Service
@Transactional
public class SchoolClassServiceImpl implements SchoolClassService {

    private final SchoolClassDao schoolClassDao;

    public SchoolClassServiceImpl(SchoolClassDao schoolClassDao) {
        this.schoolClassDao = schoolClassDao;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SchoolClass> findAll() {
        return schoolClassDao.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SchoolClass> findAllActive() {
        return schoolClassDao.findAllActive();
    }

    @Override
    @Transactional(readOnly = true)
    public SchoolClass findById(Long id) {
        return schoolClassDao.findById(id)
                .orElseThrow(() -> new RuntimeException("Class not found."));
    }

    @Override
    public void create(String className) {
        String name = validateName(className);

        if (schoolClassDao.existsByName(name, null)) {
            throw new RuntimeException("This class already exists.");
        }

        SchoolClass schoolClass = new SchoolClass();
        schoolClass.setClassName(name);
        schoolClass.setTenantId(TenantContextHolder.requireTenantId());
        schoolClass.setActive(true);

        schoolClassDao.save(schoolClass);
    }

    @Override
    public void update(Long id, String className) {
        String name = validateName(className);
        SchoolClass schoolClass = findById(id);

        if (schoolClassDao.existsByName(name, id)) {
            throw new RuntimeException("This class name is already in use.");
        }

        schoolClass.setClassName(name);
        schoolClassDao.update(schoolClass);
    }

    @Override
    public void changeStatus(Long id, boolean active) {
        SchoolClass schoolClass = findById(id);
        schoolClass.setActive(active);
        schoolClassDao.update(schoolClass);
    }

    private String validateName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new RuntimeException("Class name is required.");
        }
        if (name.trim().length() > 60) {
            throw new RuntimeException("Class name cannot exceed 60 characters.");
        }
        return name.trim();
    }
}
