package student.mgt.serviceimpl.notification;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import student.mgt.dto.notification.NotificationSendCommand;
import student.mgt.dto.notification.NotificationSendResult;
import student.mgt.entity.notification.NotificationChannel;
import student.mgt.service.notification.NotificationChannelSender;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class Msg91SmsSender implements NotificationChannelSender {

    private static final String FLOW_ENDPOINT =
            "https://control.msg91.com/api/v5/flow";

    private final RestClient restClient;
    private final String authKey;
    private final String templateId;
    private final String defaultCountryCode;

    public Msg91SmsSender(
            @Value("${app.notifications.sms.msg91.auth-key:}") String authKey,
            @Value("${app.notifications.sms.msg91.template-id:}") String templateId,
            @Value("${app.notifications.sms.default-country-code:91}") String defaultCountryCode
    ) {
        this.restClient = RestClient.builder().build();
        this.authKey = authKey;
        this.templateId = templateId;
        this.defaultCountryCode = defaultCountryCode;
    }

    @Override
    public NotificationChannel getChannel() {
        return NotificationChannel.SMS;
    }

    @Override
    public NotificationSendResult send(NotificationSendCommand command) {

        if (authKey == null || authKey.isBlank()
                || templateId == null || templateId.isBlank()) {
            return NotificationSendResult.failed(
                    "MSG91 Auth Key or approved Flow Template ID is not configured."
            );
        }

        String mobile = normalizeIndianMobile(command.recipientPhone());

        if (mobile == null) {
            return NotificationSendResult.failed(
                    "Recipient mobile number is invalid."
            );
        }

        if (command.smsVariables().isEmpty()) {
            return NotificationSendResult.failed(
                    "MSG91 template variables are required."
            );
        }

        try {
            Map<String, Object> recipient = new LinkedHashMap<>();
            recipient.put("mobiles", mobile);

            // MSG91 variable names are case-sensitive.
            recipient.putAll(command.smsVariables());

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("template_id", templateId);
            payload.put("recipients", java.util.List.of(recipient));

            Map<?, ?> response = restClient.post()
                    .uri(FLOW_ENDPOINT)
                    .header("authkey", authKey)
                    .header("accept", "application/json")
                    .header("content-type", "application/json")
                    .body(payload)
                    .retrieve()
                    .body(Map.class);

            if (response == null) {
                return NotificationSendResult.unknown(
                        "MSG91 returned an empty response."
                );
            }

            String type = String.valueOf(response.get("type"));
            String providerId = response.get("message") == null
                    ? null
                    : String.valueOf(response.get("message"));

            if ("success".equalsIgnoreCase(type)) {
                return NotificationSendResult.sent(providerId);
            }

            return NotificationSendResult.failed(
                    "MSG91 rejected the request: " + type
            );

        } catch (RestClientResponseException ex) {
            HttpStatusCode status = ex.getStatusCode();

            if (status.is5xxServerError()) {
                return NotificationSendResult.unknown(
                        "MSG91 server error; delivery outcome is uncertain."
                );
            }

            return NotificationSendResult.failed(
                    "MSG91 rejected the request with HTTP " + status.value()
            );

        } catch (ResourceAccessException ex) {
            return NotificationSendResult.unknown(
                    "MSG91 connection timed out or was interrupted."
            );

        } catch (Exception ex) {
            return NotificationSendResult.unknown(
                    "MSG91 response could not be confirmed: "
                            + ex.getClass().getSimpleName()
            );
        }
    }

    private String normalizeIndianMobile(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        String digits = value.replaceAll("\\D", "");

        if (digits.length() == 10) {
            return defaultCountryCode + digits;
        }

        if (digits.length() == 12 && digits.startsWith(defaultCountryCode)) {
            return digits;
        }

        return null;
    }
}