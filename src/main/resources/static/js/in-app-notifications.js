
document.addEventListener("DOMContentLoaded", () => {

    const bell = document.getElementById("inAppNotificationBell");

    if (!bell) {
        return;
    }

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
        if (!value) {
            return "";
        }

        const date = new Date(value);

        if (Number.isNaN(date.getTime())) {
            return "";
        }

        return date.toLocaleString();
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

            if (!notification.read) {
                const readButton = document.createElement("button");
                readButton.type = "button";
                readButton.className = "notification-read-button";
                readButton.textContent = "Mark read";

                readButton.addEventListener("click", async () => {
                    await markAsRead(notification.id);
                });

                item.appendChild(readButton);
            }

            list.appendChild(item);
        });
    }

    async function markAsRead(notificationId) {
        try {
            const headers = {
                "Accept": "application/json"
            };

            if (csrfHeader && csrfToken) {
                headers[csrfHeader] = csrfToken;
            }

            const response = await fetch(
                `${API}/${encodeURIComponent(notificationId)}/read`,
                {
                    method: "POST",
                    headers,
                    credentials: "same-origin"
                }
            );

            if (!response.ok) {
                throw new Error("Unable to mark notification as read.");
            }

            await loadNotifications();

        } catch (error) {
            console.error(error);
        }
    }

    async function markAllAsRead() {
        try {
            const headers = {
                "Accept": "application/json"
            };

            if (csrfHeader && csrfToken) {
                headers[csrfHeader] = csrfToken;
            }

            const response = await fetch(`${API}/read-all`, {
                method: "POST",
                headers,
                credentials: "same-origin"
            });

            if (!response.ok) {
                throw new Error("Unable to mark notifications as read.");
            }

            await loadNotifications();

        } catch (error) {
            console.error(error);
        }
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

    // Refresh unread count and recent notifications every 60 seconds.
    window.setInterval(loadNotifications, 60000);
});
