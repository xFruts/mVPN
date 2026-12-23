import { useState } from "react";
import { X } from "lucide-react";
import { z } from "zod";
import { ServerService } from "@api/services/serverService.ts";
import useServersStore from "@store/useServersStore.ts";
import { SUBSCRIPTION_FORMAT } from "@/constant.ts";
import type { SubscriptionFormat } from "@pages/vpnServers/components/ChangeVpnServers/ChangeSchema.tsx";
import { serverSubscriptionFormatMessages } from "@/locales/messages.ts";
import styles from "./ChangeServerSubscriptionFormat.module.css";

interface ChangeServerSubscriptionFormatProps {
    serverId: number;
    currentSubscriptionFormat: SubscriptionFormat;
    onClose: () => void;
}

export default function ChangeServerSubscriptionFormat({
    serverId,
    currentSubscriptionFormat,
    onClose,
}: ChangeServerSubscriptionFormatProps) {
    const [subscriptionFormat, setSubscriptionFormat] = useState<string>(
        currentSubscriptionFormat,
    );
    const [error, setError] = useState("");
    const [isSaving, setIsSaving] = useState(false);
    const fetchServers = useServersStore((state) => state.fetchServers);
    const currentPage = useServersStore((state) => state.filters.page);

    const handleClose = () => {
        if (!isSaving) onClose();
    };

    const handleSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
        event.preventDefault();
        const parsedFormat = z
            .enum(SUBSCRIPTION_FORMAT)
            .safeParse(subscriptionFormat);

        if (!parsedFormat.success) {
            setError(serverSubscriptionFormatMessages.invalid);
            return;
        }

        setError("");
        setIsSaving(true);
        try {
            await ServerService.updateServerSubscriptionFormat(
                serverId,
                parsedFormat.data,
            );
            await fetchServers({ page: currentPage });
            if (useServersStore.getState().error) {
                setError(serverSubscriptionFormatMessages.refreshFailed);
                return;
            }
            onClose();
        } catch {
            setError(serverSubscriptionFormatMessages.updateFailed);
        } finally {
            setIsSaving(false);
        }
    };

    return (
        <div
            className={styles.overlay}
            onMouseDown={(event) => {
                if (!isSaving && event.target === event.currentTarget) {
                    onClose();
                }
            }}
        >
            <section
                className={styles.modal}
                role="dialog"
                aria-modal="true"
                aria-labelledby="change-server-subscription-format-title"
                aria-describedby={
                    error ? "server-subscription-format-error" : undefined
                }
            >
                <header className={styles.header}>
                    <h2 id="change-server-subscription-format-title">
                        {serverSubscriptionFormatMessages.title}
                    </h2>
                    <button
                        className={styles.close}
                        type="button"
                        aria-label={serverSubscriptionFormatMessages.close}
                        onClick={handleClose}
                        disabled={isSaving}
                    >
                        <X size={20} />
                    </button>
                </header>
                <form className={styles.form} onSubmit={handleSubmit}>
                    <label htmlFor="server-subscription-format">
                        {serverSubscriptionFormatMessages.label}
                    </label>
                    <select
                        id="server-subscription-format"
                        autoFocus
                        value={subscriptionFormat}
                        onChange={(event) =>
                            setSubscriptionFormat(event.target.value)
                        }
                        aria-invalid={Boolean(error)}
                        aria-describedby={
                            error ? "server-subscription-format-error" : undefined
                        }
                    >
                        {SUBSCRIPTION_FORMAT.map((format) => (
                            <option key={format} value={format}>
                                {format}
                            </option>
                        ))}
                    </select>
                    {error && (
                        <span
                            className={styles.error}
                            id="server-subscription-format-error"
                            role="alert"
                        >
                            {error}
                        </span>
                    )}
                    <div className={styles.actions}>
                        <button
                            className={styles.cancel}
                            type="button"
                            onClick={handleClose}
                            disabled={isSaving}
                        >
                            {serverSubscriptionFormatMessages.cancel}
                        </button>
                        <button
                            className={styles.save}
                            type="submit"
                            disabled={isSaving}
                        >
                            {isSaving
                                ? serverSubscriptionFormatMessages.saving
                                : serverSubscriptionFormatMessages.save}
                        </button>
                    </div>
                </form>
            </section>
        </div>
    );
}