package student.mgt.service.parent;

import student.mgt.dto.parent.ParentDTO;

import java.util.List;

public interface ParentService {

    ParentDTO save(ParentDTO parentDTO);

    ParentDTO update(Long id, ParentDTO parentDTO);

    ParentDTO findById(Long id);

    List<ParentDTO> findAll();

    void deleteById(Long id);

    ParentDTO findByEmail(String email);

    List<ParentDTO> searchParents(String keyword);

    long count();
}