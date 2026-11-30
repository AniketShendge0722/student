
package student.mgt.serviceimpl.section;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import student.mgt.dao.section.SectionDao;
import student.mgt.entity.school.SchoolClass;
import student.mgt.entity.section.Section;
import student.mgt.service.school.SchoolClassService;
import student.mgt.service.section.SectionService;
import student.mgt.util.TenantContextHolder;

import java.util.List;

@Service
@Transactional
public class SectionServiceImpl implements SectionService {

    private final SectionDao sectionDao;
    private final SchoolClassService schoolClassService;

    public SectionServiceImpl(
            SectionDao sectionDao,
            SchoolClassService schoolClassService) {
        this.sectionDao = sectionDao;
        this.schoolClassService = schoolClassService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Section> findAll() {
        return sectionDao.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Section> findByClassId(Long classId) {
        SchoolClass schoolClass = schoolClassService.findById(classId);

        if (!schoolClass.isActive()) {
            throw new RuntimeException("Selected class is inactive.");
        }

        return sectionDao.findByClassId(classId);
    }

    @Override
    @Transactional(readOnly = true)
    public Section findById(Long id) {
        return sectionDao.findById(id)
                .orElseThrow(() -> new RuntimeException("Section not found."));
    }

    @Override
    public void create(Long classId, String sectionName) {
        SchoolClass schoolClass = schoolClassService.findById(classId);
        if (!schoolClass.isActive()) {
            throw new RuntimeException("Cannot add a section to an inactive class.");
        }

        String name = validateName(sectionName);

        if (sectionDao.existsByName(classId, name, null)) {
            throw new RuntimeException("This section already exists in this class.");
        }

        Section section = new Section();
        section.setTenantId(TenantContextHolder.requireTenantId());
        section.setClassId(classId);
        section.setSectionName(name);
        section.setActive(true);

        sectionDao.save(section);
    }

    @Override
    public void update(Long id, Long classId, String sectionName) {
        Section section = findById(id);
        SchoolClass schoolClass = schoolClassService.findById(classId);

        if (!schoolClass.isActive()) {
            throw new RuntimeException("Cannot assign a section to an inactive class.");
        }

        String name = validateName(sectionName);

        if (sectionDao.existsByName(classId, name, id)) {
            throw new RuntimeException("This section already exists in this class.");
        }

        section.setClassId(classId);
        section.setSectionName(name);
        sectionDao.update(section);
    }

    @Override
    public void changeStatus(Long id, boolean active) {
        Section section = findById(id);
        section.setActive(active);
        sectionDao.update(section);
    }

    private String validateName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new RuntimeException("Section name is required.");
        }
        if (name.trim().length() > 20) {
            throw new RuntimeException("Section name cannot exceed 20 characters.");
        }
        return name.trim().toUpperCase();
    }
}
