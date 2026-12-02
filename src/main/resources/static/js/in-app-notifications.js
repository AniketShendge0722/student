document.addEventListener("DOMContentLoaded", () => {

    const bell = document.getElementById("inAppNotificationBell");
    if (!bell) return;

    const bellButton = document.getElementById("notificationBellButton");
    const dropdown = document.getElementById("notificationDropdown");
    const badge = document.getElementById("notificationUnreadBadge");
    const unreadText = document.getElementById("notificationUnreadText");
    const list = document.getElementById("notificationList");
    const markAllButton = document.getElementById("notificationMarkAllRead");

    const csrfHeader = bell.dataset.csrfHeader;
    const csrfToken = bell.dataset.csrfToken;
    const API = "/api/in-app-notifications";

    function updateUnreadCount(count) {
        const unread = Number(count) || 0;

        badge.textContent = unread > 99 ? "99+" : String(unread);
        badge.hidden = unread === 0;

        unreadText.textContent = unread === 1
            ? "1 unread notification"
            : `${unread} unread notifications`;

        markAllButton.disabled = unread === 0;
    }

    function formatDate(value) {
        if (!value) return "";

        const date = new Date(value);

        return Number.isNaN(date.getTime())
            ? ""
            : date.toLocaleString();
    }

    function getHeaders() {
        const headers = {
            "Accept": "application/json"
        };

        if (csrfHeader && csrfToken) {
            headers[csrfHeader] = csrfToken;
        }

        return headers;
    }

    function showActionError() {
        const error = document.createElement("div");
        error.className = "notification-error";
        error.textContent = "Action failed. Please try again.";
        list.prepend(error);
    }

    async function loadNotifications() {
        try {
            const response = await fetch(`${API}/recent`, {
                method: "GET",
                headers: {
                    "Accept": "application/json"
                },
                credentials: "same-origin"
            });

            if (!response.ok) {
                throw new Error("Unable to load notifications.");
            }

            const data = await response.json();

            updateUnreadCount(data.unreadCount);
            renderNotifications(data.notifications || []);

        } catch (error) {
            list.replaceChildren();

            const message = document.createElement("div");
            message.className = "notification-error";
            message.textContent = "Could not load notifications.";

            list.appendChild(message);
            console.error(error);
        }
    }

    function createActionButton(label, className, action) {
        const button = document.createElement("button");

        button.type = "button";
        button.className = className;
        button.textContent = label;

        button.addEventListener("click", async () => {
            button.disabled = true;
            await action();
            if (button.isConnected) {
                button.disabled = false;
            }
        });

        return button;
    }

    function renderNotifications(notifications) {
        list.replaceChildren();

        if (notifications.length === 0) {
            const empty = document.createElement("div");
            empty.className = "notification-empty";
            empty.textContent = "You're all caught up!";
            list.appendChild(empty);
            return;
        }

        notifications.forEach(notification => {
            const item = document.createElement("div");
            item.className = "notification-item";

            if (!notification.read) {
                item.classList.add("unread");
            }

            const content = document.createElement("div");
            content.className = "notification-item-content";

            const title = document.createElement("strong");
            title.className = "notification-item-title";
            title.textContent = notification.title || "Notification";

            const message = document.createElement("div");
            message.className = "notification-item-message";
            message.textContent = notification.message || "";

            const time = document.createElement("small");
            time.className = "notification-item-time";
            time.textContent = formatDate(notification.createdAt);

            content.append(title, message, time);

            if (notification.link) {
                try {
                    const url = new URL(notification.link, window.location.origin);

                    if (url.origin === window.location.origin) {
                        const link = document.createElement("a");
                        link.className = "notification-item-link";
                        link.href = url.href;
                        link.textContent = "View details";
                        content.appendChild(link);
                    }
                } catch (error) {
                    console.warn("Invalid notification link.");
                }
            }

            item.appendChild(content);

            const actions = document.createElement("div");
            actions.className = "notification-item-actions";

            const readButton = createActionButton(
                notification.read ? "Mark as unread" : "Mark as read",
                "notification-read-button",
                () => toggleReadStatus(notification.id, notification.read)
            );

            const deleteButton = createActionButton(
                "Delete",
                "notification-delete-button",
                () => deleteNotification(notification.id)
            );

            actions.append(readButton, deleteButton);
            item.appendChild(actions);

            list.appendChild(item);
        });
    }

    async function performAction(url, method, errorMessage) {
        try {
            const response = await fetch(url, {
                method,
                headers: getHeaders(),
                credentials: "same-origin"
            });

            if (!response.ok) {
                throw new Error(errorMessage);
            }

            await loadNotifications();
            return true;

        } catch (error) {
            console.error(error);
            showActionError();
            return false;
        }
    }

    async function toggleReadStatus(notificationId, currentlyRead) {
        const action = currentlyRead ? "unread" : "read";

        return performAction(
            `${API}/${encodeURIComponent(notificationId)}/${action}`,
            "POST",
            "Unable to update notification."
        );
    }

    async function deleteNotification(notificationId) {
        return performAction(
            `${API}/${encodeURIComponent(notificationId)}`,
            "DELETE",
            "Unable to delete notification."
        );
    }

    async function markAllAsRead() {
        if (markAllButton.disabled) return;

        markAllButton.disabled = true;

        await performAction(
            `${API}/read-all`,
            "POST",
            "Unable to mark notifications as read."
        );
    }

    bellButton.addEventListener("click", () => {
        const isHidden = dropdown.hidden;

        dropdown.hidden = !isHidden;
        bellButton.setAttribute("aria-expanded", String(isHidden));

        if (isHidden) {
            loadNotifications();
        }
    });

    markAllButton.addEventListener("click", markAllAsRead);

    document.addEventListener("click", event => {
        if (!bell.contains(event.target)) {
            dropdown.hidden = true;
            bellButton.setAttribute("aria-expanded", "false");
        }
    });

    loadNotifications();

    window.setInterval(loadNotifications, 60000);
});
