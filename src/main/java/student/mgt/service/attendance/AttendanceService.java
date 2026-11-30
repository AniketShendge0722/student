package student.mgt.service.attendance;

import student.mgt.dto.attendance.AttendanceDTO;
import student.mgt.dto.attendance.AttendanceBulkItemDTO;
import student.mgt.entity.attendance.AttendanceStatus;

import java.time.LocalDate;
import java.util.List;

public interface AttendanceService {

    AttendanceDTO save(AttendanceDTO attendanceDTO);

    AttendanceDTO update(Long id, AttendanceDTO attendanceDTO);

    AttendanceDTO findById(Long id);

    List<AttendanceDTO> findAll();

    int saveBulk(LocalDate date, String className, List<AttendanceBulkItemDTO> rows);

    void deleteById(Long id);

    List<AttendanceDTO> findByDate(LocalDate date);

    List<AttendanceDTO> findByStudentId(Long studentId);

    List<AttendanceDTO> findByStudentIdAndDate(
            Long studentId,
            LocalDate date
    );

    long countByDate(LocalDate date);

    long countByDateAndStatus(
            LocalDate date,
            AttendanceStatus status
    );
}