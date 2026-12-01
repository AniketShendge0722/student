package student.mgt.service.notification;

import student.mgt.dto.notification.NotificationCampaignForm;
import student.mgt.entity.notification.Notification;

public interface NotificationCampaignService {

    Notification createCampaign(
            NotificationCampaignForm form,
            String username
    );
}