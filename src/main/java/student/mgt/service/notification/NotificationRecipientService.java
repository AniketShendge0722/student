package student.mgt.service.notification;

import student.mgt.dto.notification.NotificationRecipientDto;
import student.mgt.entity.notification.NotificationRecipientType;

import java.util.List;

public interface NotificationRecipientService {

    List<NotificationRecipientDto> findRecipients(
            NotificationRecipientType recipientType
    );

    List<NotificationRecipientDto> findParentRecipientsByStudentIds(
            List<Long> studentIds
    );

}