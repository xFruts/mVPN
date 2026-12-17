import { Bell, BellRing } from "lucide-react";
import { useEffect, useState } from "react";
import { Link } from "react-router";
import { usePayingStore } from "@store/usePayingStore.ts";
import { paymentQueueMessages } from "@/locales/messages.ts";
import styles from "@pages/header/MainHeader.module.css";

const STATS_POLL_INTERVAL_MS = 30_000;
const MAX_BADGE_COUNT = 99;

type BrowserNotificationPermission = NotificationPermission | "unsupported";

const getNotificationPermission = (): BrowserNotificationPermission =>
    typeof Notification === "undefined" ? "unsupported" : Notification.permission;

export default function PaymentQueueNotifications() {
    const fetchStats = usePayingStore((state) => state.fetchStats);
    const [permission, setPermission] = useState(getNotificationPermission);
    const [newVerifications, setNewVerifications] = useState(0);

    useEffect(() => {
        let isFetching = false;

        const unsubscribe = usePayingStore.subscribe((state, previousState) => {
            const previousCount = previousState.pendingCount;
            const currentCount = state.pendingCount;
            if (
                previousCount === null ||
                currentCount === null ||
                currentCount <= previousCount
            ) {
                return;
            }

            const increase = currentCount - previousCount;
            setNewVerifications((count) => count + increase);
            if (
                typeof Notification !== "undefined" &&
                Notification.permission === "granted"
            ) {
                const body = paymentQueueMessages.notificationBody
                    .replace("{0}", String(increase))
                    .replace("{1}", String(currentCount));
                try {
                    new Notification(paymentQueueMessages.notificationTitle, {
                        body,
                    });
                } catch {
                    return;
                }
            }
        });

        const refreshStats = () => {
            if (isFetching || document.visibilityState === "hidden") {
                return;
            }
            isFetching = true;
            void fetchStats().finally(() => {
                isFetching = false;
            });
        };

        refreshStats();
        const intervalId = window.setInterval(
            refreshStats,
            STATS_POLL_INTERVAL_MS,
        );
        document.addEventListener("visibilitychange", refreshStats);

        return () => {
            window.clearInterval(intervalId);
            document.removeEventListener("visibilitychange", refreshStats);
            unsubscribe();
        };
    }, [fetchStats]);

    const enableNotifications = async () => {
        if (typeof Notification === "undefined") {
            setPermission("unsupported");
            return;
        }

        try {
            setPermission(await Notification.requestPermission());
        } catch {
            setPermission(getNotificationPermission());
        }
    };

    const permissionLabel =
        permission === "granted"
            ? paymentQueueMessages.notificationsEnabled
            : permission === "denied"
              ? paymentQueueMessages.notificationsDenied
              : permission === "unsupported"
                ? paymentQueueMessages.notificationsUnsupported
                : paymentQueueMessages.enableNotifications;

    const badgeText =
        newVerifications > MAX_BADGE_COUNT
            ? `${MAX_BADGE_COUNT}+`
            : String(newVerifications);

    return (
        <div className={styles.notificationControl}>
            <button
                aria-label={permissionLabel}
                className={styles.notificationButton}
                disabled={permission !== "default"}
                onClick={() => void enableNotifications()}
                title={permissionLabel}
                type="button"
            >
                {permission === "granted" ? <BellRing size={20} /> : <Bell size={20} />}
                {newVerifications > 0 && (
                    <span className={styles.notificationBadge}>
                        {badgeText}
                    </span>
                )}
            </button>
            {newVerifications > 0 && (
                <Link
                    aria-label={paymentQueueMessages.openPending}
                    className={styles.newVerificationsLink}
                    onClick={() => setNewVerifications(0)}
                    to="/paying/transactions"
                >
                    {paymentQueueMessages.newVerifications.replace(
                        "{0}",
                        String(newVerifications),
                    )}
                </Link>
            )}
        </div>
    );
}