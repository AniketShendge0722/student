package student.mgt.serviceimpl.bus;


import student.mgt.service.notification.InAppNotificationEventService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import student.mgt.dao.bus.BusDao;
import student.mgt.dao.route.RouteDao;

import student.mgt.dto.bus.BusDTO;
import student.mgt.entity.bus.Bus;
import student.mgt.util.TenantContextHolder;

import student.mgt.mapper.StudentMapper;
import student.mgt.service.bus.BusService;

import student.mgt.exception.ResourceNotFoundException;
import student.mgt.exception.DuplicateResourceException;
import student.mgt.exception.BusCapacityExceededException;

import java.util.List;

@Service
@Transactional
public class BusServiceImpl implements BusService {

    private final BusDao busDao;
    private final RouteDao routeDao;
    private final StudentMapper studentMapper;
    private final InAppNotificationEventService notificationEventService;

    public BusServiceImpl(
            BusDao busDao,
            RouteDao routeDao,
            StudentMapper studentMapper,
            InAppNotificationEventService notificationEventService) {

        this.busDao = busDao;
        this.routeDao = routeDao;
        this.studentMapper = studentMapper;
        this.notificationEventService = notificationEventService;
    }

    @Override
    public BusDTO save(BusDTO dto) {

        if (busDao.existsByBusNumber(dto.getBusNumber())) {

            throw new DuplicateResourceException(
                    "Bus number already exists: " + dto.getBusNumber()
            );
        }

        if (dto.getCapacity() == null || dto.getCapacity() <= 0) {

            throw new IllegalArgumentException(
                    "Bus capacity must be greater than zero."
            );
        }

        validateRoute(dto.getRouteId());

        Bus bus = studentMapper.toBusEntity(dto);
	bus.setTenantId(TenantContextHolder.requireTenantId());

        Bus savedBus = busDao.save(bus);

        notificationEventService.notifyEligibleStaff(
                "New bus added",
                "A new bus has been added.",
                "/buses",
                "BUS"
        );

        return studentMapper.toBusDTO(savedBus);
    }

    @Override
    public BusDTO update(Long id, BusDTO dto) {

        Bus existingBus = busDao.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Bus not found with ID: " + id
                        )
                );

        if (busDao.existsByBusNumberAndIdNot(
                dto.getBusNumber(), id)) {

            throw new DuplicateResourceException(
                    "Bus number already exists: " + dto.getBusNumber()
            );
        }

        if (dto.getCapacity() == null || dto.getCapacity() <= 0) {

            throw new IllegalArgumentException(
                    "Bus capacity must be greater than zero."
            );
        }

        long assignedStudents =
                busDao.countStudentsAssignedToBus(id);

        if (dto.getCapacity() < assignedStudents) {

            throw new BusCapacityExceededException(
                    "Cannot reduce bus capacity below currently assigned "
                            + "students. Assigned students: "
                            + assignedStudents
            );
        }

        validateRoute(dto.getRouteId());

        studentMapper.updateBusEntity(existingBus, dto);

        Bus updatedBus = busDao.update(existingBus);

        notificationEventService.notifyEligibleStaff(
                "Bus updated",
                "Bus details have been updated.",
                "/buses",
                "BUS"
        );

        return studentMapper.toBusDTO(updatedBus);
    }

    @Override
    @Transactional(readOnly = true)
    public BusDTO findById(Long id) {

        Bus bus = busDao.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Bus not found with ID: " + id
                        )
                );

        return studentMapper.toBusDTO(bus);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BusDTO> findAll() {

        return studentMapper.toBusDTOList(
                busDao.findAll()
        );
    }

    @Override
    public void deleteById(Long id) {

        Bus bus = busDao.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Bus not found with ID: " + id
                        )
                );

        long assignedStudents =
                busDao.countStudentsAssignedToBus(id);

        if (assignedStudents > 0) {

            throw new BusCapacityExceededException(
                    "Cannot delete bus. " + assignedStudents
                            + " students are currently assigned to it. "
                            + "Reassign students first."
            );
        }

        busDao.deleteById(bus.getId());

        notificationEventService.notifyEligibleStaff(
                "Bus deleted",
                "Bus: " + bus.getBusNumber() + " was deleted.",
                "/buses",
                "BUS"
        );
    }

    @Override
    @Transactional(readOnly = true)
    public BusDTO findByBusNumber(String busNumber) {

        Bus bus = busDao.findByBusNumber(busNumber)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Bus not found: " + busNumber
                        )
                );

        return studentMapper.toBusDTO(bus);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BusDTO> findByRouteId(Long routeId) {

        if (!routeDao.findById(routeId).isPresent()) {
            throw new ResourceNotFoundException(
                    "Route not found with ID: " + routeId
            );
        }

        return studentMapper.toBusDTOList(
                busDao.findByRouteId(routeId)
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<BusDTO> searchBuses(String keyword) {

        return studentMapper.toBusDTOList(
                busDao.searchBuses(keyword)
        );
    }

    @Override
    @Transactional(readOnly = true)
    public long count() {
        return busDao.count();
    }

    @Override
    @Transactional(readOnly = true)
    public long countStudentsAssignedToBus(Long busId) {

        if (!busDao.findById(busId).isPresent()) {
            throw new ResourceNotFoundException(
                    "Bus not found with ID: " + busId
            );
        }

        return busDao.countStudentsAssignedToBus(busId);
    }

    private void validateRoute(Long routeId) {

        if (routeId == null || !routeDao.findById(routeId).isPresent()) {

            throw new ResourceNotFoundException(
                    "Valid route is required for bus registration."
            );
        }
    }
}
